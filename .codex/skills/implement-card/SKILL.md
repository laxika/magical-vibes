---
name: implement-card
description: Implement one or more Magic cards in the magical-vibes engine from a set code and collector number(s) (e.g. "implement DKA 76", "implement SOS 1 2 3 4", "add Tragic Slip"). Handles reprint detection, Scryfall lookup, choosing/reusing effects from agent-docs, writing the card class, and writing focused card tests.
---

# Implement a card

Input is a **set code + one or more collector numbers** from that set (e.g. `DKA 76`, or `SOS 1 2 3 4`). If the user gives a card name instead, ask for, or look up, the set/collector number first.

**Multiple collector numbers:** implement each card independently, one at a time — run Steps 2–7 fully for one collector number before moving to the next. This keeps each card's context small and lets a failing card not block the others. Report a short per-card summary (implemented / reprint / tests pass-fail) at the end.

The hard rules in `AGENTS.md` (main branch, no commits, rules accuracy, reuse over creation) apply throughout.

## Step 1 — Gather context

Run the helper once. It loads compact Scryfall data (name, mana, type, oracle, P/T, keywords) through the shared Card Info whole-set cache, along with the card's official rulings (the Windows script leaves the rulings out: use `get_rulings`), and runs the reprint check. It stays silent about anything you can derive yourself — file paths and the test command are spelled out in Steps 4/6/7 below, and it flags the tests decision only when tests should be **skipped**. Pass every collector number in one call — the script emits a separate, clearly delimited context block per card:

```
scripts/implement-card-context.sh <SET> <COLLECTOR_NUMBER> [<COLLECTOR_NUMBER> ...]
# on Windows: bash -c 'powershell.exe -NoProfile -File scripts/implement-card-context.ps1 <SET> <COLLECTOR_NUMBER> [<COLLECTOR_NUMBER> ...]'
```

`--class-name` (`-ClassName` on Windows) is only valid with a single collector number; with several cards each name is derived from Scryfall. The script is a deterministic lookup only — it does **not** decide the implementation. You do that from the docs in Step 3.

For a **multi-face card** (transform, MDFC, split) the script prints every face's oracle text and then stops, because no class name can be derived from a two-faced name. Decide how — or whether — the engine represents that card before going further; re-run with `--class-name <Name>` to get the reprint check once you have.

For any additional card lookup, use the configured Scryfall MCP `get_card` tool. Never fetch or place raw Scryfall card JSON in model context; the MCP response intentionally omits images, prices, legalities, purchase links, and other fields irrelevant to implementation.

## Step 2 — Reprint short-circuit

If the script reports **EXISTING CLASS FOUND**, this is a reprint: add a single
`@CardRegistration(set = "SET", collectorNumber = "N")` annotation to the existing class and **stop**. Do not implement logic, do not write or run tests.

## Step 3 — Map oracle text to effects (the important part)

**Pick the verb, then the subject; compose fused text from steps.** Split the Oracle text into instructions. For each, pick the verb's record (the "Verbs and their subjects" table at the top of `agent-docs/EFFECTS_INDEX.md`), then who or what it acts on as a subject from `Subjects` (`agent-docs/SUBJECTS_REFERENCE.md`: `source()`, `target()`, `attached()`, `controllerOf(...)`, `eachOpponent()`, `cardsThisWay(...)`, ...). Never look for, or add, a record that fuses a verb with one subject or two instructions into one: "if you do", "that many", "its controller" and "it" after an earlier step read that step's result ("Composing fused text from steps" in `agent-docs/CARD_IMPLEMENTATION_PLAYBOOK.md`).

Use the docs in this lookup order. **Always `Grep` with keywords from the oracle text — never `Read` these files in full** (they are large):

1. `agent-docs/CARD_PATTERN_INDEX.md` — closest archetype + copy-paste template. Check first.
2. `agent-docs/ORACLE_TEXT_EFFECT_MAP.md` — maps oracle phrases to effect classes and how to register them.
3. `agent-docs/EFFECTS_QUICK_REFERENCE.md` — compact list of all effects.

Detailed references — grep these when the three above aren't enough:
- `agent-docs/TRIGGERS_REFERENCE.md` — the `Triggers` factory for each trigger wording, conditions, limits, delayed abilities. Check before writing any triggered ability.
- `agent-docs/TRIGGERED_ABILITY_TARGETS.md` — check before implementing a targeted triggered ability.
- `agent-docs/ACTIVATED_ABILITY_GUIDE.md` — `ActivatedAbility` overloads, the trigger quick reference, cost effects.
- `agent-docs/PREDICATES_REFERENCE.md` — every `TargetFilter` / `PermanentPredicate` / `StackEntryPredicate` / `PlayerPredicate` composition.
- `agent-docs/EFFECTS_INDEX.md` — full per-effect descriptions and usage notes.
- `agent-docs/CARD_IMPLEMENTATION_PLAYBOOK.md` — canonical patterns, targeting checklist, anti-patterns, new-effect/predicate checklists.

Apply the reuse-over-creation rule from `AGENTS.md` when choosing effects.

## Step 4 — Write the card class

Create `magical-vibes-card/{letter}/src/main/java/com/github/laxika/magicalvibes/cards/{letter}/{ClassName}.java` extending `Card`, where `{letter}` is the lowercased first letter of the class name (each letter is its own Gradle module, `:magical-vibes-card:{letter}`).

**Cross-letter references:** letter modules can't depend on each other, so a card that is constructed by a card of a *different* letter (a back face via `setBackFaceCard(new X())`, a meld partner, a conjure target, …) lives in `magical-vibes-card/shared/src/main/java/com/github/laxika/magicalvibes/cards/{its letter}/` instead, keeping its `cards.{letter}` package. If your new card constructs such a card, create it there — or `git mv` an existing one there, together with every card it constructs in turn. Same-letter references need nothing special. A misplaced card fails compilation, so `./gradlew :magical-vibes-card:assemble` tells you.

The constructor contains **only engine logic** — `addSpellEffect()` (an instant's or sorcery's effects),
`addCastingCost()` ("as an additional cost to cast this spell"; "[A] or [B]" is one `AnyOfCost.of(a, b)` of standalone costs), `addTrigger()` (triggered abilities — see below), `addStaticEffect()` (static abilities, including "enters with …", "as this enters, choose …", dredge, mulligan-time and opening-hand actions — never `Triggers.enters(ObjectRelation.THIS)`, which holds only "when this enters" triggers), `addActivatedAbility()`, `target(...)`, etc. All metadata (name, type, mana, color, subtypes, keywords, P/T, card text) is auto-loaded from Scryfall; never set it. Add the `@CardRegistration` annotation(s). Mirror the structure and comment style of a recent card (e.g. `cards/t/TragicSlip.java`, `cards/t/TorchFiend.java`).

**Before writing a triggered ability, grep `agent-docs/TRIGGERS_REFERENCE.md` for its Oracle wording** ("whenever you gain life", "becomes blocked") or its family heading, and read that family's section. It names the `Triggers` factory for each wording. If the wording isn't there, grep the Javadoc of `Triggers.java`, never guess a factory. These rules hold for every trigger; its § "Rules for every trigger" has the details:

- **One Oracle ability is one `addTrigger`** of all its effects, in order: `addTrigger(trigger, a, b)`. Two calls are two objects on the stack (CR 603.3), so write two only where the card prints two abilities. "Whenever you gain or lose life" is one ability: `addTrigger(List.of(t1, t2), effect)`.
- **A restriction on the triggering object is the trigger's filter** ("another Zombie", "a creature spell"), never a wrapper effect.
- **Conditions:** part of the trigger event ("attacks alone", "deals 5 or more damage", "during your turn"), or when the ability exists at all ("Max speed —", a Class level), is `TriggerOptions.DEFAULT.withEventCondition(c)`, checked only as the event occurs (CR 603.2). An "if" right after the trigger condition is `withInterveningIf(c)`, checked again on resolution (CR 603.4), except one about the object that died or left, or about another object that entered ("when this dies, if it's not a token"), which is the trigger's filter. Any other "if" ("If you do", "Then if", "instead") is a `ConditionalEffect` among the effects. Never wrap an ability's effects in a `ConditionalEffect` for the first two.
- **Frequency:** "triggers only once each turn" is `withLimit(TriggerLimit.ONCE_EACH_TURN)`; "do this only once each turn", "for the first time each turn" and "one or more" are each written differently: look them up.
- **A printed "target" is declared** with `target(filter).addTrigger(...)`; "that creature" / "that player" is the event's object and is not. See `agent-docs/TRIGGERED_ABILITY_TARGETS.md` § "Printed "target" or the event's object".
- **A triggered "choose one —"** is `ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(…))`, its mode chosen as the ability is put on the stack (CR 603.3c). A choice made as it resolves ("put a +1/+1 counter on it or create a Servo") is `ChooseOneAtResolutionEffect`.
- **"You may"** is a `MayEffect` among the effects, asked as the ability resolves (CR 603.5).
- **From another zone:** `new TriggerCondition(trigger, AbilityZones.GRAVEYARD)`.
- **Not triggers:** "as this enters", "as this is turned face up", "as this transforms into" and "you may exert this creature as it attacks" are static abilities.
- **Delayed abilities** ("until end of turn, whenever …", "when that creature dies this turn"): read § "Delayed abilities" first. "It" is the event's object, never the source.

## Step 5 — Only if a new effect is genuinely needed

After confirming that no existing effect or combination works, read `agent-docs/ARCHITECTURE.md` (engine invariants), then follow `agent-docs/CARD_IMPLEMENTATION_PLAYBOOK.md` § "When a new effect is actually required" to the end: record, handler, `targetSpec()`, AI capability interface, new subtypes and keywords, view flags, docs, tests. **Never add a new `instanceof <ConcreteEffect>` outside `service/effect/**` / `service/validate/**`: no build check catches it.**

## Step 6 — Write tests (skip per script guidance)

Skip tests only when the script says **basic land** or **vanilla** — it prints nothing here otherwise, which means tests are needed. Add
`magical-vibes-card-test/{letter}/src/test/java/com/github/laxika/magicalvibes/cards/{letter}/{ClassName}Test.java` extending `BaseCardTest`.

- Follow the Testing rules in `AGENTS.md`: behavior through the engine only — never Scryfall-metadata asserts, never white-box wiring tests.
- Annotate the test class with `@CardUsed({...})` and list every concrete card class the tests construct, including support cards such as `GrizzlyBears`. Add a method-level `@CardUsed` only for a card confined to one scenario.
- Use the harness: `setHand`, `addMana`, `addToBattlefield`, `castCreature/castInstant`, `activateAbility`, `passBothPriorities`, `forceStep`, `forceActivePlayer`. See `agent-docs/TEST_RECIPES.md` and `agent-docs/TEST_CREATURES_REFERENCE.md`.
- Typical cases: each resolution branch, "wears off at end of turn" for temporary effects, and an illegal-target rejection.
- Model new tests on a recent sibling test such as `cards/t/TragicSlipTest.java`.

## Step 7 — Run the focused test

Run the quiet wrapper — **never the full suite** (it takes 20+ min) and never the raw `./gradlew` command (its output is noise):

```
scripts/run-card-test.sh {ClassName}Test
# on Windows: bash -c 'powershell.exe -NoProfile -File scripts/run-card-test.ps1 {ClassName}Test'
```

Allow a generous timeout (up to 10 min on a cold build). It prints `PASS …` on success, or each failed test with its assertion message and project stack frames on failure; stale-frontend build failures are retried automatically. Read the full log (`magical-vibes-card-test/{letter}/build/card-test.log`) only if the excerpt isn't enough. Report pass/fail honestly. Do not commit unless the user asks.
