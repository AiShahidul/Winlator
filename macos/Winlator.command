#!/bin/sh
ROOT=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
if [ -f "$ROOT/desktop/index.html" ]; then
  APP="$ROOT/desktop/index.html"
else
  APP="$ROOT/../desktop/index.html"
fi
URL="file://$APP"
open -a "Google Chrome" --args --app="$URL" 2>/dev/null || open -a "Microsoft Edge" --args --app="$URL" 2>/dev/null || open "$URL"
