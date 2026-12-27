#!/usr/bin/env bash
# Checks review-worker.sh with a fake Claude CLI, temporary local Git repositories and a stub
# review server. Never invokes a model or contacts the project's remote.
set -uo pipefail

scripts="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
server_pid=""
trap '[[ -z "$server_pid" ]] || kill "$server_pid"; rm -rf "$work"' EXIT
source "$scripts/review-worker.sh"

test_path='magical-vibes-card-test/a/src/test/java/example/cards/a/FirstCardTest.java'
push_retries=0
# Shortens every wait and counts those before another push; waiting for Claude to finish also sleeps.
sleep() {
    [[ "${FUNCNAME[1]}" != publish_changes ]] || push_retries=$((push_retries + 1))
    command sleep 0.05
}

check() {
    local message="$1"
    shift
    "$@" || { echo "FAIL $message" >&2; exit 1; }
}

result_is() {
    local actual
    actual="$(json field "$directory/result.json" "$1")"
    [[ "$actual" == "$2" ]] || { echo "$1 was '$actual', expected '$2'" >&2; cat "$directory/result.json" >&2; return 1; }
}

mkdir "$work/bin"
cat > "$work/bin/claude" <<'FAKE'
#!/usr/bin/env bash
prompt="$(cat)"
printf '%s\n' "$@" > "$FAKE_LOG"
[[ "$prompt" == "/review-card INR 14b"* ]] || exit 9
echo 'non-JSON diagnostic'
outcome="${FAKE_OUTCOME:-FINDINGS}"
[[ -z "${FAKE_EDIT:-}" ]] || echo '// regression' >> "$FAKE_EDIT"
[[ -z "${FAKE_COMMIT:-}" ]] || git commit --quiet --allow-empty -m rogue
[[ "$outcome" != CRASH ]] || exit 1
case "$outcome" in
    FINDINGS) review='{"outcome":"FINDINGS","cardName":"Æther Adept","findings":["The target — is wrong."],"executionError":null}' ;;
    PASS) review='{"outcome":"PASS","cardName":"First Card","findings":[],"executionError":null}' ;;
    CONTRADICTION) review='{"outcome":"PASS","cardName":"First Card","findings":["Bug"],"executionError":null}' ;;
    ERROR) review='{"outcome":"ERROR","cardName":"First Card","findings":[],"executionError":"Oracle lookup was unavailable"}' ;;
    LIMIT) echo '{"type":"result","subtype":"success","is_error":true,"result":"Usage limit reached","total_cost_usd":0,"modelUsage":{}}'; exit 1 ;;
esac
review="${review%\}},\"newBugs\":${FAKE_BUGS:-[]}}"
echo '{"type":"result","subtype":"success","is_error":false,"total_cost_usd":0.25,"modelUsage":{"a":{"inputTokens":10,"outputTokens":5,"cacheReadInputTokens":800,"cacheCreationInputTokens":190},"b":{"inputTokens":1,"outputTokens":2,"cacheReadInputTokens":0,"cacheCreationInputTokens":0}},"structured_output":'"$review"'}'
[[ -z "${FAKE_HANG:-}" ]] || exec sleep 600
FAKE
chmod +x "$work/bin/claude"
export PATH="$work/bin:$PATH" FAKE_LOG="$work/claude-arguments"
export GIT_AUTHOR_NAME=Test GIT_AUTHOR_EMAIL=test@example.invalid GIT_COMMITTER_NAME=Test GIT_COMMITTER_EMAIL=test@example.invalid

new_checkout() {
    checkout="$work/$1"
    racer="$work/$1-racer"
    git init --quiet --bare --initial-branch=main "$work/$1.git"
    git init --quiet --initial-branch=main "$checkout"
    mkdir -p "$checkout/$(dirname "$test_path")" "$checkout/magical-vibes-review-server" "$checkout/scripts"
    echo 'class FirstCardTest {}' > "$checkout/$test_path"
    echo '**/build' > "$checkout/.gitignore"
    echo production > "$checkout/production.txt"
    printf '# Bugs to fix\n\n---\n\n## 7. Known bug\n\nOld text.\n' > "$checkout/bugs-to-fix.md"
    echo snapshot > "$checkout/magical-vibes-review-server/review-run-1.sqlite"
    cp "$scripts/review-worker.sh" "$scripts/review_worker_json.py" "$checkout/scripts/"
    git -C "$checkout" add --all
    git -C "$checkout" commit --quiet -m Baseline
    git -C "$checkout" remote add origin "$work/$1.git"
    git -C "$checkout" push --quiet -u origin main
    git clone --quiet "$work/$1.git" "$racer"
    baseline="$(git -C "$checkout" rev-parse HEAD)"
}

remote_change() {
    echo '// concurrent' >> "$racer/$1"
    git -C "$racer" add --all
    git -C "$racer" commit --quiet -m Concurrent
    git -C "$racer" push --quiet origin main
}

# Makes the first $1 pushes of the checkout lose a race against another clone.
race_pushes() {
    echo "$1" > "$work/races"
    cat > "$checkout/.git/hooks/pre-push" <<HOOK
#!/usr/bin/env bash
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_PREFIX
left=\$(cat '$work/races')
(( left > 0 )) || exit 0
echo \$((left - 1)) > '$work/races'
cd '$racer' && echo change >> other.txt && git add other.txt && git commit --quiet -m Race && git push --quiet origin main
HOOK
    chmod +x "$checkout/.git/hooks/pre-push"
}

write_task() {
    echo '{"id":1,"runId":2,"attemptToken":"token","model":"claude-opus-5-6","reasoningEffort":"low","setCode":"INR","collectorNumber":"14b","className":"example.FirstCard","sourcePath":"card.java"}' > "$1"
}

review() {
    directory="$checkout/magical-vibes-review-server/build/$1"
    mkdir -p "$directory"
    write_task "$directory/task.json"
    push_retries=0
    check "$1: review_task failed: $failure" review_task "$checkout" "$directory/task.json" "$directory"
}

head_is() { [[ "$(git -C "$checkout" rev-parse HEAD)" == "$1" ]]; }
published() { [[ "$(git -C "$checkout" rev-parse HEAD)" == "$(git -C "$work/$1.git" rev-parse main)" ]] && ! head_is "$baseline"; }
clean() { read_changed_paths "$checkout" && (( ${#changed_paths[@]} == 0 )); }

new_checkout publish
echo local >> "$checkout/magical-vibes-review-server/review-run-1.sqlite"
git -C "$checkout" add magical-vibes-review-server/review-run-1.sqlite
touch "$checkout/magical-vibes-review-server/"{review-run-2.sqlite,review-run-2.sqlite-journal,review-active-run.txt}
FAKE_EDIT="$test_path" review findings
check 'findings outcome' result_is outcome FINDINGS
check 'findings published' result_is publicationStatus PUSHED
check 'Unicode name' result_is cardName 'Æther Adept'
check 'input counts cache reads and writes of all models' result_is inputTokens 1001
check 'cached input' result_is cachedInputTokens 800
check 'output' result_is outputTokens 7
check 'cost reported by the CLI' result_is estimatedCostUsd 0.25
check 'worker continues' test "$stop_worker" = false
check 'commit reached the remote' published publish
check 'only the card test was committed' test "$(git -C "$checkout" diff-tree --no-commit-id --name-only -r HEAD)" = "$test_path"
check 'staged database preserved' test "$(git -C "$checkout" diff --cached --name-only)" = magical-vibes-review-server/review-run-1.sqlite
check 'commit attribution' grep -q 'Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>' <<< "$(git -C "$checkout" log -1 --format=%B)"
check 'model and effort passed' grep -Pzq -- '--model\nclaude-opus-5-6\n--effort\nlow\n' "$FAKE_LOG"
echo 'PASS findings and tests are published; the staged database is left alone'

before="$(git -C "$checkout" rev-parse HEAD)"
FAKE_OUTCOME=PASS review pass
check 'pass outcome' result_is outcome PASS
check 'nothing to publish' result_is publicationStatus NOT_REQUIRED
check 'no commit on a clean pass' head_is "$before"
FAKE_OUTCOME=PASS FAKE_HANG=1 review hang
check 'a hanging CLI keeps its result' result_is outcome PASS
echo 'PASS a clean review creates no commit, and a hanging CLI is stopped'

for outcome in CONTRADICTION ERROR LIMIT CRASH; do
    FAKE_OUTCOME=$outcome review "failed-$outcome"
    check "$outcome is an execution failure" result_is outcome ERROR
    check "$outcome leaves the worker running" test "$stop_worker" = false
done
FAKE_OUTCOME=ERROR review reason
check 'reported reason' result_is executionError 'Oracle lookup was unavailable'
check 'cost of a failed review' result_is estimatedCostUsd 0.25
echo 'PASS unusable reviews become execution failures'

FAKE_COMMIT=1 review history
check 'changed history is an error' result_is outcome ERROR
check 'changed history stops the worker' test "$stop_worker" = true
new_checkout production
FAKE_EDIT=production.txt review production
check 'production edit is an error' result_is outcome ERROR
check 'production edit stops the worker' test "$stop_worker" = true
check 'nothing committed' head_is "$baseline"
check 'edit preserved' grep -q regression "$checkout/production.txt"
echo 'PASS production edits and changed history stop the worker'

export FAKE_EDIT="$test_path"
new_checkout ahead
remote_change production.txt
review ahead
check 'published after a rebase' published ahead
check 'no retry needed' test "$push_retries" = 0
new_checkout race
race_pushes 3
review race
check 'published after races' published race
check 'all races ran' test "$(cat "$work/races")" = 0
check 'one retry for each race' test "$push_retries" = 3
new_checkout exhausted
race_pushes 99
maximum_push_attempts=2 review exhausted
check 'exhausted status' result_is publicationStatus FAILED
check 'exhausted reason' grep -q 'after 2 attempts' "$directory/result.json"
new_checkout conflict
remote_change "$test_path"
review conflict
check 'conflict keeps the verdict' result_is outcome FINDINGS
check 'conflict status' result_is publicationStatus FAILED
check 'conflict stops the worker' test "$stop_worker" = true
check 'rebase aborted' test "$(git -C "$checkout" branch --show-current)" = main
check 'commit preserved' clean
new_checkout refused
printf '#!/bin/sh\nexit 1\n' > "$checkout/.git/hooks/pre-push"
chmod +x "$checkout/.git/hooks/pre-push"
review refused
check 'a refused push is not retried' grep -q 'without a main race' "$directory/result.json"
unset FAKE_EDIT
echo 'PASS races are retried; conflicts and refused pushes preserve the commit'

entries() { grep '^## ' "$checkout/bugs-to-fix.md" | paste -sd'|'; }
export FAKE_BUGS='[{"title":"known  bug","description":"Again."},{"title":"New bug — one","description":"First paragraph.\n\nSecond paragraph."}]'
new_checkout bugs
FAKE_EDIT="$test_path" review bugs
check 'bugs published' published bugs
check 'known title skipped and new bug numbered' test "$(entries)" = '## 7. Known bug|## 8. New bug — one'
check 'where the bug was found' grep -q "^\*\*Found:\*\* $(date +%F), card review of INR 14b (Æther Adept)\.$" "$checkout/bugs-to-fix.md"
check 'tests and bugs committed' test "$(git -C "$checkout" rev-list --count "$baseline"..HEAD)" = 2
check 'published commit' result_is publishedCommit "$(git -C "$checkout" rev-parse HEAD)"
check 'the server gets no unknown field' bash -c '! grep -q newBugs "$1"' _ "$directory/result.json"
before="$(git -C "$checkout" rev-parse HEAD)"
review repeated
check 'nothing new to document' head_is "$before"
check 'nothing published' result_is publicationStatus NOT_REQUIRED

new_checkout bug-race
race_pushes 2
sed -i 's/echo change >> other.txt/echo change >> other.txt; n=$(grep -c "^## " bugs-to-fix.md); printf "\\n---\\n\\n## $((n + 7)). Theirs $n\\n" >> bugs-to-fix.md; git add bugs-to-fix.md/' "$checkout/.git/hooks/pre-push"
review bug-race-only
check 'bugs without tests survive races' published bug-race
check 'numbers follow the other entries' test "$(entries)" = '## 7. Known bug|## 8. Theirs 1|## 9. Theirs 2|## 10. New bug — one'
check 'one commit of its own' test "$(git -C "$checkout" rev-list --count --author=Test --grep='Document bugs' "$baseline"..HEAD)" = 1

new_checkout bug-undo
echo local >> "$checkout/magical-vibes-review-server/review-run-1.sqlite"
review bug-undo
check 'bugs committed beside a changed database' published bug-undo
bugs_committed=true
check 'undo' undo_bug_commit "$checkout"
check 'the bug commit is gone' head_is "$baseline"
check 'no leftover changes' clean
check 'local database change kept' grep -q local "$checkout/magical-vibes-review-server/review-run-1.sqlite"
unset FAKE_BUGS
echo 'PASS new bugs are numbered after a rebase, and documented ones are skipped'

cat > "$work/server.py" <<'STUB'
import http.server, json, os, sys
state = sys.argv[1]
def read(name, default):
    path = os.path.join(state, name)
    return open(path).read().strip() if os.path.exists(path) else default
class Handler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args): pass
    def reply(self, status, body=None):
        data = b"" if body is None else json.dumps(body).encode()
        self.send_response(status); self.send_header("Content-Length", str(len(data))); self.end_headers(); self.wfile.write(data)
    def do_GET(self):
        self.reply(200, {"runs": [{"active": True, "created": 1, "model": read("model", "claude-opus-5-6")}]})
    def do_POST(self):
        body = self.rfile.read(int(self.headers["Content-Length"])).decode()
        name = "claims" if self.path.endswith("claim") else "results"
        with open(os.path.join(state, name), "a") as log: log.write(body.strip() + "\n")
        if name == "claims":
            count = read("claims", "").count("\n") + 1
            self.reply(200, {**json.load(open(os.path.join(state, "task.json"))), "attemptToken": f"token-{count}"})
        else:
            codes = read("codes", "").split()
            open(os.path.join(state, "codes"), "w").write(" ".join(codes[1:]))
            self.reply(int(codes[0]) if codes else 204)
server = http.server.HTTPServer(("127.0.0.1", 0), Handler)
open(os.path.join(state, "port"), "w").write(str(server.server_port))
server.serve_forever()
STUB

start_server() {
    [[ -z "$server_pid" ]] || { kill "$server_pid"; wait "$server_pid" 2> /dev/null; }
    state="$work/state-$1"
    mkdir "$state"
    write_task "$state/task.json"
    python3 "$work/server.py" "$state" &
    server_pid=$!
    until [[ -s "$state/port" ]]; do command sleep 0.05; done
    url="http://127.0.0.1:$(cat "$state/port")"
}

count_lines() { if [[ -f "$1" ]]; then wc -l < "$1"; else echo 0; fi; }

new_checkout loop
start_server failures
FAKE_OUTCOME=LIMIT timeout 60 bash "$checkout/scripts/review-worker.sh" --server-url "$url" --poll-seconds 1 --max-failures 2 > "$work/output" 2>&1
check 'the worker stops with an error' test $? = 1
check 'the failure limit is reported' grep -q 'Stopped after 2 failed reviews in a row' "$work/output"
check 'only two tasks were claimed' test "$(count_lines "$state/claims")" = 2
check 'both failures were uploaded' test "$(count_lines "$state/results")" = 2

start_server retry
echo '500 204' > "$state/codes"
FAKE_EDIT=production.txt timeout 60 bash "$checkout/scripts/review-worker.sh" --server-url "$url/" --poll-seconds 1 > "$work/output" 2>&1
check 'the worker stops after a production edit' grep -q 'Worker stopped with changes preserved: Claude changed disallowed files' "$work/output"
check 'one review' test "$(count_lines "$state/claims")" = 1
check 'the upload was retried' test "$(count_lines "$state/results")" = 2
timeout 60 bash "$checkout/scripts/review-worker.sh" --server-url "$url" > "$work/output" 2>&1
check 'a dirty checkout is refused' grep -q 'unfinished changes: production.txt' "$work/output"
git -C "$checkout" checkout --quiet -- production.txt

start_server rejected
echo 409 > "$state/codes"
FAKE_OUTCOME=PASS timeout 60 bash "$checkout/scripts/review-worker.sh" --server-url "$url" > "$work/output" 2>&1
check 'a rejected result stops the worker' grep -q 'rejected this result (HTTP 409)' "$work/output"
check 'a rejected result is preserved' compgen -G "$checkout/magical-vibes-review-server/build/worker/rejected-result-*.json" > /dev/null

start_server codex
echo gpt-5.6-luna > "$state/model"
timeout 3 bash "$checkout/scripts/review-worker.sh" --server-url "$url" --poll-seconds 1 > "$work/output" 2>&1 &
first=$!
command sleep 1
timeout 10 bash "$checkout/scripts/review-worker.sh" --server-url "$url" > "$work/second" 2>&1
check 'a second worker is refused' grep -q 'already using this checkout' "$work/second"
wait "$first"
check 'other models are left alone' test "$(count_lines "$state/claims")" = 0
check 'the skipped model is explained' grep -q 'active run uses gpt-5.6-luna' "$work/output"
echo 'PASS the worker loop uploads, retries, stops and leaves Codex runs unclaimed'
