#!/usr/bin/env bash
# Runs one test class and prints only its result: a PASS line, or each failed test with its assertion message and
# project stack frames. The Linux counterpart of run-card-test.ps1.
#
# Examples:
#   ./scripts/run-card-test.sh ShockTest
#   ./scripts/run-card-test.sh com.github.laxika.magicalvibes.service.cast.CastingCostServiceTest
#
# Usage: run-card-test.sh <TestClass> [--timeout-seconds N]
#   <TestClass>            A card test's simple name, or any fully qualified class name.
#   --timeout-seconds N    Limit for Gradle startup, compilation and the test together (1-86400, default 7200).
#
# Exits with Gradle's exit code, 124 on a timeout or 2 on bad arguments. Requires bash and python3.

set -uo pipefail

die() {
    echo "ERROR: $*" >&2
    exit 2
}

test_class=""
timeout_seconds=7200
while (( $# > 0 )); do
    case "$1" in
        --timeout-seconds)
            (( $# >= 2 )) || die "--timeout-seconds needs a value"
            timeout_seconds="$2"
            shift 2
            ;;
        -*)
            die "Unknown option: $1"
            ;;
        *)
            [[ -z "$test_class" ]] || die "Only one test class can be run at a time"
            test_class="$1"
            shift
            ;;
    esac
done

[[ -n "$test_class" ]] || die "Usage: run-card-test.sh <TestClass> [--timeout-seconds N]"
[[ "$test_class" =~ ^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*$ ]] \
    || die "Not a single test class name: $test_class"
[[ "$timeout_seconds" =~ ^[1-9][0-9]{0,4}$ ]] && (( timeout_seconds <= 86400 )) \
    || die "--timeout-seconds must be between 1 and 86400"

repository_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)" || exit 1

if [[ "$test_class" != *.* ]]; then
    letter="${test_class:0:1}"
    test_class="com.github.laxika.magicalvibes.cards.${letter,,}.$test_class"
fi
if [[ "$test_class" =~ (^|\.)cards\.([a-z])\.[A-Za-z0-9_]+$ ]]; then
    project_directory="magical-vibes-card-test/${BASH_REMATCH[2]}"
else
    project_directory="magical-vibes-application"
fi
task=":${project_directory//\//:}:test"

build_directory="$repository_root/$project_directory/build"
mkdir -p "$build_directory" || exit 1
log="$build_directory/card-test.log"

cd "$repository_root" || exit 1
started_at="$(date +%s.%N)"
timeout --kill-after=30 "$timeout_seconds" \
    sh ./gradlew "$task" --tests "$test_class" --console=plain > "$log" 2>&1 < /dev/null
exit_code=$?

if (( exit_code == 124 || exit_code == 137 )); then
    echo "TIMEOUT after $timeout_seconds seconds - $test_class did not finish"
    echo "Full log: $log"
    exit 124
fi

python3 - "$test_class" "$task" "$build_directory/test-results/test" "$log" "$exit_code" "$started_at" <<'PYTHON'
import glob
import os
import re
import sys
import xml.etree.ElementTree as ElementTree

test_class, task, results, log, exit_code, started_at = sys.argv[1:]
exit_code = int(exit_code)
with open(log, encoding="utf-8", errors="replace") as file:
    log_lines = file.read().splitlines()

# A @Nested class has a result file of its own: TEST-Outer$Inner.xml.
base = os.path.join(glob.escape(results), "TEST-" + test_class)
paths = sorted(glob.glob(base + ".xml") + glob.glob(base + "$*.xml"))

if exit_code == 0:
    suites = [ElementTree.parse(path).getroot() for path in paths]
    tests = sum(int(suite.get("tests")) for suite in suites)
    skipped = sum(int(suite.get("skipped")) for suite in suites)
    seconds = sum(float(suite.get("time")) for suite in suites)
    reused = any(re.fullmatch(rf"> Task {re.escape(task)} (UP-TO-DATE|FROM-CACHE)", line) for line in log_lines)
    print(f"PASS {test_class} - {tests} tests, {skipped} skipped, {seconds:.1f}s"
          + (" (up-to-date, not re-run)" if reused else ""))
    sys.exit(0)

cases = [case for path in paths if os.path.getmtime(path) >= float(started_at)
         for case in ElementTree.parse(path).getroot().iter("testcase")]
failed = []
for case in cases:
    problem = case.find("failure")
    if problem is None:
        problem = case.find("error")
    if problem is not None:
        failed.append((case.get("name"), problem.text or problem.get("message") or ""))

if failed:
    print(f"FAIL {test_class} - {len(failed)} of {len(cases)} tests failed")
    for name, text in failed:
        print(f"\n- {name}")
        lines = [line for line in text.splitlines()
                 if not re.match(r"\s*at ", line) or "magicalvibes" in line]
        for line in lines[:25]:
            print(f"    {line}")
        if len(lines) > 25:
            print("    ...")
else:
    print(f"BUILD FAILED (exit {exit_code}) - {test_class} did not run")
    errors = [line for line in log_lines
              if re.search(r"\berror\b|FAILURE:|Caused by|No tests found", line, re.IGNORECASE)]
    for line in errors[:40]:
        print(f"  {line}")
    print("  --- log tail ---")
    for line in log_lines[-15:]:
        print(f"  {line}")

print(f"\nFull log: {log}")
PYTHON
report_code=$?

(( exit_code != 0 )) && exit "$exit_code"
exit "$report_code"
