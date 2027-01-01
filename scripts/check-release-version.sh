#!/usr/bin/env bash
# Release gate for the in-app updater. Run before tagging a release:
#   scripts/check-release-version.sh v0.0.2
# It checks that the tag matches versionName, and that versionCode is higher than the
# versionCode of the newest earlier vX.Y.Z tag. The updater only compares versionName
# before opening the release page, so without a versionCode bump the manually
# downloaded APK could not be installed over the previous version.
set -euo pipefail

tag="${1:?usage: check-release-version.sh <tag, e.g. v0.0.2>}"
gradle="app/build.gradle.kts"

read_name() { sed -n 's/^[[:space:]]*versionName = "\(.*\)"[[:space:]]*$/\1/p' "$1" | head -1; }
read_code() { sed -n 's/^[[:space:]]*versionCode = \([0-9][0-9]*\)[[:space:]]*$/\1/p' "$1" | head -1; }

if ! [[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "FAIL: release tag must look like vX.Y.Z, got '$tag'" >&2
  exit 1
fi

name=$(read_name "$gradle")
code=$(read_code "$gradle")
if [ -z "$name" ] || [ -z "$code" ]; then
  echo "FAIL: cannot read versionName/versionCode from $gradle" >&2
  exit 1
fi
if [ "$tag" != "v$name" ]; then
  echo "FAIL: tag $tag does not match versionName $name (expected v$name)" >&2
  exit 1
fi

# The newest plain release tag lower than this one. Preview tags are ignored.
prev=""
while read -r t; do
  [ "$t" = "$tag" ] && continue
  lower=$(printf '%s\n%s\n' "$t" "$tag" | sort -V | head -1)
  if [ "$lower" = "$t" ]; then
    if [ -z "$prev" ] || [ "$(printf '%s\n%s\n' "$prev" "$t" | sort -V | tail -1)" = "$t" ]; then
      prev="$t"
    fi
  fi
done < <(git tag --list 'v[0-9]*.[0-9]*.[0-9]*' | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' || true)

if [ -z "$prev" ]; then
  echo "OK: $tag, versionName $name, versionCode $code (no earlier release tag)"
  exit 0
fi

prev_code=$(git show "$prev:$gradle" | sed -n 's/^[[:space:]]*versionCode = \([0-9][0-9]*\)[[:space:]]*$/\1/p' | head -1)
if [ -z "$prev_code" ]; then
  echo "FAIL: cannot read versionCode of $prev" >&2
  exit 1
fi
if [ "$code" -le "$prev_code" ]; then
  echo "FAIL: versionCode $code is not higher than $prev_code of $prev. Bump versionCode in $gradle." >&2
  exit 1
fi
echo "OK: $tag, versionName $name, versionCode $code (was $prev_code in $prev)"
