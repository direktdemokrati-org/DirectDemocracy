#!/usr/bin/env bash
# Run Java unit tests for a specific parliament project or all projects.
#
# Usage:
#   ./scripts/run-tests.sh             — run all tests
#   ./scripts/run-tests.sh all         — run all tests
#   ./scripts/run-tests.sh sweden      — run @Tag("sweden") tests
#   ./scripts/run-tests.sh eu          — run @Tag("eu") tests
#   ./scripts/run-tests.sh common      — run @Tag("common") contract tests
#
# Adding a new parliament (e.g. bundestag):
#   1. Create BundestagParliamentTest.java with @Tag("bundestag")
#   2. Add "bundestag" as a case below
#   3. Add the parliament to ParliamentContractTest.parliaments()

set -euo pipefail

PROJECT=${1:-all}
SERVER_DIR="$(cd "$(dirname "$0")/.." && pwd)/server"

case "$PROJECT" in
  sweden)
    echo "Running Sweden tests..."
    mvn -f "$SERVER_DIR/pom.xml" test -Dgroups=sweden
    ;;
  eu)
    echo "Running EU tests..."
    mvn -f "$SERVER_DIR/pom.xml" test -Dgroups=eu
    ;;
  common)
    echo "Running common contract tests..."
    mvn -f "$SERVER_DIR/pom.xml" test -Dgroups=common
    ;;
  all)
    echo "Running all tests..."
    mvn -f "$SERVER_DIR/pom.xml" test
    ;;
  *)
    echo "Unknown project '$PROJECT'."
    echo "Usage: $0 [sweden|eu|common|all]"
    exit 1
    ;;
esac
