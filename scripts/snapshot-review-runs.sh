#!/usr/bin/env bash
# Saves consistent copies of the review databases while the review server keeps running.
#
# Examples:
#   ./scripts/snapshot-review-runs.sh
#   ./scripts/snapshot-review-runs.sh --minutes 30 --keep 4
#   ./scripts/snapshot-review-runs.sh --once
#
# Options:
#   --minutes N       Time between snapshots (1-1440, default 15).
#   --keep N          Snapshots to keep per run; older ones are deleted (default 8).
#   --source DIR      Folder with the review-run-<id>.sqlite files (default: this checkout's review server).
#   --target DIR      Folder for the snapshots (default: review-snapshots in your downloads folder).
#   --once            Save one snapshot and exit.
#
# Runs without changes since their last snapshot are skipped. Requires bash and python3.

set -uo pipefail

die() {
    echo "ERROR: $*" >&2
    exit 1
}

minutes=15
keep=8
source_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")/../magical-vibes-review-server" && pwd)"
target_directory=""
once=false
while (( $# > 0 )); do
    case "$1" in
        --once) once=true; shift; continue ;;
        -h | --help) sed -n '2,16p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 0 ;;
        --minutes | --keep | --source | --target) (( $# > 1 )) || die "$1 needs a value." ;;
        *) die "Unknown argument: $1" ;;
    esac
    case "$1" in
        --minutes) minutes="$2" ;;
        --keep) keep="$2" ;;
        --source) source_directory="$2" ;;
        --target) target_directory="$2" ;;
    esac
    shift 2
done
[[ "$minutes" =~ ^[1-9][0-9]{0,3}$ ]] && (( minutes <= 1440 )) || die "--minutes must be between 1 and 1440."
[[ "$keep" =~ ^[1-9][0-9]{0,3}$ ]] || die "--keep must be a positive integer."
[[ -d "$source_directory" ]] || die "$source_directory is not a folder."
command -v python3 > /dev/null 2>&1 || die "The 'python3' command was not found on PATH."
if [[ -z "$target_directory" ]]; then
    downloads="$(xdg-user-dir DOWNLOAD 2> /dev/null)"
    [[ -n "$downloads" && "$downloads" != "$HOME" && "$downloads" != "$HOME/" ]] || downloads="$HOME/Downloads"
    target_directory="$downloads/review-snapshots"
fi
mkdir -p "$target_directory" || die "Could not create $target_directory."

read -r -d '' snapshot_program <<'PYTHON'
import datetime
import os
import pathlib
import re
import sqlite3
import sys
import time

source, target, keep = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), int(sys.argv[3])
now = datetime.datetime.now()
failed = False
for path in sorted(source.glob("review-run-*.sqlite")):
    if not re.fullmatch(r"review-run-\d+", path.stem):
        continue
    pattern = re.compile(re.escape(path.stem) + r"-\d{8}-\d{6}\.sqlite")
    snapshots = sorted(item for item in target.iterdir() if pattern.fullmatch(item.name))
    if snapshots and snapshots[-1].stat().st_mtime > path.stat().st_mtime:
        continue
    copy = target / f"{path.stem}-{now:%Y%m%d-%H%M%S}.sqlite"
    partial = copy.with_suffix(".partial")
    started = time.time()
    try:
        partial.unlink(missing_ok=True)
        live = sqlite3.connect(f"{path.resolve().as_uri()}?mode=ro", uri=True, timeout=60)
        saved = sqlite3.connect(partial)
        try:
            # One step copies the whole file under a single read lock, so later writes can't mix in.
            live.backup(saved)
            check = saved.execute("PRAGMA quick_check").fetchone()[0]
            if check != "ok":
                raise sqlite3.DatabaseError(check)
            counts = dict(saved.execute("SELECT status,COUNT(*) FROM review_task GROUP BY status"))
        finally:
            saved.close()
            live.close()
        # Dated from the start of the copy, so that a write during it triggers the next snapshot.
        os.utime(partial, (started, started))
        partial.replace(copy)
        for old in [*snapshots, copy][:-keep]:
            old.unlink()
    except (sqlite3.Error, OSError) as error:
        partial.unlink(missing_ok=True)
        print(f"WARNING: could not save {path.name}: {error}", file=sys.stderr)
        failed = True
        continue
    print(f"{now:%H:%M} saved {copy.name} ({copy.stat().st_size / 1e6:.0f} MB): "
          f"{counts.get('COMPLETED', 0)} completed, {counts.get('FAILED', 0)} failed, {counts.get('CREATED', 0)} waiting.", flush=True)
sys.exit(failed)
PYTHON

if [[ "$once" == true ]]; then
    exec python3 -c "$snapshot_program" "$source_directory" "$target_directory" "$keep"
fi
echo "Saving snapshots every $minutes minutes to $target_directory. Stop with Ctrl+C."
while true; do
    python3 -c "$snapshot_program" "$source_directory" "$target_directory" "$keep"
    sleep $((minutes * 60))
done
