#!/usr/bin/env bash
# Prints what implementing or reviewing a card starts from: its Oracle data and official rulings from the shared Card
# Info cache, and whether its class already exists. The Linux counterpart of implement-card-context.ps1.
#
# Examples:
#   ./scripts/implement-card-context.sh SOS 120
#   ./scripts/implement-card-context.sh SOS 1 2 3 4
#   ./scripts/implement-card-context.sh ISD 51 --class-name DelverOfSecrets
#
# Usage: implement-card-context.sh <SET> <COLLECTOR_NUMBER>... [--class-name NAME] [--skip-scryfall]
#   --class-name NAME    Class to look for instead of the one the card's name gives (single card only).
#   --skip-scryfall      Only check for the class; needs --class-name.
#
# Exits with 1 when a card or its rulings can't be looked up and 2 on bad arguments. Requires bash, node 20+ and python3.

set -uo pipefail

repository_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)" || exit 1
cd "$repository_root" || exit 1

exec python3 - "$@" <<'PYTHON'
import argparse
import json
import re
import subprocess
import sys
import unicodedata

LETTERS = str.maketrans({"Æ": "Ae", "æ": "ae", "Œ": "Oe", "œ": "oe", "Ø": "O", "ø": "o", "ß": "ss", "ı": "i"})


def class_names(card_name):
    """The class names a card may have: accented letters are dropped in most and spelled without the accent in some."""
    name = re.sub("['’]", "", card_name)
    unaccented = "".join(letter for letter in unicodedata.normalize("NFKD", name.translate(LETTERS))
                         if not unicodedata.combining(letter))
    return list(dict.fromkeys("".join(word[0].upper() + word[1:] for word in re.findall("[A-Za-z0-9]+", spelling))
                              for spelling in (name, unaccented)))


def look_up(command, set_code, number):
    try:
        result = subprocess.run(["node", "mcp/card-info/server.mjs", command, set_code, number],
                                capture_output=True, encoding="utf-8")
    except FileNotFoundError:
        raise LookupError("Node.js 20+ was not found on PATH.") from None
    if result.returncode != 0:
        raise LookupError(result.stderr.strip() or f"Card Info exited with code {result.returncode}")
    return json.loads(result.stdout)


def print_section(name):
    print(f"\n== {name} ==")


def print_body(face):
    print(f"Mana: {face.get('mana_cost', '')}")
    print(f"Type: {face.get('type_line', '')}")
    if face.get("power") or face.get("toughness"):
        print(f"P/T: {face.get('power', '')}/{face.get('toughness', '')}")
    if face.get("loyalty"):
        print(f"Loyalty: {face['loyalty']}")
    if face.get("defense"):
        print(f"Defense: {face['defense']}")
    print("Oracle:")
    print(face.get("oracle_text", ""))


def print_card(card):
    print(f"Source: {card.get('source', '')} {card.get('source_date', '')}".rstrip())
    print(f"Name: {card['name']}")
    if card.get("keywords"):
        print(f"Keywords: {', '.join(card['keywords'])}")
    for face in card.get("card_faces") or []:
        print(f"\nFace: {face['name']}")
        print_body(face)
    if not card.get("card_faces"):
        print_body(card)


def print_rulings(set_code, number):
    """Prints a card's rulings; False when they couldn't be looked up, which is not the same as having none."""
    print_section("Rulings")
    try:
        rulings = look_up("get-rulings", set_code, number)["rulings"]
    except LookupError as error:
        print(f"Lookup failed: {error}")
        return False
    for ruling in rulings:
        note = "" if ruling["source"] == "wotc" else f", {ruling['source']} note"
        print(f"- ({ruling['date']}{note}) {ruling['text']}")
    if not rulings:
        print("None.")
    return True


def print_reprint_check(names, card):
    print_section("Reprint Check")
    search = subprocess.run(
        ["grep", "-rniE", "--include=*.java", "--exclude-dir=build", rf"\bclass\s+({'|'.join(names)})\s",
         "magical-vibes-card"], capture_output=True, encoding="utf-8")
    if search.returncode > 1:
        sys.exit(f"ERROR: the class search failed: {search.stderr.strip()}")
    if search.stdout:
        print("EXISTING CLASS FOUND - reprint: add @CardRegistration only, no logic, no tests.")
        print("\n".join(search.stdout.splitlines()[:20]))
        return
    print(f"New card: {names[0]}")
    if card is None or card.get("card_faces"):
        return
    type_line = card.get("type_line", "")
    if re.search(r"\bBasic\b", type_line) and re.search(r"\bLand\b", type_line):
        print("Skip tests (basic land).")
    elif not card.get("oracle_text", "").strip() and not card.get("keywords"):
        print("Skip tests (vanilla card, no engine behavior).")


def print_context(set_code, number, class_name, skip_scryfall):
    """Prints one card's context; False when the card or its rulings couldn't be looked up."""
    card = None
    found = True
    print_section("Card Info")
    if skip_scryfall:
        print("Skipped by --skip-scryfall.")
    else:
        try:
            card = look_up("get-card", set_code, number)
            print_card(card)
        except LookupError as error:
            print(f"Lookup failed: {error}")
            found = False
        if card:
            found = print_rulings(set_code, number)
    if class_name:
        print_reprint_check([class_name], card)
    elif card is None:
        print(f"No class name for {set_code} {number}. Re-run with --class-name <Name> for the reprint check.")
    elif card.get("card_faces"):
        print_section("Multi-face Card")
        print(f"MULTI-FACE CARD (layout: {card.get('layout', '')}) - stopping here.")
        print("No class name can be derived from a two-faced card name, so the reprint check would look for a class "
              "that cannot exist. Both faces are printed above.")
        print("Decide how - or whether - the engine represents this card, then re-run with --class-name <Name> for "
              "the reprint check.")
    else:
        print_reprint_check(class_names(card["name"]), card)
    return found


parser = argparse.ArgumentParser(prog="implement-card-context.sh", allow_abbrev=False)
parser.add_argument("set_code", metavar="SET")
parser.add_argument("numbers", metavar="COLLECTOR_NUMBER", nargs="+")
parser.add_argument("--class-name", metavar="NAME")
parser.add_argument("--skip-scryfall", action="store_true")
arguments = parser.parse_args()
if arguments.class_name is not None:
    if len(arguments.numbers) > 1:
        parser.error("--class-name takes a single collector number")
    if not re.fullmatch("[A-Za-z_][A-Za-z0-9_]*", arguments.class_name):
        parser.error(f"not a class name: {arguments.class_name}")
elif arguments.skip_scryfall:
    parser.error("--skip-scryfall needs --class-name")

all_found = True
for collector_number in arguments.numbers:
    if len(arguments.numbers) > 1:
        print(f"\n{'#' * 60}\n# CARD: {arguments.set_code} {collector_number}\n{'#' * 60}")
    all_found &= print_context(arguments.set_code, collector_number, arguments.class_name, arguments.skip_scryfall)
sys.exit(0 if all_found else 1)
PYTHON
