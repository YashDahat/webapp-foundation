#!/bin/sh
# Builds the sample site in a new folder: a copy of the base plus the support module.
# Usage: samples/site-with-support/assemble.sh <new-folder>
set -eu
[ $# -eq 1 ] || { echo "Usage: $0 <new-folder>" >&2; exit 1; }
[ ! -e "$1" ] || { echo "$1 already exists" >&2; exit 1; }
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
mkdir -p "$1"
tar -C "$root" --exclude node_modules --exclude target --exclude dist --exclude .env -cf - Dockerfile .dockerignore docker-compose.yml backend frontend libs | tar -C "$1" -xf -

# 1. add the library (in Docker when Node is not installed)
site=$(cd "$1" && pwd)
if command -v node >/dev/null; then node "$site/libs/add-library.mjs" support
else docker run --rm -v "$site:/site" -w /site node:20-alpine node libs/add-library.mjs support; fi

# 2. this site's own rule and page
cp -R "$here/overlay/." "$1/"
echo "Sample site ready in $1"
