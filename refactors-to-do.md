# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 136. The last two steps of one description for targets in graveyards

**Status:** in progress · **Found:** 2026-12-28, architecture survey

**What there is.** Every effect states the target cards it takes in graveyards (`CardEffect.graveyardTargets()`), one service judges them
(`GraveyardTargetGroups`), and a spell's are chosen in its cast session before its costs. The separate chains for each zone are gone.

**Left.**

1. `GraveyardTargetOperationState` still holds loose fields for the open question, which one use can leave behind for the next. Each use should be
   a context record on `PendingInteraction.MultiGraveyardChoice`. Written, compiled and not tested: ref `refactor/R136-stage5` in the work
   repository `~/.cache/mv-refactor/repo.git`; `progress/R136.md` there says how to go on.
2. Fold the records that hold nothing but "which cards" and "where to" into the verbs over `Subjects.targetGraveyardCards(...)`: put on top of the
   library, shuffle into the library, one of each filter, the chosen creature type, and the plain returns to hand and exiles (plan, stage 6).
   `ReturnTargetCardsFromGraveyardToBattlefieldEffect` stays for entry 137.

**Prompt to start it:**

```
Do the rest of refactors-to-do.md entry 136. Read AGENTS.md, agent-docs/ARCHITECTURE.md, architecture/casting-stack.md and the graveyard target part of
agent-docs/SUBJECTS_REFERENCE.md first. Take the state object first, with a cast cancelled at its graveyard question as a test. Then fold one record per
batch, with the card tests of its cards. Don't commit.
```

---

## 137. `ReturnCardFromGraveyardEffect` has 89 components, and 35 of them serve a single card

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** 1,072 cards build this record. Counting builder calls, 750 set `targetGraveyard`, 245 `returnAll`, 162 `source`, and
then use falls away: 35 components are set by exactly one card (`grantCumulativeUpkeepCost`, `createTokensIfSubtype`,
`enterWithMannequinCounter`, `counterIfExiledCostCardHasSubtype`...) and only 27 by more than five. Ten booleans say where the card
was before, about a dozen say when it is exiled, sacrificed or returned later, and about 20 say how it enters. Handler, support and
riders are `ReturnCardFromGraveyardEffectHandler`, `GraveyardReturnSupport` (3,187 lines) and `GraveyardReturnRiders`. The sibling
`ReturnTargetCardsFromGraveyardToBattlefieldEffect` repeats 23 components, and about 25 more `Return...Graveyard...` records exist.

**Why it matters.** This is the project's own rule (verb, subject, steps) in reverse. The 89 components allow combinations nobody has
defined, and an entry rule fixed in `PutCardsOntoBattlefieldEffect` has to be fixed again here.

**Proposed direction.** Split it by what it says. Which cards: a `CardSubject` (chosen, targeted, all, random, topmost). When they were
put there: a `CardPredicate` over the turn history. Where they go: the existing `PutCardsOntoBattlefieldEffect` (with `EnteringAs`) and
`PutCardsIntoHandEffect`. What happens later: a delayed ability step. What else happens: its own effect after it. Remove the
single-card components first, since each changes one card, and keep static factories for the common forms so most cards don't change.

**Prompt to start it:**

```
Do refactors-to-do.md entry 137: dissolve ReturnCardFromGraveyardEffect into a card subject, a move and following steps. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, architecture/effect-building-blocks.md and architecture/entry.md first. Count again which cards set each
component. Propose the mapping from every component to a subject, predicate, EnteringAs part, delayed ability or step, naming what
doesn't exist yet, and show it to me. Then remove components in batches, the single-card ones first: change the card, delete the
component and its branch in GraveyardReturnSupport, run that card's test. Don't commit.
```

---

## 138. Costs have two type systems: `CastingCost` records and `CostEffect` with its handlers

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** A cost of an ability or an additional cost of a spell is a `CostEffect`, whose `CostHandler` answers `canPay`,
`candidates`, `check` and `pay`. The costs of flashback, escape, alternative costs and graveyard permissions are a second sealed family
in the domain, `CastingCost`, with 18 records and no handler. Most of them repeat a `CostEffect`:

| `CastingCost` | `CostEffect` |
|---|---|
| `SacrificePermanentsCost` (42 cards) | `SacrificePermanentCost` |
| `ExileNCardsFromGraveyardCastingCost` (33) and the X, top and single forms | `ExileCardsFromGraveyardCost` |
| `ExileCardsFromHandCastingCost` (32) | `ExileCardFromHandCost` |
| `ReturnPermanentsCost` (23) | `ReturnPermanentToHandCost` |
| `LifeCastingCost` (19) | `PayLifeCost` |
| `DiscardCardCastingCost` (12), `DiscardXCardsCastingCost` | `DiscardCardTypeCost`, `DiscardXCardsCost` |
| `TapUntappedPermanentsCost` (12) | `TapMultiplePermanentsCost` |
| `ExilePermanentCastingCost` | `ExilePermanentCost` |

`SpellCastingService` therefore checks and pays them by hand (`validateGraveyardCastPermanentSacrificeCosts`,
`validateFlashbackPermanentSacrificeCosts`, `validateFlashbackTapCost`, `payGraveyardCastAdditionalCosts`, `payAlternateCastingCost`...):
its `pay...`, `check...` and `validate...` methods come to about 5,500 lines, not all of them about these costs. Some code converts
between the families, such as `findGrantedDiscardAlternateCast`. Handlers exist, yet `ActivationCosts`,
`ResolutionCostPaymentService`, `SpellCastingService`, `AdditionalSpellCostService`, `CastCostQuestions` and `CastCosts` still name
cost types between 58 and 136 times each.

**Why it matters.** Whether a permanent can be sacrificed for a cost, or whether life can be paid, is one rule and is written once per
family and once per zone. Errors differ by route, and a new cost needs up to six places.

**Proposed direction.** One family. A casting option holds `CostEffect`s, `CastingCost` is deleted, and every caller loops over the
costs and asks the `CostHandler`. What a caller asks by type today (how to phrase the prompt, which key it is paid under, whether it
is paid with permanents) becomes a method of the handler, so that adding a cost means adding a record and a handler. Mana stays
apart: `ManaCastingCost` (286 cards) is the mana part of the option, not a handled cost.

**Prompt to start it:**

```
Do refactors-to-do.md entry 138: merge the CastingCost family into CostEffect and its CostHandlers. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and architecture/casting-stack.md (costs) first. Map all 18 CastingCost records to a CostEffect, and list each
difference in how the two are checked, offered and paid (CR 118.9, 601.2b, 601.2h); settle those with the rules. Show me the plan. Then
move one record at a time: the cards, the handler, and the deletion of its validate and pay methods in SpellCastingService. When the
family is gone, list the remaining switches over cost types outside the handlers and propose which handler method replaces each.
Don't commit.
```

---

## 139. `SpellCastingService` is 15,468 lines, with a cast path for each zone

**Status:** open, easiest after entries 136 and 138 · **Found:** 2026-12-28, architecture survey

**Problem.** The class has about 520 methods and 35 injected fields. The steps of a cast are partly shared (`chooseModesAndAdditionalCosts`,
`checkTargetLegality`, `checkTotalCost`, `payTotalCost`) and partly written per zone: `playCardInternalImpl` for the hand,
`castFromGraveyard`, `checkExileCast`, `checkLibraryTopCast`, `checkOutsideGameCast`, `checkBattlefieldCast`, `castFromSource`, each with
its own permission and cost checks. It also plays lands, plots and turns permanents face up. It makes 42 of the 108
`new StackEntry(...)` calls in main code, mostly through a 12-argument constructor with `null`, `Map.of()` and `List.of()` in between.

**Why it matters.** It is the file most casting work has to read, and the place where "works from hand, not from exile" bugs come from.

**Proposed direction.** A cast's source is a value (zone, card, owner, permission, extra costs), and everything after it is one
pipeline. Then split by step of CR 601.2, not by zone: announcement, targets, total cost, payment, putting it on the stack. Land plays,
plotting and turning face up leave for their own services. `StackEntry` gets a builder in place of its 13 constructors.

**Prompt to start it:**

```
Do refactors-to-do.md entry 139: turn SpellCastingService into one cast pipeline over a cast source. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and architecture/casting-stack.md first. Check that entries 136 and 138 have landed; if not, say what of
them this needs. Tabulate, for each zone, what its path does at each step of CR 601.2, and mark real rules differences against
accidental ones. Show me the table and the target classes. Move out land plays, plotting and turning face up first (no behaviour
change), then merge the zones one at a time. Don't commit.
```

---

## 141. `GameData` holds 414 fields, and many are one value spread over several of them

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `GameData` is 9,781 lines with 414 fields and 678 methods, and 2,045 main classes use it. Several groups of fields are
one thing each:

- the card being cast: `castSourceExiled...`, `castSourceGraveyard...`, `castSourceLibrary...`, `castSourceHand...` (11 fields), with a
  take, a put-back and a forget method for each zone;
- the mana spent on a spell: about 14 maps keyed by card id (`spellCastSnowManaSpent`, `spellCastCaveManaSpent`,
  `spellCastTreasureManaSpent`...), each with its own setter, getter and clear, although `ManaSpentOnCast` on the `StackEntry` already
  holds most of it. Five of the getters have no caller outside `GameData`;
- what is perpetually true of a card: 23 maps and sets keyed by card id;
- Word of Command: 7 `wordOfCommand...` fields for one card;
- coin flip replay, damage in progress and combat damage in progress.

**Why it matters.** A forgotten clear carries a fact over to the next spell, and nothing says which fields belong together or how long
they live. A new kind of tracked mana means another map and four more methods.

**Proposed direction.** One record or small class for each: `CardBeingCast(zone, card, owner, index)`, a single
`Map<UUID, ManaSpentOnCast>` until the spell is on the stack, `PerpetualCardState` per card, `WordOfCommandState`. The methods move
with them, so `GameData` keeps the zones, players, stack and turn. `StateCopier` copies new classes from their fields.

**Prompt to start it:**

```
Do refactors-to-do.md entry 141, one group per session, starting with the mana spent on a spell. Read AGENTS.md, agent-docs/ARCHITECTURE.md
(state copying) and architecture/game-state.md first. For the group, list every field, reader, writer and clear, and when its facts stop
being true. Replace them with one value whose lifetime is explicit, move the methods onto it, and add tests for the lifetime (a
second cast of the same card, a countered spell, a copied game). Don't commit.
```

---

## 142. Questions about static effects walk the battlefield by hand, and the copies disagree

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `GameQueryService` (13,939 lines, 523 public methods, used by 1,165 main classes) has a shared reader of static effects in
force, `activeStaticEffects(gameData, controllerId, type)`, but many methods still loop over the battlefield themselves. The reader
is also only part of the answer: abilities granted by other objects come from a second method, `grantedStaticEffects`, and face-up
planes are looped over by hand in 11 places. The grants of
an alternative way to cast show how these drift apart. All ask "does a permanent I control grant this card X?":

| Method | Skips a source when | Condition checked | Planes |
|---|---|---|---|
| `findGrantedMadnessCost` | `hasLostPrintedAbilities` | no | no |
| `findGrantedProwlAlternateCast`, `...Freerunning...` | `hasLostAllAbilities` | yes | no |
| `findGrantedBlitzAlternateCast` | `hasLostAllAbilities` | yes | yes, its own loop |
| `findGrantedEvokeAlternateCast` | `losesAllAbilitiesByEffect` | yes | no |
| `findGrantedWebSlinging...`, `...Discard...`, `grantedMiracleCosts` | `hasLostPrintedAbilities` (shared reader) | yes | no |

None of them reads an ability the permanent was granted. This is from reading the code; no card that shows it has been tested.

**Why it matters.** Whether an ability is in force is one question, and it has at least three answers here. Unrelated rules also share
one class: damage multipliers (about 1,300 lines), protection (1,050), counter replacement (970), cast grants (690), combat taxes (500).

**Proposed direction.** First give the reader one form that covers printed and granted abilities, planes and emblems. Move every
hand-written loop to it, and let an architecture test ban
`getCard().getStaticEffects()` outside the reader and the layer pass, with a named list of exceptions. Then move each rule area to its
own service (`DamageModifiers`, `ProtectionRules`, `CounterReplacements`, `CastGrants`, `CombatTaxes`), leaving characteristics and
lookups in `GameQueryService`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 142: one reader for static effects in force, then split GameQueryService by rule area. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and LAYER_SYSTEM.md first. Start with the five grant methods in the entry's table: write a failing test for a
granted ability, a lost ability and a plane where the engine is wrong today, then extend activeStaticEffects and move them to it. List every other
direct read of getStaticEffects() in the engine and classify it (should use the reader, is part of the layer pass, reads a card not
in play). Migrate in batches, add the architecture test, and only then move the rule areas out. Check the layerBench numbers before and
after. Don't commit.
```

---

## 143. The static bonus of a permanent is assembled by a 654-line method outside the layer system

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `LayerSystemService` runs the layers and records a `CharacteristicState` for each permanent, but
`GameQueryService.assembleStaticBonusUnguarded` then goes over every static source again for the permanent asked about. It replays effects
the pass already decided, switches their output off (`setLayeredOutputsSuppressed`), guards against its own recursion, and adds what the
pass doesn't cover. Conditions and predicates already read the layered board; this method was left in place. The gates before it,
`StaticEffectSupport.hasAnimateArtifactEffect` and `matchesAnimateLand`, still read the abilities a source prints: an "all lands are
creatures" ability a permanent gained isn't seen there, nor one it lost (found by reading, not tried in a game).

**Why it matters.** Every new static effect has to be right in the pass and in the replay. Each permanent goes over all sources, so the
cost grows with the square of the board, and this is the hot path of the AI search.

**Proposed direction.** The pass produces the finished result for every permanent once, power and toughness and granted effects
included, and `computeStaticBonus` only looks it up. The explanation for the client's modifier tooltip is recorded by the pass as it
applies each effect.

**Prompt to start it:**

```
Do refactors-to-do.md entry 143: let the layer pass produce a permanent's whole static bonus. Read AGENTS.md, agent-docs/ARCHITECTURE.md
and LAYER_SYSTEM.md in full first (CR 613.1). List what assembleStaticBonusUnguarded adds that the pass's CharacteristicState lacks, by
handler. Show me the plan. Move one group of handlers at a time, and while both exist compare their results in tests as
verifyLayerDependencyPruning does. Measure with layerBench and mctsBench before and after. Don't commit.
```

---

## 144. About 340 prompt context records, most of which still name what happens to the answer

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `ChoiceContext` (132 records), `PermanentChoiceContext` (95), `MultiPermanentChoiceContext` (79) and `CardChoiceContext` (33)
tell a prompt what it is for. About 240 of the 339 are created at exactly one place. Many are "choose permanents, then do this"
(`TapSubtypeBoost`, `UntapChosenPermanents`, `ReturnChosenPermanentsToHand`, `ForcedDestroy`, `BounceCreature`...), and 115 continuation
classes (12,000 lines) hold the "then do this", mostly as switches over the contexts. Library searches, looks and hand choices no longer
work this way: they only ask, and a following step acts.

**Why it matters.** The "then" part copies verbs that exist as effects, and copies drift: whether a removal asks its replacements, puts
its triggers together or resumes the resolution is decided again in each.

**Proposed direction.** Do for permanents what was done for cards. `ChoosePermanentsEffect` records the chosen permanents in the
resolution, and the existing verb reads them through a subject. Contexts that ask for a cost, a target or an attack stay. Go verb by
verb: tap and untap, return to hand, sacrifice and destroy, counters.

**Prompt to start it:**

```
Do refactors-to-do.md entry 144: prompts for permanents only ask, and steps act. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
architecture/resolution.md and architecture/effect-building-blocks.md first.
Classify every PermanentChoiceContext and MultiPermanentChoiceContext record as cost, target, combat, as-enters or "choose, then act".
For the last group, map each to ChoosePermanentsEffect plus an existing verb, and show me what is missing. Migrate one verb per batch,
deleting the contexts and continuation branches as they empty. Don't commit.
```

---

## 145. Large effect records are built through ladders of positional constructors

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** The domain's records have about 2,160 extra constructors that only pass defaults on. `CreateTokenCopyOfTargetPermanentEffect`
has 31 components and 24 of them, `CreateTokenEffect` 27 and 23, `PendingMayAbility` 26 and 23, `AwardAnyColorManaEffect` 18 and 22,
`CopyPermanentOnEnterEffect` 27 and 18, `ChooseCardsFromTargetHandEffect` 18 and 17. 57 records have 12 components or more. By a count of
arguments, roughly 120 of the extra constructors have no caller.

**Why it matters.** `new X(a, null, false, false, 0, true)` can't be read, swapping two booleans compiles, and each new component touches
every rung. `DealDamageEffect` (21 components, no extra constructor, factories and `with...` methods) shows the better form.

**Proposed direction.** For records of 8 components or more: one canonical constructor, named factories for the common forms and
`with...` methods or a builder for the rest. Group components that go together into a record of their own (`EnteringAs` for how a token
enters). Delete the constructors without a caller first.

**Prompt to start it:**

```
Do refactors-to-do.md entry 145 for CreateTokenCopyOfTargetPermanentEffect and CreateTokenEffect. Read AGENTS.md and
architecture/effect-building-blocks.md first. List which components each card sets, propose the factories and grouped parts, and show me.
Rewrite the cards with a script, check that it compiles, and run the tests of a sample of changed cards per form. Then report which
record to do next. Don't commit.
```

---

## 146. Printings are 72,696 hand-kept annotations that the card data already knows

**Status:** open, waits for the owner's decision · **Found:** 2026-12-28, architecture survey

**Problem.** Every printing is a `@CardRegistration(set, collectorNumber)` line on its class, and a reprint is a commit that adds one. The
card data has each printing's name, set and collector number, so the list could be derived from the classes' names.

**Why it matters.** The annotations are about 7% of the card modules' lines and an own step of `implement-card`. Each reprint recompiles a
letter module, and a missing one is only noticed when someone looks.

**Proposed direction.** A generated, checked-in index (class, set, collector number), written by a script from MTGJSON by card name, that
`CardScanner` reads in place of the annotations. New sets then need no work for reprints. Open questions: whether every printing should
become available automatically (promos, special treatments, sets not in `CardSet`), and how a class says which name it stands for when
two cards share one, as tokens do. A checked-in index is needed because sets are loaded one at a time.

**Prompt to start it:**

```
Prepare refactors-to-do.md entry 146: derive printings from the card data. Read AGENTS.md and architecture/oracle-data.md first. Don't change
code yet. Write a script that derives the printings of every card class from the stored sets by name and compares them with today's
annotations: report the missing, the extra and the ambiguous ones with examples. Then propose the index's format, how it is
regenerated, and what changes in CardScanner, the harness and the implement-card skill.
```

---

## 147. The effect catalogues in `agent-docs` are 6 MB kept by hand

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `ORACLE_TEXT_EFFECT_MAP.md` (3.2 MB), `EFFECTS_INDEX.md` (1.5 MB) and `EFFECTS_QUICK_REFERENCE.md` (1.2 MB) describe the same
effects three times, beside their Javadoc. By name, 244 effect classes are missing from the index, and a few entries name classes that no
longer exist. Four files hold 545 broken characters (U+FFFD). In December, 859 of 4,045 commits touched `agent-docs`.

**Why it matters.** Every effect change has to update three places, and a merged effect leaves wrong advice behind, which leads to new
duplicate effects. Agents grep these files for each card.

**Proposed direction.** Generate them. A script writes one line per effect record (name, components, first Javadoc sentence, number of
cards, two example cards), and an Oracle phrase index from the cards' own text and the effects their classes use. What only a person can
write moves to the record's Javadoc. A test fails when the generated file is out of date.

**Prompt to start it:**

```
Do refactors-to-do.md entry 147: generate the effect catalogues. Read AGENTS.md and the implement-card skill first. Compare the three files
for 20 effects and say what each holds that Javadoc doesn't. Write the generator for EFFECTS_INDEX and EFFECTS_QUICK_REFERENCE as one
file, and move the hand-written notes worth keeping into Javadoc. Try it on ten cards from different sets: is the right effect
still found? Then propose the same for ORACLE_TEXT_EFFECT_MAP. Don't commit.
```

---

## 148. Card tests carry 28,500 private helpers, many of them the same

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** The 31,615 card test classes have about 28,500 private helper methods (162,000 lines). Some differ by card, but others are the
harness's job: `indexOf` (297 classes, 19 different bodies), `battlefieldIndex` (270, 17), `prepareMainPhase` (200, 11), `setLibrary` (100,
12), `advanceToCombat` (159, 25), `advanceToEndStep` (389, 93), `declareBlock` (90, 30), `addReadyCreature` (144, 68), `resolveCombatAndTrigger`
(91, 20).

**Why it matters.** Ways to reach the same step differ in what they skip, so tests pass or fail for reasons unrelated to the card, and an
engine change to steps or priority breaks them one by one.

**Proposed direction.** Add the missing ones to `BaseCardTest` or `GameTestHarness` under one name each, replace the exact copies by a
script, and describe them in `TEST_RECIPES.md` so new tests use them. Leave helpers that say something about the card.

**Prompt to start it:**

```
Do refactors-to-do.md entry 148: move the repeated card test helpers into the harness. Read AGENTS.md and agent-docs/TEST_RECIPES.md first.
Group the private helpers of magical-vibes-card-test by name and body. For the ten most repeated, propose one harness method each and
say which bodies mean the same. Replace only those with a script, one helper per batch, and run a sample of the changed classes; ask me
to run the full suite at the end. Don't commit.
```

---

## 149. `GameData` pays for concurrent collections although the game's monitor guards it

**Status:** open, measure first · **Found:** 2026-12-28, architecture survey

**Problem.** `GameData` creates concurrent or synchronized collections on 206 lines. By the thread safety rule in `ARCHITECTURE.md`, every
command and query already holds the `GameData` monitor, and an AI simulation works on a copy that only its own thread uses.

**Why it matters.** `StateCopier` builds all of them again for each copied game, and the AI search copies games constantly. Their
unspecified order may also stand in the way of replaying a game from its seed (`GameRandom`, seeded by `magicalvibes.game.seed`).

**Proposed direction.** Measure a copy with plain collections first. If it is clearly faster, use `HashMap` or `LinkedHashMap`. Two
things change with it: plain maps throw when changed while being iterated, where concurrent ones don't, and any reader outside the
monitor turns from harmless into a bug, so both have to be found first.

**Prompt to start it:**

```
Do refactors-to-do.md entry 149: find out whether GameData needs concurrent collections. Read AGENTS.md and agent-docs/ARCHITECTURE.md (thread
safety, state copying) first. Measure StateCopier and mctsBench with today's collections and with plain ones on a throwaway change.
Report the numbers before going on. If it is worth it, list readers outside the monitor and loops that change what they iterate, fix
them, then convert the fields in groups. Don't commit.
```

---

## 151. More end-to-end scenarios, and a test that says which are missing

**Status:** open, steps 1 and 2 done · **Found:** 2026-12-28, during entry 140; the owner asked for it and wants many scenarios

**What there is.** `magical-vibes-e2e` drives the real client in two browsers against the real server: `Scenario` sets up a board, `PlayerPage`
is what a player does and sees, `BrowserSession` holds the browsers and the checks every scenario gets. It has a whole game from registration to
the win, a land from hand, a targeted spell and a combat with a block, and runs in a GitHub job of its own. How to write one is in
`agent-docs/TEST_RECIPES.md`.

**Problem.** Those four take only a few of the paths through the client. Most prompts, zones to cast from and kinds of ability are still
tested on one side at a time, where a disagreement between client and server passes every test.

**Which scenarios.** Choose them by path through the client, not by card: what cards do is tested by the card tests.

| Area | Scenarios still missing |
|---|---|
| Casting | several targets, X, modes, kicker, convoke, alternative cost, cancel, mana taken back, from graveyard, from exile, face down, foretell, plot |
| Abilities | mana ability with a color choice, activated with a target, loyalty, from graveyard, from hand, from exile |
| Combat | attack a planeswalker, several blockers on one attacker |
| Prompts | one for each of the 12 values of `InteractionShape` but `PERMANENT_PICK` |
| Turn | auto stops, answer on the opponent's turn |
| Reveals | hand, top of library, permanent |
| Connection | log in again during a prompt, opponent disconnects, surrender, leave |
| Later | draft, deck builder, planechase, subgame |

For coin flips and dice, let `Scenario` give the game a `ScriptedGameRandom`, which is package-private in the engine's test fixtures today.

When the areas are covered, add a test that fails if a message type the client can send, or an `InteractionShape`, has no scenario. Record what
was sent from the browser's WebSocket frames, and keep the exceptions in a list with a reason each.

**Prompt for each batch:**

```
Do the next area of refactors-to-do.md entry 151. Read AGENTS.md and the end-to-end recipe in agent-docs/TEST_RECIPES.md. List the
scenarios with the cards you would use and the client messages each one covers, then write them. If one finds a bug, show me the bug and don't
change the scenario to pass. Run the new ones 20 times in a row, then remove the area from the entry's table. Don't commit.
```

---

## 152. The last injected services nothing reads
**Found:** 2026-12-28, deleting the methods nothing calls.
About 75 unread service fields, 65 unused loggers and 214 constructors without a caller are gone. Left, because other work was going on in these classes:

- `CastAnnouncer`: `manaSpendRules`, `predicateEvaluationService`, `targetLegalityService`
- `SpellCastingService`: `graveyardService`, `permanentCounterSupport`, `targetTriggers`
- `GraveyardChoiceHandlerService`: `battlefieldEntryBatchSupport`, `destructionSupport`, `drawServiceProvider`, `permanentCounterSupport`,
  `resolutionCostPaymentService`
- `GameSimulator`: `gameRegistry`
- `GraveyardTargetingSupport.Target`: the constructor `(filter, scope, String, int)`

Check each again first, then delete them, also in the tests that build the classes with mocks.

---

## 154. Fifty-one files still stop an effect in the middle and run it again from the start

**Status:** open · **Found:** 2026-12-28, the open step of the finished leave-the-battlefield redesign

**Problem.** An effect that needs an answer can set `GameData.rerunCurrentEffectAfterInteraction`; the handler ends and is run again with the
answer at hand. 51 main files name the flag and 29 lines set it (182 files did when the redesign began). The largest groups: choices made
at resolution (colour, number, card type, subtype, mana value parity), draws and discards, damage (`DamageJournalService`), and casts made
while resolving. Removals already work the other way: the effect ends its step, the answer is stored, and the rest is a step of its own
(`StepDepartureSupport`).

**Why it matters.** A handler that is run again repeats every change it made before the question, so each one has to know what it must not
do first, and a random pick or a coin flip may not come before the question at all.

**Proposed direction.** One family at a time: the question is a step, and what follows is the next step, reading the answer from the
resolution's scratchpad. Start with the choices made at resolution, end with `DamageJournalService`. Then delete the flag.

**Prompt to start it:**

```
Do refactors-to-do.md entry 154: move effects off GameData.rerunCurrentEffectAfterInteraction. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
architecture/resolution.md and architecture/replacement-damage.md first. List the files that set or read the flag by family, and what each
changes before it asks. Show me the families and the step that replaces the rerun. Move one family per session, with the card tests of its
effects, and a test that the question's effect isn't done twice. Don't commit.
```

---

## 155. Leftovers of the target predicate and static filter work

**Status:** open · **Found:** 2026-12-28, closing the plan documents of both

**Problem.**

- `EffectResolution.targetsSpellOnStack` has one special case left: `ChangeColorTextEffect` answers with `canTargetSpell()` because its
  `targetSpec()` declares only a permanent. Declaring spell or permanent makes the case go; `ActivatedAbility.isSpellOnlyTarget` already
  copes with it.
- Spells on the stack are matched by two evaluators: `TargetLegalityService.matchesStackEntryPredicate`, an `instanceof` chain where a new
  predicate is forgotten without a compile error, and the one behind `PredicateEvaluationService.matchesStackEntryPredicate`.
- `isCreatureSubtype` exists in `StaticEffectSupport` and in `GameQueryService`; both only ask `CardSubtype.isCreatureType()`.
- A target's restriction has two homes, the card's `TargetFilter` and the effect's `TargetSpec`, and `ValidTargetService` checks both.
  Merging them is a larger job; say first what it would save.

**Why it matters.** Two answers to one question drift apart, and a spell filter missing from one evaluator offers a target the other refuses.

**Prompt to start it:**

```
Do refactors-to-do.md entry 155, all but its last point. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Compare the two stack entry
evaluators predicate by predicate, settle each difference with the rules, and keep one. Run the tests of the classes you touch and the card
tests of every card that targets a spell with a filter. For the last point, only write down what merging would save. Don't commit.
```

---

## 156. Two predicates for "with mana value X or less"

**Found:** 2026-12-28. `PermanentMaxManaValueXPredicate` and `PermanentManaValueAtMostXPredicate` say the same thing;
readers such as `AiUtils.boundsManaValueByX` have to list both. Keep one.

---

## 157. Conjuring a random creature of each mana value has a card search of its own
**Found:** 2026-12-28, sweeping for tests that replace services of the shared context.
`ConjureRandomCreatureOfEachManaValueToBattlefieldEffectHandler.findRandomCreaturePrinting` constructs every card of every set for each mana value at
each resolution, while `ConjureCardsEffectHandler` keeps the same candidates cached by type and mana value for
`ConjureCardsEffect.atRandomWithManaValue`. `OrnateImitationsTest` therefore puts a mocked `CardCatalog` into the shared handler by reflection, twice.
Likely fix: the handler inserts one `atRandomWithManaValue` conjure per mana value (or takes its picks from the shared cache, as one conjure: CR 603.2c),
and the test pins them with `ConjureCandidates`. Check that the creatures still enter together.

---

## 158. Record components nothing reads
**Found:** 2026-12-28, by a bytecode scan (accessor calls of every record in the domain, engine and AI modules, networking records left out)

111 components of 91 records are passed in and never read, also not through an interface the record implements. Records compared or used as map keys as
a whole are left out. Most are leftovers of choice contexts (the `controllerId`, `sourceCard` and `sourceCardName` of a choice whose answer handler finds them elsewhere);
a few belong to effects (`ExileCardsFromGraveyardEffect.maxTargetsFromMultikicker`, `RedirectAllCreatureDamageToControllerEffect` three of them,
`ExchangeTextBoxesEffect.targetPredicate`). The ones looked at hid no rules bug, but not all were looked at: an unread component of an effect can mean that a
handler ignores part of the card's text.

`CreatureOrWarpedCardChoice` `objectId`; `HardAiDecisionEngine.1BurnCandidate` `card`; `HardAiDecisionEngine.HeldInstantCandidate` `card`; `RaceEvaluator.RaceState` `opponentBoardDamage`; `CardChoiceContext.ExileAsBackFace` `xValue`; `ChoiceContext.AddAnotherCounterTypeChoice` `controllerId`, `sourceCardName`; `ChoiceContext.AdjustChosenCounterActionChoice` `sourceCardName`; `ChoiceContext.CappedCounterAmountChoice` `sourcePermanentId`; `ChoiceContext.CardTypeOnEnterChoice` `controllerId`; `ChoiceContext.ChooseModeChoice` `consumeMode`; `ChoiceContext.CombatDamageAssignmentModeChoice` `controllerId`; `ChoiceContext.MasterOfPredicamentsGuessChoice` `sourceCard`; `ChoiceContext.MoveOneCounterChoice` `controllerId`, `sourceCardName`; `ChoiceContext.RemoveOneCounterChoice` `sourceCardName`; `ChoiceContext.SpellColorChoice` `controllerId`; `ChoiceContext.SpellCreatureTypeChoice` `controllerId`; `ChoiceContext.SpellLandTypeChoice` `controllerId`; `ChoiceContext.SpellManaValueParityChoice` `controllerId`; `ChoiceContext.SpellNonbasicLandTypeChoice` `controllerId`; `ChoiceContext.SpellNumberChoice` `controllerId`; `ChoiceContext.SpellPlaneswalkerTypeChoice` `controllerId`; `ChoiceContext.SubtypeChoice` `landPlay`; `ChoiceContext.UnlockRoomDoorChoice` `sourceCard`; `DeckValidation` `legalityUpdatedAt`; `GameContext` `activeGameId`; `GraveyardTargetOperationState.AsEntersOpponentExileToGraveyardContext` `controllerId`; `MultiPermanentChoiceContext.ActivatedAbilityCostPermanents` `playerId`; `MultiPermanentChoiceContext.DestroyRestChoice` `requiresChoice`; `MultiPermanentChoiceContext.ForcedDestroy` `destroyingPlayerId`; `MultiPermanentChoiceContext.ForcedSacrifice` `sacrificingPlayerId`; `MultiPermanentChoiceContext.InventoryManagementAttachmentSelection` `controllerId`; `MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount` `resolvingEntry`; `MultiPermanentChoiceContext.SacrificePermanentsToEnter` `controllerId`; `MultiPermanentChoiceContext.TargetPlayerSacrificesCreatureAndPlaneswalker` `sourceName`, `targetPlayerId`; `PendingGemstoneCavernsChoice` `sourceCard`; `PendingInteraction.LibraryReorder` `destinationPosition`; `PermanentChoiceContext.ActivatedAbilityCostChoice` `activatingPlayerId`; `PermanentChoiceContext.BalduvianWarlordChoosesAttacker` `sourceCardName`; `PermanentChoiceContext.BounceCreature` `bouncingPlayerId`; `PermanentChoiceContext.ChosenWithTargetsPlayer` `playerIds`; `PermanentChoiceContext.DestroyChosenCreature` `choosingPlayerId`; `PermanentChoiceContext.EsixCreatureChoice` `sourceCard`; `PermanentChoiceContext.KathrilKeywordCounterChoice` `sourceCard`, `sourcePermanentId`; `PermanentChoiceContext.LibraryNinjutsu` `manaCost`; `PermanentChoiceContext.MaySacrificeForCounterOnSource` `sourceCard`; `PermanentChoiceContext.ModeChoosingOpponent` `opponentIds`; `PermanentChoiceContext.PutCounterOnEitherTarget` `sourceCard`, `targetIds`; `PermanentChoiceContext.RecordChosenDamageSource` `effect`; `PermanentChoiceContext.RecordChosenPlayer` `playerIds`; `StepOutcome.Flip` `flipperId`; `SubgameResult` `gameId`; `CantAttackOrBlockUnlessEffect` `requirementDescription`; `CastCreatureFromHandFaceDownEffect` `manaSpent`; `ExchangeTextBoxesEffect` `targetPredicate`; `ExileCardsFromGraveyardEffect` `maxTargetsFromMultikicker`; `MatchingCreaturesCantAttackOrBlockEffect` `description`; `MatchingCreaturesCantBlockMatchingCreaturesUnlessPaysLifeEffect` `description`; `PerpetuallyBoostCardEffect` `card`; `PreventDamageToControllerPerClericEffect` `alchemistId`; `RedirectAllCreatureDamageToControllerEffect` `sourceHasDeathtouch`, `targetIndex`, `targetIsAttacker`; `RepeatableAdditionalManaCost` `maxPaymentsPerCost`, `repeatedGraveyardCardCount`, `repeatedHandCardCount`; `StateTriggerEffect` `description`, `effects`; `ActionEvent.CoinsFlipped` `count`; `ActionEvent.DiceRolled` `diceCount`; `ActionEvent.PileGroupingOrGuessCaused` `controllerId`; `ActionEvent.Planeswalked` `playerId`; `BlockEvent` `newlyBlocked`; `DamageRecord.Source` `entryType`; `SpellEvent.AbilityResolved` `controllerId`; `AttachTrigger` `event`; `ControlChangeTrigger` `object`; `PlanarTrigger` `event`; `ActivationSources.ResolvedSource` `spell`; `AuraAttachmentService.OrphanedAuraRemoval` `card`; `GameQueryService.LandManaColorReplacement` `controllerId`; `GameQueryService.StaticSource` `position`; `PermanentRemovalService.RemovedPermanentInfo` `lastKnownCard`; `EtbEffectContext` `etbMode`; `PotentialManaService.SourceChecks.SourceAbility` `abilityIndex`, `permanentId`, `playerId`; `SacrificedPermanent` `permanentId`; `GraveyardTargetingSupport.Target` `destination`; `DestructionSupport.BatchOutcome` `destroyed`; `AlternativeCostChoice` `usingGrantedAlternateCast`, `usingGrantedFreerunning`, `usingGrantedProwl`; `CastCosts.SpliceCostPermanents` `action`; `CastFaceChoice` `handCardForTiming`; `CastPayability.CostWay` `label`; `CastPayment` `convokeContributions`; `CastTargetSupport.ChosenTargets` `first`, `groups`; `CostReductionChoice` `hasCostReduction`; `CreatureDeath` `attachments`, `card`, `controllerId`, `ownerId`, `permanent`; `TargetTriggers.TargetEffect` `effect`, `simultaneousWithPrevious`.

**Likely fix:** delete them with their constructor arguments, record by record, checking first that nobody relies on them for equality, that the client gets them from nowhere
else and, for an effect, what the card says.

---

## 159. `CardsDelved` and what feeds it have no user
**Found:** 2026-12-28, by a scan for constructors without a caller

No card and no service creates the amount `CardsDelved`; Murktide Regent, for which it was made, counts `CardsExiledWithSource`. Only for it `AmountEvaluationService` has a
branch and `countDelvedCards`, and `StackEntry.delvedCardIds` is set by `SpellCastingService` and copied by `CopySupport`.

**Likely fix:** delete the record, its branch, the stack entry's field with its two writers and the lines on it in `EFFECTS_INDEX.md` and `EFFECTS_QUICK_REFERENCE.md`.

---

## 160. Two kinds of graveyard targets still have checks of their own
**Found:** 2026-12-28, while giving a spell's and an ability's graveyard targets one description

`GraveyardTargetGroups` judges the target cards of every effect that states target groups (`CardEffect.graveyardTargets()`), for spells, abilities,
triggers, new targets and the check on resolution. Two kinds state none and keep branches of their own:

- `ExileCardsEffect` with a scope `TARGET_CARDS_ANY_GRAVEYARD`, `TARGET_CARDS_OPPONENT_GRAVEYARD` or `TARGET_CARDS_CONTROLLER_GRAVEYARD` (Rag Dealer): three
  branches of about 30 lines each in `TargetLegalityService.checkMultiTargetGraveyardAbility`, and their own cases in `ValidTargetService`, `GraveyardTargetingSupport`
  and `ActivationTargets`. The same exile written with the subject `Subjects.targetGraveyardCards(...)` needs none of them, so the scopes could go.
- a single target card of `ReturnCardFromGraveyardEffect` (`targetGraveyard`), which entry 137 takes apart: with a `CardSubject` for "which card" it becomes a target
  group of one, and `SpellCastingService.checkTargetLegality` loses `needsSingleGraveyardTargeting` and what hangs on it.

---

<!--
Template — copy everything between the lines, give it the next number, and append above.

## N. <Short title>

**Status:** open · **Found:** YYYY-MM-DD, <context in which it was spotted>

**Problem.** <What's wrong / duplicated / fragile, with concrete file and method names.>

**Why it matters.** <Bugs it caused or could cause; concrete examples.>

**Proposed direction.** <Target design, kept short.>

**Prompt to start it:**

```
<A self-contained prompt that can be pasted to kick off the refactor.>
```
-->
