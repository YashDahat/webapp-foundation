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

# 1. the two dependencies
perl -0pi -e 's|(\t\t<!-- /foundation modules -->)|\t\t<dependency>\n\t\t\t<groupId>io.github.yashdahat.foundation</groupId>\n\t\t\t<artifactId>foundation-support</artifactId>\n\t\t\t<version>\${foundation.version}</version>\n\t\t</dependency>\n$1|' "$1/backend/pom.xml"
perl -pi -e 's|^(\s*)("\@yashdahat/foundation-ui": )|$1"\@yashdahat/foundation-support": "file:../libs/frontend/support",\n$1$2|' "$1/frontend/package.json"
grep -q foundation-support "$1/backend/pom.xml" && grep -q foundation-support "$1/frontend/package.json"

# 2. src/modules.ts, plus this site's own rule and page
cp -R "$here/overlay/." "$1/"
echo "Sample site ready in $1"
