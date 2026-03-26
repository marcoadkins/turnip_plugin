#!/usr/bin/env zsh
#
# Rebuild the Turnip Step Support plugin for RubyMine.
#
# Usage:
#   ./scripts/rebuild.sh          # clean build
#   ./scripts/rebuild.sh --quick  # incremental build (no clean)
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
RUBYMINE_APP="/Users/macrobook/Applications/RubyMine.app"

export JAVA_HOME="$RUBYMINE_APP/Contents/jbr/Contents/Home"

if [[ ! -d "$JAVA_HOME" ]]; then
  echo "❌ RubyMine JBR not found at $JAVA_HOME"
  echo "   Update RUBYMINE_APP in this script to match your RubyMine installation."
  exit 1
fi

cd "$PROJECT_DIR"

GRADLE_CMD="clean buildPlugin"
if [[ "${1:-}" == "--quick" ]]; then
  GRADLE_CMD="buildPlugin"
  echo "⚡ Quick (incremental) build..."
else
  echo "🔨 Clean build..."
fi

./gradlew $GRADLE_CMD

DIST_ZIP="$PROJECT_DIR/build/distributions/turnip-support-$(grep 'pluginVersion' gradle.properties | cut -d= -f2 | tr -d ' ').zip"

if [[ -f "$DIST_ZIP" ]]; then
  echo ""
  echo "✅ Plugin built successfully!"
  echo "   📦 $DIST_ZIP"
  echo ""
  echo "To install:"
  echo "   RubyMine → Settings → Plugins → ⚙️ → Install Plugin from Disk..."
  echo "   Select: $DIST_ZIP"
  echo "   Restart RubyMine."
else
  echo ""
  echo "❌ Build succeeded but distribution ZIP not found."
  echo "   Check build/distributions/ for output."
  exit 1
fi

