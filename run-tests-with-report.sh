#!/bin/sh

cd "$(dirname "$0")" || exit 1

report="$PWD/target/cucumber-report.html"
run_started=$(mktemp) || exit 1
trap 'rm -f "$run_started"' EXIT

test_status=0
./mvnw clean test "$@" || test_status=$?

if [ -s "$report" ] && [ "$report" -nt "$run_started" ]; then
    open "$report" || printf 'Open the Cucumber report at %s\n' "$report" >&2
fi

exit "$test_status"
