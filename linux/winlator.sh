#!/bin/sh
# Open the Winlator desktop on Linux.
set -e
ROOT=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
if [ -f "$ROOT/desktop/index.html" ]; then
  APP="$ROOT/desktop/index.html"
elif [ -f "$ROOT/../desktop/index.html" ]; then
  APP="$ROOT/../desktop/index.html"
else
  echo "Could not find desktop/index.html" >&2
  exit 1
fi
URL="file://$APP"

open_app() {
  "$1" --app="$URL" >/dev/null 2>&1 &
}

for cmd in google-chrome google-chrome-stable chromium chromium-browser microsoft-edge microsoft-edge-stable brave-browser; do
  if command -v "$cmd" >/dev/null 2>&1; then
    open_app "$cmd"
    exit 0
  fi
done

if command -v firefox >/dev/null 2>&1; then
  firefox "$URL" >/dev/null 2>&1 &
  exit 0
fi

if command -v xdg-open >/dev/null 2>&1; then
  xdg-open "$URL" >/dev/null 2>&1 &
  exit 0
fi

echo "Install Chrome, Chromium, Edge, Brave, or Firefox, then run this script again." >&2
exit 1
