#!/usr/bin/env bash
# Puts an iPhone app file (.ipa) in the private draft release for this version.
# A draft release is visible only to people with write access to the repository.
# Usage: iphone-private-release.sh VERSION FILE.ipa      (needs GH_TOKEN)
set -euo pipefail
VERSION="$1"
IPA="$2"
TAG="iphone-v$VERSION"
TITLE="iPhone app $VERSION (private)"
NOTES="$(mktemp)"

cat > "$NOTES" <<TEXT
Private iPhone app files for version $VERSION. Keep this as a draft: never click Publish on it.

- A file ending in \`-unsigned.ipa\` has no Apple signature. An iPhone or iPad will not install it until it is signed with an Apple account.
- A file ending in \`-signed.ipa\` is the App Store and TestFlight build. It appears once Apple signing is set up.

Each new build of the iphone branch replaces the files here while the version stays the same.
Latest build: commit ${GITHUB_SHA:-unknown}
TEXT

STATE="$(gh release view "$TAG" --json isDraft --jq .isDraft 2>/dev/null || echo none)"
case "$STATE" in
  none)
    gh release create "$TAG" "$IPA" --draft --title "$TITLE" --notes-file "$NOTES" --target "$GITHUB_SHA"
    ;;
  true)
    gh release upload "$TAG" "$IPA" --clobber
    gh release edit "$TAG" --draft --title "$TITLE" --notes-file "$NOTES" --target "$GITHUB_SHA"
    ;;
  *)
    echo "::error title=iPhone release::$TAG has been published, so the private file was not added. Delete that release and its tag, then run the build again."
    exit 1
    ;;
esac
echo "::notice title=iPhone release::$(basename "$IPA") is in the private draft release $TAG (Releases page, visible only to you)."
