#!/usr/bin/env bash
# Runs the named test classes in one Gradle build, their modules in parallel, and prints only each one's result: a PASS
# line, or each failed test with its assertion message and project stack frames. The Linux counterpart of
# run-card-test.ps1, which takes one class.
#
# Examples:
#   ./scripts/run-card-test.sh ShockTest
#   ./scripts/run-card-test.sh com.github.laxika.magicalvibes.service.cast.CastingCostServiceTest
#   ./scripts/run-card-test.sh ShockTest CloneTest com.github.laxika.magicalvibes.layers.LayeredBoardCacheTest
#   ./scripts/run-card-test.sh com.github.laxika.magicalvibes.e2e.CastingScenarios
#
# Usage: run-card-test.sh <TestClass>... [--timeout-seconds N]
#   <TestClass>            A card test's simple name, or any fully qualified class name.
#   --timeout-seconds N    Limit for Gradle startup, compilation and the tests together (1-86400, default 7200).
#
# Exits with Gradle's exit code, 1 when a class named didn't run, 124 on a timeout or 2 on bad arguments. Requires bash and python3.

set -uo pipefail

die() {
    echo "ERROR: $*" >&2
    exit 2
}

test_classes=()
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
            test_classes+=("$1")
            shift
            ;;
    esac
done

(( ${#test_classes[@]} > 0 )) || die "Usage: run-card-test.sh <TestClass>... [--timeout-seconds N]"
[[ "$timeout_seconds" =~ ^[1-9][0-9]{0,4}$ ]] && (( timeout_seconds <= 86400 )) \
    || die "--timeout-seconds must be between 1 and 86400"

repository_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)" || exit 1

# The --tests filters of each test task, and "<class> <project directory> <task name>" for each class to report.
declare -A task_filters=()
class_projects=()
for test_class in "${test_classes[@]}"; do
    [[ "$test_class" =~ ^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*$ ]] \
        || die "Not a test class name: $test_class"
    if [[ "$test_class" != *.* ]]; then
        letter="${test_class:0:1}"
        test_class="com.github.laxika.magicalvibes.cards.${letter,,}.$test_class"
    fi
    if [[ "$test_class" =~ (^|\.)cards\.([a-z])\.[A-Za-z0-9_]+$ ]]; then
        project_directory="magical-vibes-card-test/${BASH_REMATCH[2]}"
        task_name="test"
    elif [[ "$test_class" == *.magicalvibes.e2e.* ]]; then
        project_directory="magical-vibes-e2e"
        task_name="e2eTest"
    else
        project_directory="magical-vibes-application"
        task_name="test"
    fi
    task=":${project_directory//\//:}:$task_name"
    [[ " ${task_filters[$task]:-} " == *" $test_class "* ]] && continue
    task_filters[$task]+=" --tests $test_class"
    class_projects+=("$test_class $project_directory $task_name")
done

gradle_arguments=()
for task in "${!task_filters[@]}"; do
    read -ra filters <<< "${task_filters[$task]}"
    gradle_arguments+=("$task" "${filters[@]}")
done

# The log of a build of one module is that module's; one of several modules is the repository's.
build_directory="$repository_root/build"
(( ${#task_filters[@]} == 1 )) && build_directory="$repository_root/$project_directory/build"
mkdir -p "$build_directory" || exit 1
log="$build_directory/card-test.log"

cd "$repository_root" || exit 1
started_at="$(date +%s.%N)"
timeout --kill-after=30 "$timeout_seconds" \
    sh ./gradlew "${gradle_arguments[@]}" --continue --console=plain > "$log" 2>&1 < /dev/null
exit_code=$?

if (( exit_code == 124 || exit_code == 137 )); then
    echo "TIMEOUT after $timeout_seconds seconds - ${test_classes[*]} did not finish"
    echo "Full log: $log"
    exit 124
fi

python3 - "$log" "$exit_code" "$started_at" "${class_projects[@]}" <<'PYTHON'
import glob
import os
import re
import sys
import xml.etree.ElementTree as ElementTree

log, exit_code, started_at, *class_projects = sys.argv[1:]
exit_code = int(exit_code)
with open(log, encoding="utf-8", errors="replace") as file:
    log_lines = file.read().splitlines()


def report(test_class, project, task_name):
    """Prints how test_class went and returns whether it passed, or None when it left no result."""
    task = ":" + project.replace("/", ":") + ":" + task_name
    reused = any(re.fullmatch(rf"> Task {re.escape(task)} (UP-TO-DATE|FROM-CACHE)", line) for line in log_lines)
    # A @Nested class has a result file of its own: TEST-Outer$Inner.xml.
    base = os.path.join(glob.escape(f"{project}/build/test-results/{task_name}"), "TEST-" + test_class)
    suites = [ElementTree.parse(path).getroot()
              for path in sorted(glob.glob(base + ".xml") + glob.glob(base + "$*.xml"))
              if reused or os.path.getmtime(path) >= float(started_at)]
    if not suites:
        return None
    cases = [case for suite in suites for case in suite.iter("testcase")]
    failed = []
    for case in cases:
        problem = case.find("failure")
        if problem is None:
            problem = case.find("error")
        if problem is not None:
            failed.append((case.get("name"), problem.text or problem.get("message") or ""))
    if not failed:
        skipped = sum(int(suite.get("skipped")) for suite in suites)
        seconds = sum(float(suite.get("time")) for suite in suites)
        print(f"PASS {test_class} - {len(cases)} tests, {skipped} skipped, {seconds:.1f}s"
              + (" (up-to-date, not re-run)" if reused else ""))
        return True
    print(f"FAIL {test_class} - {len(failed)} of {len(cases)} tests failed")
    for name, text in failed:
        print(f"\n- {name}")
        lines = [line for line in text.splitlines()
                 if not re.match(r"\s*at ", line) or "magicalvibes" in line]
        for line in lines[:25]:
            print(f"    {line}")
        if len(lines) > 25:
            print("    ...")
    print()
    return False


results = {test_class: report(test_class, project, task_name)
           for test_class, project, task_name in (entry.split(" ") for entry in class_projects)}
missing = [test_class for test_class, passed in results.items() if passed is None]
if missing:
    # Gradle accepts a filter that matches nothing as long as another one of the task matches.
    print(f"BUILD FAILED (exit {exit_code}) - did not run: " + ", ".join(missing) if exit_code
          else "NOT FOUND - no such test class: " + ", ".join(missing))
if missing and exit_code:
    errors = [line for line in log_lines
              if re.search(r"\berror\b|FAILURE:|Caused by|No tests found", line, re.IGNORECASE)]
    for line in errors[:40]:
        print(f"  {line}")
    print("  --- log tail ---")
    for line in log_lines[-15:]:
        print(f"  {line}")

if exit_code or missing:
    print(f"\nFull log: {log}")
sys.exit(exit_code or (1 if missing else 0))
PYTHON
