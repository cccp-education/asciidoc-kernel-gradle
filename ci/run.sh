#!/usr/bin/env bash
# GBL-013 — CI contract for asciidoc-kernel (single N1 module).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

channel="${CHANNEL:-central}"
case "${1:-}" in
  fast|test)
    ./gradlew build -Pchannel="$channel" --no-daemon --console=plain
    ;;
  *)
    printf 'unsupported job for asciidoc-kernel: %s\n' "${1:-<none>}" >&2
    printf 'supported: fast | test\n' >&2
    exit 2
    ;;
esac
