#!/usr/bin/env bash
# Prints the CHANGELOG.md section of one version.
set -euo pipefail

notes=$(awk -v heading="## $1" '$0 == heading { found = 1; next } /^## / { found = 0 } found' CHANGELOG.md)

if [ -z "${notes//[[:space:]]/}" ]; then
	echo "CHANGELOG.md has no section '## $1'" >&2
	exit 1
fi

echo "$notes"
