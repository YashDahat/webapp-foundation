#!/bin/sh
# Builds the libraries so that the site can install them. Needed until they are published.
# Usage: libs/build.sh [backend|frontend]   (default: both)
set -eu
cd "$(dirname "$0")"
part=${1:-all}
case "$part" in backend|frontend|all) ;; *) echo "Usage: $0 [backend|frontend]" >&2; exit 1 ;; esac
[ "$part" = frontend ] || (cd backend && mvn -q --no-transfer-progress install -Dmaven.test.skip=true)
[ "$part" = backend ] || (cd frontend && npm ci --no-audit --no-fund && npm run build)
