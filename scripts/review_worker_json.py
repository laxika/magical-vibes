"""JSON helpers for review-worker.sh. Every command reads and writes UTF-8 files or standard streams."""
import datetime
import json
import os
import re
import sys
import textwrap

ERROR_LIMIT = 20000


def load(path):
    with open(path, encoding="utf-8") as source:
        return json.load(source)


def save(path, value):
    with open(path, "w", encoding="utf-8") as target:
        json.dump(value, target, ensure_ascii=False, indent=2)


def final_event(log_path):
    """Returns the last result event of a stream-json log, or None when Claude never finished."""
    found = None
    with open(log_path, encoding="utf-8", errors="replace") as log:
        for line in log:
            try:
                event = json.loads(line)
            except ValueError:
                continue
            if isinstance(event, dict) and event.get("type") == "result":
                found = event
    return found


def usage(event):
    """Totals tokens over all models. The server counts cache reads as part of the input."""
    unknown = {"inputTokens": None, "cachedInputTokens": None, "outputTokens": None, "estimatedCostUsd": None}
    if not event:
        return unknown
    models = list((event.get("modelUsage") or {}).values())
    if not models:
        total = event.get("usage") or {}
        if not total:
            return unknown
        models = [{"inputTokens": total.get("input_tokens"), "outputTokens": total.get("output_tokens"),
                   "cacheReadInputTokens": total.get("cache_read_input_tokens", 0),
                   "cacheCreationInputTokens": total.get("cache_creation_input_tokens", 0)}]
    try:
        cached = sum(model["cacheReadInputTokens"] for model in models)
        fresh = sum(model["inputTokens"] + model["cacheCreationInputTokens"] for model in models)
        output = sum(model["outputTokens"] for model in models)
    except (KeyError, TypeError):
        return unknown
    return {"inputTokens": fresh + cached, "cachedInputTokens": cached, "outputTokens": output,
            "estimatedCostUsd": event.get("total_cost_usd")}


def validated_review(event):
    """Returns the structured review, or raises ValueError with the reason it cannot be used."""
    if not event:
        raise ValueError("Claude did not complete the review.")
    if event.get("is_error") or event.get("subtype") != "success":
        details = event.get("result") or "; ".join(map(str, event.get("errors") or [])) or event.get("subtype")
        raise ValueError(f"Claude did not complete the review: {details}")
    review = event.get("structured_output")
    if not isinstance(review, dict):
        raise ValueError("Claude did not produce a structured review result.")
    outcome, name, findings = review.get("outcome"), review.get("cardName"), review.get("findings")
    if outcome not in ("PASS", "FINDINGS", "ERROR") or not isinstance(name, str) or not name.strip():
        raise ValueError("Invalid review outcome or card name.")
    if not isinstance(findings, list) or not all(isinstance(item, str) and item.strip() for item in findings):
        raise ValueError("The review findings must be an array of non-empty bug descriptions.")
    bugs = review.get("newBugs")
    if not isinstance(bugs, list) or not all(
            isinstance(bug, dict) and all(isinstance(bug.get(key), str) and bug[key].strip() for key in ("title", "description"))
            for bug in bugs):
        raise ValueError("Each new bug needs a title and a description.")
    if (outcome == "FINDINGS") != bool(findings):
        raise ValueError("The review verdict contradicts its findings.")
    if outcome == "ERROR":
        raise ValueError(review.get("executionError") or "Claude reported an unfinished review without a reason.")
    return review


def command_active_model():
    """Prints the model of the active run with waiting tasks, or nothing when there is no work."""
    for run in json.load(sys.stdin).get("runs", []):
        if run.get("active") and run.get("created", 0) > 0:
            print(run["model"])
            return


def command_field(path, *keys):
    value = load(path)
    for key in keys:
        value = value.get(key) if isinstance(value, dict) else None
    if value is not None:
        print(str(value).lower() if isinstance(value, bool) else value)


def command_claim(worker_id):
    print(json.dumps({"workerId": worker_id}))


def command_parse(log_path, task_path, commit, result_path, bugs_path):
    """Writes the server result of a finished Claude process and, separately, the bugs to document.

    The outcome is ERROR when the review is unusable.
    """
    bugs = []
    event = final_event(log_path)
    result = {"attemptToken": load(task_path)["attemptToken"], "outcome": "ERROR", "cardName": None, "findings": [],
              "reviewedCommit": commit, "publicationStatus": "NOT_REQUIRED", "publishedCommit": None,
              "executionError": None, "publicationError": None, **usage(event)}
    try:
        review = validated_review(event)
        result.update(outcome=review["outcome"], cardName=review["cardName"], findings=review["findings"])
        bugs = review["newBugs"]
    except ValueError as error:
        result["executionError"] = str(error)[:ERROR_LIMIT]
    save(result_path, result)
    save(bugs_path, bugs)


def command_bug_count(bugs_path):
    print(len(load(bugs_path)))


def command_file_bugs(bugs_path, task_path, result_path, document_path):
    """Appends the bugs as numbered entries, skipping titles the document already has. Prints how many it added."""
    document = "# Bugs to fix\n"
    if os.path.exists(document_path):
        with open(document_path, encoding="utf-8") as source:
            document = source.read()
    entries = re.findall(r"^## (\d+)\. (.+)$", document, re.MULTILINE)
    number = max((int(entry[0]) for entry in entries), default=0)
    titles = {entry[1].strip().casefold() for entry in entries}
    task = load(task_path)
    found = (f"**Found:** {datetime.date.today()}, card review of {task['setCode']} {task['collectorNumber']} "
             f"({load(result_path)['cardName']}).")
    added = 0
    for bug in load(bugs_path):
        title = " ".join(bug["title"].split())
        if title.casefold() in titles:
            continue
        titles.add(title.casefold())
        added += 1
        paragraphs = [found, *re.split(r"\n\s*\n", bug["description"].strip())]
        body = "\n\n".join(textwrap.fill(" ".join(paragraph.split()), 120, break_long_words=False, break_on_hyphens=False)
                           for paragraph in paragraphs)
        document = f"{document.rstrip()}\n\n---\n\n## {number + added}. {title}\n\n{body}\n"
    if added:
        with open(document_path, "w", encoding="utf-8") as target:
            target.write(document)
    print(added)


def command_execution_error(result_path, message):
    result = load(result_path)
    result.update(outcome="ERROR", cardName=None, findings=[], executionError=message[:ERROR_LIMIT])
    save(result_path, result)


def command_published(result_path, commit):
    result = load(result_path)
    result.update(publicationStatus="PUSHED", publishedCommit=commit)
    save(result_path, result)


def command_publication_error(result_path, message):
    result = load(result_path)
    result.update(publicationStatus="FAILED", publicationError=message[:ERROR_LIMIT])
    save(result_path, result)


def command_pending(server_url, task_path, result_path, stop, pending_path):
    save(pending_path, {"serverUrl": server_url, "taskId": load(task_path)["id"], "result": load(result_path),
                        "stop": stop == "true"})


def command_body(pending_path):
    print(json.dumps(load(pending_path)["result"]))


def command_summary(result_path):
    result = load(result_path)
    cost = result["estimatedCostUsd"]
    text = "unavailable" if cost is None else f"${cost:.6f} USD"
    print(f"{result['outcome']}: {len(result['findings'])} findings. Estimated token cost: {text}. Result saved for upload.")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    globals()["command_" + sys.argv[1].replace("-", "_")](*sys.argv[2:])
