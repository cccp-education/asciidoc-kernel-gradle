#!/usr/bin/env bash
# GBL-013 — CI contract for asciidoc-kernel-gradle (article 0124).
# The repository root is a container: the N1 library is the independent build
# in asciidoc-kernel-plugin/ (its own wrapper, settings and catalog).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="$ROOT/asciidoc-kernel-plugin"

channel="${CHANNEL:-central}"
case "${1:-}" in
  fast|test)
    ( cd "$BUILD" && ./gradlew build -Pchannel="$channel" --no-daemon --console=plain )
    ;;
  *)
    printf 'unsupported job for asciidoc-kernel-gradle: %s\n' "${1:-<none>}" >&2
    printf 'supported: fast | test\n' >&2
    exit 2
    ;;
esac
