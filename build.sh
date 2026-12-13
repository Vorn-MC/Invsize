#!/usr/bin/env bash
# Build helper: ./build.sh [test|fabric|forge|all]
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
TARGET="${1:-all}"

run() {
    local dir="$1"
    shift
    "$ROOT/gradlew" -p "$ROOT/$dir" --no-daemon "$@"
}

case "$TARGET" in
    test)
        run common test
        ;;
    fabric)
        run fabric build
        ;;
    forge)
        run forge build
        ;;
    all)
        run common test
        run fabric build
        run forge build
        ;;
    *)
        echo "usage: $0 [test|fabric|forge|all]" >&2
        exit 2
        ;;
esac
