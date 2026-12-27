#!/usr/bin/env bash
# Claims review tasks from the dashboard's active run, reviews each card with Claude and
# publishes card-test changes and new bugs-to-fix.md entries to main. Linux counterpart of review-worker.ps1, which uses Codex.
#
# Example:
#   ./scripts/review-worker.sh --server-url http://localhost:8091
#
# Options:
#   --server-url URL     Review server (default http://localhost:8091).
#   --worker-id ID       Name shown in the dashboard (default: the checkout folder name).
#   --poll-seconds N     Delay between checks for work and between retries (1-3600, default 5).
#   --max-failures N     Stop after this many failed reviews in a row, so that a usage limit or
#                        an expired login does not fail the whole queue (default 3).
#
# The run created in the dashboard supplies the model and effort.
# Requires bash, git, curl, flock, python3, node (for the MCP servers) and claude on PATH.

set -uo pipefail

script_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
json_helper="$script_directory/review_worker_json.py"
database_pattern='^magical-vibes-review-server/review-run-[0-9]+\.sqlite(-journal)?$|^magical-vibes-review-server/review-active-run\.txt$'
card_test_pattern='^magical-vibes-card-test/[a-z]/src/test/java/.+/cards/[^/]+/[^/]+\.java$'
maximum_push_attempts=30
result_schema='{"type":"object","properties":{"outcome":{"type":"string","enum":["PASS","FINDINGS","ERROR"]},"cardName":{"type":"string"},"findings":{"type":"array","items":{"type":"string"}},"newBugs":{"type":"array","items":{"type":"object","properties":{"title":{"type":"string"},"description":{"type":"string"}},"required":["title","description"],"additionalProperties":false}},"executionError":{"type":["string","null"]}},"required":["outcome","cardName","findings","newBugs","executionError"],"additionalProperties":false}'

# Functions that can fail return non-zero and leave the reason here.
failure=""
claude_pid=""

die() {
    echo "ERROR: $*" >&2
    exit 1
}

warn() {
    echo "WARNING: $*" >&2
}

fail() {
    failure="$*"
    return 1
}

json() {
    python3 "$json_helper" "$@"
}

# Sets git_output to standard output only, so that warnings are never read as data.
git_in() {
    local root="$1" error_file status
    shift
    error_file="$(mktemp)"
    git_output="$(git -C "$root" "$@" 2> "$error_file")"
    status=$?
    git_error="$(< "$error_file")"
    rm -f "$error_file"
    (( status == 0 )) || failure="Git $* failed: $git_error $git_output"
    return "$status"
}

# Sets changed_paths to tracked and untracked changes, leaving out the review database.
read_changed_paths() {
    local root="$1" list path
    local -A seen=()
    changed_paths=()
    list="$(mktemp)"
    if ! { git -C "$root" diff --name-only -z HEAD && git -C "$root" ls-files --others --exclude-standard -z; } > "$list" 2> /dev/null; then
        rm -f "$list"
        fail "Could not list the changed files."
        return
    fi
    while IFS= read -r -d '' path; do
        [[ "$path" =~ $database_pattern || -n "${seen[$path]-}" ]] && continue
        seen[$path]=1
        changed_paths+=("$path")
    done < "$list"
    rm -f "$list"
}

join_paths() {
    local joined
    joined="$(printf '%s, ' "$@")"
    echo "${joined%, }"
}

assert_checkout() {
    local root="$1"
    git_in "$root" branch --show-current || return
    [[ "$git_output" == "main" ]] || { fail "Review workers must stay on main."; return; }
    read_changed_paths "$root" || return
    (( ${#changed_paths[@]} == 0 )) ||
        fail "The checkout has unrelated or unfinished changes: $(join_paths "${changed_paths[@]}"). Preserve or publish them before restarting this worker."
}

# Rebases onto the fetched origin/main when it has commits that are missing locally.
sync_with_origin() {
    local root="$1" status rebase_failure
    git_in "$root" merge-base --is-ancestor origin/main HEAD
    status=$?
    (( status == 0 )) && return 0
    (( status == 1 )) || { fail "Could not compare main histories. Local commits were preserved. $git_error"; return; }
    git_in "$root" rebase origin/main && return 0
    rebase_failure="$git_error $git_output"
    git_in "$root" rebase --abort
    fail "Rebase conflict; local commits were preserved for recovery. $rebase_failure"
}

review_prompt() {
    local task="$1" set_code number
    set_code="$(json field "$task" setCode)"
    number="$(json field "$task" collectorNumber)"
    cat <<PROMPT
/review-card $set_code $number

You are running unattended in a review worker. Do not ask questions, wait for confirmation or present options; choose the best approach and finish the review. Where these instructions differ from the skill, follow these.

The shared implementation is $(json field "$task" className), at $(json field "$task" sourcePath). Review the full shared implementation and related card faces even when this printing is a reprint. A registration-only check is insufficient.

Gathering context:
- Skip scripts/implement-card-context.sh, which is not among the allowed commands. Get the oracle text with the scryfall get_card tool and rulings with get_rulings. Its automatic MTGJSON fallback is an accepted source.
- Find the implementation and tests by file name under magical-vibes-card and magical-vibes-card-test.
- Run one plain read-only command per Bash call (grep, find, ls, cat, sed -n, git log, git show, git diff). Other commands are denied.

Card tests:
- Edit only the test classes that belong to this card and its related faces, under magical-vibes-card-test/{letter}/src/test/java/.../cards/{letter}/. Everything else is read-only: card classes, effects, predicates, docs, the test harness and effect tests, even one named after this card (for Pacifism edit PacifismTest.java, never PacifismEffectTest.java). Any other edit makes the worker reject the review.
- Check every existing test of this card against the rules. Change one only when it is wrong, or when an existing harness helper can replace several of its lines without changing its behavior or coverage.
- Every test class of this card needs @CardUsed({...}) listing each concrete card class it constructs, support cards included. Add or correct class- and method-level annotations as needed.
- Add focused harness tests when oracle coverage is incomplete or you find realistic edge cases. For a real bug that is not documented yet, add a test that fails because of it, leave it failing and report the bug.
- Use real cards, preferably from the tested card's set and otherwise from as few sets as possible. Look up their real mana costs and parameters with get_card.
- Do not launch Gradle or run tests. The worker publishes the test changes and the CI server compiles and runs them. Untested changes are not an executionError.

Documented bugs:
- bugs-to-fix.md lists the known rules defects. Before you add a failing test or report a bug, search it, and also required-by-multiplayer.md and missing-features-to-do.md, for the same defect. Search by the mechanic, the engine class and the cards involved, because an entry often covers many cards and may not name this one. Two descriptions of the same cause are the same defect.
- When a defect is already documented, skip it: no newBugs entry and no new failing test. Still list it in findings, naming the file and entry number.
- Put every other confirmed rules defect in newBugs. The worker adds these to bugs-to-fix.md with the next number and the date, so do not edit that file. Use one entry per cause. Leave out convention problems, suspicions you could not confirm in the code, and defects that only show with more than two players; those belong in findings only.
- title is one sentence saying what goes wrong, without a number. description is plain prose paragraphs, without headings or lists: what the card or rule requires, what the engine does instead and where (class and method), the likely fix, and the class and display name of the failing test you added. Confirm every Comprehensive Rules number with the rules get_rule tool before you cite it.

Do not stage, commit, push or switch branches, and do not write or delete files under scripts/result; the structured result replaces them.

Result:
- outcome is FINDINGS when there are real problems and PASS otherwise. PASS is a verdict on the card and does not claim that tests succeeded.
- findings has one entry per bug, saying what is wrong and why it matters. Leave out test code, test names, patches and coverage commentary. Every newBugs entry also has a finding. Report problems you see in effect tests here too.
- cardName is the actual oracle card name.
- If the review cannot be completed, return ERROR with empty findings and newBugs and the reason in executionError. Never report a tool failure as a card bug. For completed reviews executionError is null.
PROMPT
}

stop_claude() {
    [[ -n "$claude_pid" ]] || return 0
    kill "$claude_pid" 2> /dev/null
    wait "$claude_pid" 2> /dev/null
    claude_pid=""
}

run_claude() {
    local root="$1" task="$2" directory="$3" grace=10
    review_prompt "$task" > "$directory/prompt.txt"
    # The tracked project settings allow Git writes and Gradle, so those need explicit denials.
    (
        cd "$root" && exec claude --print \
            --model "$(json field "$task" model)" \
            --effort "$(json field "$task" reasoningEffort)" \
            --output-format stream-json --verbose \
            --json-schema "$result_schema" \
            --no-session-persistence \
            --strict-mcp-config --mcp-config .mcp.json \
            --permission-mode dontAsk \
            --tools Bash Read Edit Write Skill ToolSearch WebSearch WebFetch \
            --allowedTools mcp__scryfall mcp__rules Read Skill WebSearch WebFetch \
            'Edit(magical-vibes-card-test/**)' 'Write(magical-vibes-card-test/**)' \
            'Bash(grep *)' 'Bash(find *)' 'Bash(ls *)' 'Bash(cat *)' 'Bash(head *)' 'Bash(tail *)' 'Bash(wc *)' 'Bash(sed -n *)' \
            'Bash(git log *)' 'Bash(git show *)' 'Bash(git diff *)' 'Bash(git status *)' \
            --disallowedTools 'Bash(git -C *)' 'Bash(git add *)' 'Bash(git commit *)' 'Bash(git push *)' 'Bash(git pull *)' \
            'Bash(git stash *)' 'Bash(git checkout *)' 'Bash(git switch *)' 'Bash(git restore *)' 'Bash(git reset *)' \
            'Bash(git rebase *)' 'Bash(git merge *)' 'Bash(git rm *)' 'Bash(git mv *)' 'Bash(git clean *)' \
            'Bash(./gradlew *)' 'Bash(gradle *)' 'Bash(bash *)'
    ) < "$directory/prompt.txt" > "$directory/claude.jsonl" 2> "$directory/claude-errors.log" 9>&- &
    claude_pid=$!
    while kill -0 "$claude_pid" 2> /dev/null; do
        # A finished review can leave the CLI process hanging; its result is already in the log.
        if tail -n 5 "$directory/claude.jsonl" 2> /dev/null | grep -q '"type": *"result"'; then
            (( grace-- > 0 )) || break
        fi
        sleep 1
    done
    stop_claude
}

commit_co_author() {
    if [[ "$1" =~ ^claude-([a-z]+)-([0-9]+)(-([0-9]{1,2}))?$ ]]; then
        echo "Claude ${BASH_REMATCH[1]^} ${BASH_REMATCH[2]}${BASH_REMATCH[4]:+.${BASH_REMATCH[4]}}"
    else
        echo "Claude"
    fi
}

# Commits the new bugs on top of the tests. Runs after each rebase, so that the numbers follow the
# entries other workers have pushed. Sets bugs_committed.
commit_bugs() {
    local root="$1" task="$2" directory="$3" added
    bugs_committed=false
    added="$(json file-bugs "$directory/bugs.json" "$task" "$directory/result.json" "$root/bugs-to-fix.md")" ||
        { fail "Could not update bugs-to-fix.md."; return; }
    (( added > 0 )) || return 0
    printf 'Document bugs found reviewing %s %s\n\n%s\n' "$(json field "$task" setCode)" "$(json field "$task" collectorNumber)" \
        "$(tail -n 2 "$directory/commit-message.txt")" > "$directory/bugs-commit-message.txt"
    git_in "$root" add -- bugs-to-fix.md || return
    git_in "$root" commit --only --file "$directory/bugs-commit-message.txt" -- bugs-to-fix.md || return
    bugs_committed=true
}

# Takes the bug commit back so that the tests can be rebased without a conflict in bugs-to-fix.md.
undo_bug_commit() {
    local root="$1"
    [[ "$bugs_committed" == true ]] || return 0
    git_in "$root" reset --soft HEAD~1 && git_in "$root" restore --source=HEAD --staged --worktree -- bugs-to-fix.md || return
    bugs_committed=false
}

# Commits changed_paths and the new bugs and pushes them to main. Sets published_commit, which stays
# empty when there is nothing to publish.
publish_changes() {
    local root="$1" task="$2" reviewed_commit="$3" directory="$4" attempt push_failure delay model
    published_commit=""
    bugs_committed=false
    (( ${#changed_paths[@]} > 0 )) || [[ "$(json bug-count "$directory/bugs.json")" != 0 ]] || return 0
    model="$(json field "$task" model)"
    printf 'Review %s %s tests\n\nReview run %s, model %s, reasoning %s.\n\nCo-Authored-By: %s <noreply@anthropic.com>\n' \
        "$(json field "$task" setCode)" "$(json field "$task" collectorNumber)" "$(json field "$task" runId)" \
        "$model" "$(json field "$task" reasoningEffort)" "$(commit_co_author "$model")" > "$directory/commit-message.txt"
    if (( ${#changed_paths[@]} > 0 )); then
        git_in "$root" add -- "${changed_paths[@]}" || return
        git_in "$root" commit --only --file "$directory/commit-message.txt" -- "${changed_paths[@]}" || return
    fi
    for (( attempt = 1; ; attempt++ )); do
        git_in "$root" fetch origin main || return
        sync_with_origin "$root" || return
        commit_bugs "$root" "$task" "$directory" || return
        (( ${#changed_paths[@]} > 0 )) || [[ "$bugs_committed" == true ]] || return 0
        if git_in "$root" push origin main; then
            git_in "$root" rev-parse HEAD || return
            published_commit="$git_output"
            return 0
        fi
        push_failure="$git_error"
        (( attempt < maximum_push_attempts )) ||
            { fail "Could not push after $maximum_push_attempts attempts. Commit was preserved. $push_failure"; return; }
        git_in "$root" fetch origin main || return
        if git_in "$root" merge-base --is-ancestor origin/main HEAD; then
            fail "Push failed without a main race. Commit was preserved. $push_failure"
            return
        fi
        undo_bug_commit "$root" || return
        delay=$(( 500 * (attempt < 10 ? attempt : 10) + RANDOM % 1001 ))
        warn "Remote main advanced during publication. Retrying push ($((attempt + 1))/$maximum_push_attempts) in $delay ms."
        sleep "$(printf '%d.%03d' $((delay / 1000)) $((delay % 1000)))"
    done
}

on_reviewed_commit() {
    local root="$1" reviewed_commit="$2"
    git_in "$root" branch --show-current && [[ "$git_output" == "main" ]] &&
        git_in "$root" rev-parse HEAD && [[ "$git_output" == "$reviewed_commit" ]]
}

# Writes the server result to $directory/result.json and sets stop_worker when the checkout needs attention.
review_task() {
    local root="$1" task="$2" directory="$3" reviewed_commit path result="$3/result.json"
    local -a unexpected=()
    stop_worker=false
    git_in "$root" rev-parse HEAD || return
    reviewed_commit="$git_output"
    run_claude "$root" "$task" "$directory"
    json parse "$directory/claude.jsonl" "$task" "$reviewed_commit" "$result" "$directory/bugs.json" || { fail "Could not save the review result."; return; }
    read_changed_paths "$root" || return
    for path in ${changed_paths[@]+"${changed_paths[@]}"}; do
        [[ "$path" =~ $card_test_pattern ]] || unexpected+=("$path")
    done
    if ! on_reviewed_commit "$root" "$reviewed_commit"; then
        json execution-error "$result" "Claude changed the branch or Git history; work was preserved."
        stop_worker=true
    elif (( ${#unexpected[@]} > 0 )); then
        json execution-error "$result" "Claude changed disallowed files: $(join_paths "${unexpected[@]}"). Changes were preserved."
        stop_worker=true
    elif [[ "$(json field "$result" outcome)" == "ERROR" ]]; then
        (( ${#changed_paths[@]} == 0 )) || stop_worker=true
    elif publish_changes "$root" "$task" "$reviewed_commit" "$directory"; then
        [[ -z "$published_commit" ]] || json published "$result" "$published_commit"
    else
        json publication-error "$result" "$failure"
        stop_worker=true
    fi
}

# Returns 0 once the server has the result and 1 when the upload should be retried. Exits when the worker must stop.
upload_pending() {
    local pending="$1" server_url="$2" status reason
    [[ "$(json field "$pending" serverUrl)" == "$server_url" ]] ||
        die "The pending result belongs to $(json field "$pending" serverUrl); restart using that server URL."
    status="$(json body "$pending" | curl --silent --show-error --max-time 30 --output /dev/null --write-out '%{http_code}' \
        --header 'Content-Type: application/json; charset=utf-8' --data-binary @- \
        "$server_url/api/tasks/$(json field "$pending" taskId)/result")"
    case "$status" in
        2??) ;;
        429) warn "The server is busy. Retrying the upload without reviewing again."; return 1 ;;
        4??)
            mv "$pending" "$(dirname "$pending")/rejected-result-$(date +%s)-$$.json"
            die "The server rejected this result (HTTP $status). It was preserved in the worker directory; inspect the task before restarting." ;;
        *) warn "Could not upload the saved result (HTTP $status). Retrying the upload without reviewing again."; return 1 ;;
    esac
    if [[ "$(json field "$pending" stop)" == "true" ]]; then
        reason="$(json field "$pending" result executionError)$(json field "$pending" result publicationError)"
        rm -f "$pending"
        die "The result was saved to the server. Worker stopped with changes preserved: $reason Resolve the checkout or publication failure before restarting."
    fi
    rm -f "$pending"
}

is_claude_model() {
    [[ "$1" == *claude* || "$1" =~ ^(opus|sonnet|haiku|fable)(\[1m\])?$ ]]
}

main() {
    local server_url="http://localhost:8091" worker_id="" poll_seconds=5 maximum_failures=3
    while (( $# > 0 )); do
        case "$1" in
            -h | --help) sed -n '2,17p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
            --server-url | --worker-id | --poll-seconds | --max-failures) (( $# > 1 )) || die "$1 needs a value." ;;
            *) die "Unknown argument: $1" ;;
        esac
        case "$1" in
            --server-url) server_url="$2" ;;
            --worker-id) worker_id="$2" ;;
            --poll-seconds) poll_seconds="$2" ;;
            --max-failures) maximum_failures="$2" ;;
        esac
        shift 2
    done
    server_url="${server_url%/}"
    [[ "$server_url" =~ ^https?://[^/]+ ]] || die "--server-url must be an absolute HTTP URL."
    [[ "$poll_seconds" =~ ^[1-9][0-9]{0,3}$ ]] && (( poll_seconds <= 3600 )) || die "--poll-seconds must be between 1 and 3600."
    [[ "$maximum_failures" =~ ^[1-9][0-9]{0,3}$ ]] || die "--max-failures must be a positive integer."
    local command
    for command in git curl flock python3 node claude; do
        command -v "$command" > /dev/null 2>&1 || die "The '$command' command was not found on PATH."
    done

    local root worker_directory pending overview model status task directory failures=0
    root="$(cd "$script_directory/.." && pwd)"
    worker_id="${worker_id:-$(basename "$root")}"
    worker_directory="$root/magical-vibes-review-server/build/worker"
    pending="$worker_directory/pending-result.json"
    task="$worker_directory/claimed-task.json"
    mkdir -p "$worker_directory"
    exec 9> "$worker_directory/worker.lock"
    flock --nonblock 9 || die "Another review worker is already using this checkout."
    trap 'stop_claude; exit 130' INT TERM
    echo "Review worker $worker_id connected to $server_url. Stop with Ctrl+C."

    while true; do
        if [[ -f "$pending" ]]; then
            upload_pending "$pending" "$server_url" || { sleep "$poll_seconds"; continue; }
        fi
        (( failures < maximum_failures )) ||
            die "Stopped after $failures failed reviews in a row. The last log is in $directory. Requeue the failed tasks from the dashboard once the cause is fixed."
        assert_checkout "$root" || die "$failure"
        if ! overview="$(curl --silent --show-error --fail --max-time 30 "$server_url/api/overview")" ||
            ! model="$(json active-model <<< "$overview")"; then
            warn "Review server unavailable."
            sleep "$poll_seconds"
            continue
        fi
        [[ -n "$model" ]] || { sleep "$poll_seconds"; continue; }
        if ! is_claude_model "$model"; then
            warn "The active run uses $model, which this worker cannot run. Waiting for a run with a Claude model."
            sleep "$poll_seconds"
            continue
        fi
        if ! git_in "$root" fetch origin main; then
            warn "$failure"
            sleep "$poll_seconds"
            continue
        fi
        sync_with_origin "$root" || die "$failure"
        status="$(json claim "$worker_id" | curl --silent --show-error --max-time 30 --output "$task" --write-out '%{http_code}' \
            --header 'Content-Type: application/json; charset=utf-8' --data-binary @- "$server_url/api/tasks/claim")"
        case "$status" in
            200) ;;
            204) sleep "$poll_seconds"; continue ;;
            4??) die "The server rejected the claim (HTTP $status): $(cat "$task")" ;;
            *) warn "Could not claim a task (HTTP $status)."; sleep "$poll_seconds"; continue ;;
        esac
        directory="$worker_directory/$(json field "$task" attemptToken)"
        mkdir -p "$directory"
        mv "$task" "$directory/task.json"
        echo "Run $(json field "$directory/task.json" runId): $(json field "$directory/task.json" setCode) $(json field "$directory/task.json" collectorNumber), $(json field "$directory/task.json" model) / $(json field "$directory/task.json" reasoningEffort)"
        review_task "$root" "$directory/task.json" "$directory" || die "$failure"
        json pending "$server_url" "$directory/task.json" "$directory/result.json" "$stop_worker" "$pending.tmp" &&
            mv "$pending.tmp" "$pending" || die "Could not save the review result in $directory."
        if [[ "$(json field "$directory/result.json" outcome)" == "ERROR" ]]; then
            failures=$((failures + 1))
            warn "$(json field "$directory/result.json" executionError)"
        else
            failures=0
        fi
        json summary "$directory/result.json"
    done
}

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
    main "$@"
fi
