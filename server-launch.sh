#!/usr/bin/env sh
set -eu

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
SERVER_DIR="${SERVER_DIR:-$(CDPATH= cd -- "$ROOT_DIR/../fetchquest/server" && pwd)}"
PLUGIN_DIR="$SERVER_DIR/plugins"
PAPER_JAR="$SERVER_DIR/paper.jar"
GRADLEW="$ROOT_DIR/gradlew"
DISTROBOX_BIN="${DISTROBOX_BIN:-distrobox}"
DISTROBOX_NAME="${DISTROBOX_NAME:-arcanecodex-dev}"
DISTROBOX_ROOT_DIR="${DISTROBOX_ROOT_DIR:-}"
GRADLE_TASK="${GRADLE_TASK:-build}"
JAVA_HOME="${JAVA_HOME:-}"
JAVA_HOME_FALLBACK="/var/home/octo-old/octoshrimpy/.config/com.modrinth.theseus/meta/java_versions/zulu21.36.17-ca-jre21.0.4-linux_x64"
if [ -z "$JAVA_HOME" ] && [ -x "$JAVA_HOME_FALLBACK/bin/java" ]; then
    JAVA_HOME="$JAVA_HOME_FALLBACK"
fi
JAVA_BIN="${JAVA_BIN:-${JAVA_HOME:+$JAVA_HOME/bin/}java}"
JAVA_OPTS="${JAVA_OPTS:--Xms1G -Xmx2G}"

if [ ! -f "$PAPER_JAR" ]; then
    echo "Paper jar not found at $PAPER_JAR" >&2
    echo "Download/setup the server first." >&2
    exit 1
fi

if [ ! -x "$GRADLEW" ]; then
    echo "Gradle wrapper not found or not executable: $GRADLEW" >&2
    exit 1
fi

mkdir -p "$PLUGIN_DIR"

# ── Build ──
if [ -n "${CONTAINER_ID:-}" ] || [ -n "${DISTROBOX_ENTER_PATH:-}" ]; then
    echo "Already inside a distrobox; building plugin with ./gradlew $GRADLE_TASK"
    (
        cd "$ROOT_DIR"
        JAVA_HOME="$JAVA_HOME" ./gradlew "$GRADLE_TASK"
    )
else
    if ! command -v "$DISTROBOX_BIN" >/dev/null 2>&1; then
        echo "distrobox executable not found: $DISTROBOX_BIN" >&2
        exit 1
    fi

    ROOT_REAL="$(readlink -f "$ROOT_DIR" 2>/dev/null || printf '%s\n' "$ROOT_DIR")"
    HOME_REPO="$HOME/projects/$(basename "$ROOT_DIR")"

    echo "Building plugin with $DISTROBOX_BIN enter --no-workdir $DISTROBOX_NAME -- ./gradlew $GRADLE_TASK"
    "$DISTROBOX_BIN" enter --no-workdir "$DISTROBOX_NAME" -- sh -lc '
        java_home=""
        java_home_arg="$1"
        task="$2"
        shift 2

        for candidate in "$java_home_arg" "/run/host$java_home_arg"; do
            if [ -n "$candidate" ] && [ -x "$candidate/bin/java" ]; then
                java_home="$candidate"
                break
            fi
        done

        for repo in "$@"; do
            if [ -d "$repo" ] && [ -x "$repo/gradlew" ]; then
                cd "$repo"
                JAVA_HOME="$java_home" ./gradlew "$task"
                exit $?
            fi
        done

        echo "Repo not visible inside distrobox. Tried:" >&2
        for repo in "$@"; do echo "  $repo" >&2; done
        exit 1
    ' sh "$JAVA_HOME" "$GRADLE_TASK" \
        ${DISTROBOX_ROOT_DIR:+"$DISTROBOX_ROOT_DIR"} \
        "$HOME_REPO" \
        "$ROOT_DIR" \
        "$ROOT_REAL" \
        "/run/host$HOME_REPO" \
        "/run/host$ROOT_REAL"
fi

# ── Deploy ──
BUILT_JAR="$(find "$ROOT_DIR/build/libs" -maxdepth 1 -type f -name '*.jar' ! -name '*-thin.jar' ! -name '*-sources.jar' | sort | tail -n 1)"
if [ -z "$BUILT_JAR" ]; then
    echo "Build succeeded but no deployable plugin jar was found in $ROOT_DIR/build/libs" >&2
    exit 1
fi

TARGET_JAR="$PLUGIN_DIR/$(basename "$BUILT_JAR")"
cp "$BUILT_JAR" "$TARGET_JAR"
echo "Copied plugin build to $TARGET_JAR"

# ── Launch ──
cd "$SERVER_DIR"

if ! command -v "$JAVA_BIN" >/dev/null 2>&1; then
    echo "Java executable not found: $JAVA_BIN" >&2
    exit 1
fi

echo "Launching Paper server with $(basename "$PAPER_JAR")"
exec "$JAVA_BIN" $JAVA_OPTS -jar "$PAPER_JAR" nogui
