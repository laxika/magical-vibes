# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 19. A seeded random source for each game

**Status:** open · **Found:** 2026-11-25, the effect cleanup (entry 17's open question, entry 18 line O21); the owner said yes
2026-11-28

**Problem.** The engine has no game-owned random source. About 170 call sites draw their own randomness:
`Collections.shuffle` with no `Random` argument (about 94: library shuffles in `LibraryShuffleHelper`, "in a random order" puts to
the bottom, seek and conjure handlers), `ThreadLocalRandom.current()` (about 78: coin flips in `CoinFlipService`, dice in
`DiceRollService`, `D20RollService` and `PlanarDieRoller`, random discards, random targets and random graveyard picks in the effect
handlers, `TriggeredAbilityStackService`, `PlayerInteractionSupport`), and private `new Random()` fields in `GameSetupService`,
`MulliganService`, `GameTimeoutService` and the webservice's `DraftService`. The AI's `MCTSEngine` and `Determinizer` already take
a seed, but only for their own simulations.

**Waiting on it.** Entry 151 (the end-to-end test) needs a seed set in the server's configuration. `LichsDuelMasteryRiderTest` calls `gd.beginTurnRecords()` so Game of Chaos's flip-again is the
turn's first flip for Edgar, King of Figaro; a flip-again is always the turn's second flip, so the test should force a
heads coin instead once the harness can.

**Why it matters.** A test can't fix a random pick: a random discard, a coin flip, a die roll, a random target or the order of a
shuffle can only be asserted by its set of possible outcomes, or worked around by giving the effect a single candidate. The
harness's opening hand is random too (7 cards from a shuffled deck), so hand assertions on its cards flake. A game can't be
replayed from its seed to reproduce a reported bug.

**Proposed direction.** One random source per game, held on `GameData` (or a `GameRandom` bean keyed by game) and seeded at game
creation; every site above draws from it (`Collections.shuffle(list, random)`, `random.nextInt(...)`). The seed is logged with the
game so a game can be replayed. `GameTestHarness` gets a way to set the seed, and a way to force the next outcomes (the next coin
flip, die roll or random pick) for tests that need a specific result. Deep copies for the AI keep a copy of the source, so a
simulation doesn't advance the real game's sequence. An architecture test bans `ThreadLocalRandom`, `Math.random`, `new Random()`
and the one-argument `Collections.shuffle` in the engine's main sources outside the game random source.

**Prompt to start it:**

```
Do refactors-to-do.md entry 19: give each game one seeded random source and route every random draw through it. Read AGENTS.md
and agent-docs/ARCHITECTURE.md first (thread safety, GameData deep copies for the AI). Inventory every ThreadLocalRandom,
Math.random, new Random() and one-argument Collections.shuffle in the engine, AI, webservice and card modules' main sources, then
propose where the source lives (GameData or a per-game bean), how it is seeded and logged, how AI deep copies treat it, and the
GameTestHarness API (set the seed; force the next coin flip, die roll or random pick). Show me the design before changing the
call sites. Then move the call sites in batches by service, add an architecture test that bans the old calls, and add tests that
a fixed seed gives the same shuffle and that a forced outcome is used. Run only the touched test classes by FQCN. Don't commit.
```

---

## 136. A spell's targets in graveyards are chosen by two separate `if` chains over eight effect types

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `SpellCastingService.handCastGraveyardTargets` (562 lines) handles a cast from hand and
`zoneCastGraveyardTargetChoice` (173 lines) a cast from any other zone. Both look for the same effect records one by one
(`ReturnTargetCardsFromGraveyardToHandEffect`, `...ToBattlefieldEffect`, `ShuffleTargetCardsFromGraveyardIntoLibraryEffect`,
`PutTargetCardsFromGraveyardOnTopOfLibraryEffect`, `ExileCardsFromGraveyardEffect`, `IndependentlyTargetedGraveyardCardsEffect`,
`ReturnUpToOneOfEachFilter...`, `ReturnTargetCreaturesOfChosenType...`) and work out scope, count and refusal for each. The hand
version's `oneOfEachFilterGraveyardEffect != null` branch is in its `else if` chain twice, word for word, so the second can never
run. The answers go through `GraveyardTargetOperationState`, about 28 loose fields that each branch sets and clears by hand.
`GraveyardTargetingService`, `GraveyardTargetingSupport`, `TargetLegalityService`, `CastTargetSupport`, `ActivationTargets`,
`ValidTargetService` and the AI test for some of the same types again.

**Why it matters.** A rule fixed for one zone is not fixed for the other, a new "target cards in a graveyard" effect needs a branch
in each place, and a field a branch forgets to clear leaks into the next cast.

**Proposed direction.** `CardSubject.TargetGraveyardCards` (filter, scope, minimum and maximum, X, single graveyard, target player)
already describes such a target and 11 cards use it. Make it, or a list of it for several groups, the only description: each effect
states its own, and one method turns it into candidates, bounds, a refusal or a prompt for every zone. Then fold the effect records
into a verb over that subject. The state object becomes the prompt's own context record. Expected to remove 1,000 lines or more.

**Prompt to start it:**

```
Do refactors-to-do.md entry 136: one description and one code path for a spell's targets in graveyards. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and architecture/casting-stack.md first. Start by deleting the unreachable second
oneOfEachFilterGraveyardEffect branch in SpellCastingService.handCastGraveyardTargets. Then tabulate, for each effect type, what the
hand and the zone path compute (scope, min, max, X, refusal), and list every difference; settle each with the rules and rulings
before merging, since one of the two is wrong. Show me the table and the target design, then migrate one effect type at a time with
tests for a hand cast, a flashback cast and a cast from exile. Don't commit.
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

## 140. `PlayCardRequest` still accepts 18 choices the client never sends

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** Spells are cast with `BeginCastRequest`, and the client sends `PLAY_CARD` only for a land, foretelling, plotting and a
face-down cast. Yet the record has 34 components, 18 of which the client's `PlayCardMessage` doesn't even declare (`xValue`,
`damageAssignments`, `targetIds`, `convokeCreatureIds`, `phyrexianLifeCount`, `kicked`, `buyback`, `costPayments`, `giftPromised`,
`modalXValue`...). `PlayCardRequestDispatchService` (407 lines) translates them all, and `CastRequest` (35 components) repeats them.
The AI and the test harness build `PlayCardRequest`s too, though neither is a network client.

**Why it matters.** A second way to announce a whole cast has to be kept correct beside the cast session, and it is open to any client.

**Proposed direction.** Replace the message with small ones for what is really sent (play a land, foretell, plot, cast face down), and
have the AI and the harness use the engine's own `CastRequest` and cast session. Then delete the dispatcher's translation.

**Prompt to start it:**

```
Do refactors-to-do.md entry 140: shrink PLAY_CARD to what the client sends. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. List who
builds PlayCardRequest (client, AiGameActions, GameSimulator, GameTestHarness, tests) and with which components. Propose the
replacement messages and how the AI, the harness and the 12 test files that use it move to CastRequest. Then change engine, client and
tests together, and delete the unused components and PlayCardRequestDispatchService's translation. Don't commit.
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
pass doesn't cover. `STATIC_EVALUATION_MIGRATION.md` moved conditions and predicates onto layered reads, and left this method in place.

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
work this way: they only ask, and a following step acts. `PermanentChoiceContext.AttachEquipmentToCreature` has a branch and a method in
`ChosenPermanentActionContinuation`, but nothing creates it.

**Why it matters.** The "then" part copies verbs that exist as effects, and copies drift: whether a removal asks its replacements, puts
its triggers together or resumes the resolution is decided again in each.

**Proposed direction.** Do for permanents what was done for cards. `ChoosePermanentsEffect` records the chosen permanents in the
resolution, and the existing verb reads them through a subject. Contexts that ask for a cost, a target or an attack stay. Go verb by
verb: tap and untap, return to hand, sacrifice and destroy, counters.

**Prompt to start it:**

```
Do refactors-to-do.md entry 144: prompts for permanents only ask, and steps act. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
architecture/resolution.md and architecture/effect-building-blocks.md first. Delete the never-created AttachEquipmentToCreature context.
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
unspecified order may also stand in the way of replaying a game from its seed (entry 19).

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

## 150. Leftovers to delete

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** Small things that no longer do anything:

- About 70 methods in main code whose name appears nowhere else, and about 95 that only tests use. Among the unused:
  `GameQueryService.canSacrificePermanentForEffect`, `getEffectiveGraveyardTriggerEffects`, `anyOpponentControlsMoreLands`,
  `hasProtectionFromResolvingColoredSpell`, `isDamageSourceArtifact`; `StepDepartureSupport.destroyThenContinue`, `departOrResolveAgain`,
  `departAsNextStep`, `sacrificeThenIfSacrificed`; `DestructionSupport.destroyBatchDestroyed`, `collectPermanentIdsWithAnyCounter`,
  `removeOneCounterAndLog`; `SpellCastingService.askFreeCastSacrificeAllFirst`. The effect record `TargetedGraveyardAndPlayerEffect` has
  no user. The count is by name, so check each for reflection, `@ValidatesTarget` and Spring setters.
- `LegacyDepartureFallback` always throws since the leave-the-battlefield redesign finished. Its `watch`, `unwatch` and `Hit`, and
  `@FailOnLegacyDepartureFallback` on 59 test files, record something that now fails by itself. A plain exception is enough.
- Plan documents of finished work: `TARGET_PREDICATE_PLAN.md` (`TargetCategory` is gone from the main sources; row 5 of its review
  needs a last look), `STATIC_EVALUATION_MIGRATION.md` (two boxes unticked) and `leave-battlefield-redesign.md` (only its repeatable step
  14 is open). Rules worth keeping go to the owner's Javadoc. A few source comments and documents link to them.
- 138 lines in 55 Java files with text saved in the wrong encoding (`â€”` for a dash).

**Why it matters.** Dead methods are read, updated and mocked in tests, and finished plans describe an engine that no longer exists.

**Prompt to start it:**

```
Do refactors-to-do.md entry 150. Read AGENTS.md first. List again the methods in main code that nothing calls, excluding overrides,
Spring setters, @ValidatesTarget and reflection, and delete them; repeat until none are left. For methods only tests use, propose which
to delete with their test and which to move to test fixtures. Replace LegacyDepartureFallback with a plain exception and remove its
annotation. Fix the wrongly encoded lines. For each plan document, show me what is still open before deleting it. Compile every module
and run the tests of the classes you touched. Don't commit.
```

---

## 151. An end-to-end test that plays one fixed game through the real client and server

**Status:** open, blocked by entry 19 (seeded random source) · **Found:** 2026-12-28, during entry 140; the owner asked for it

**Problem.** Nothing tests the client and the server together. The client's specs use a fake `WebsocketService`, also those that run in
a browser (`*.browser.spec.ts`). The server's tests, the card tests and the AI games never go through the client's messages. The GitHub
build (`.github/workflows/build.yml`) skips the frontend.

**Why it matters.** A change can pass every test and still break play. Example: the client began every hand card with `BEGIN_CAST`, whose
face step (`CastAnnouncer.announcePlayerFace`) skipped lands, so a Forest in hand was refused with "No face of the card can be cast now".
By git history that was on main from about 2026-12-19 to 2026-12-28. Each side did what its own tests expected.

**Proposed direction.** Playwright (already a dev dependency of the client) starts the server on a free port with its own empty database
and drives two browser contexts, one per player. Both log in, one creates a game, the other joins, and they play a scripted game to its
end. Every run has the same decks, starting player, hands, draws and actions, and therefore the same result.

- **Two scripted humans, no AI.** The hard AI searches for a fixed time (`ai.mcts.time-budget-ms`), so its choices depend on the machine.
- **The seed comes from the server's configuration, never from a message:** a client that could set or see it would know every draw. Entry 19
  has to cover `GameSetupService` (both shuffles, the starting player) and `MulliganService`.
- **A seed alone may not be enough.** Ids are random UUIDs and `GameData` has about 40 hash collections keyed by them, so anything that
  follows their iteration order can differ between runs, as can the order of `Set.of` between JVMs. Make such order fixed where it
  reaches the game or the script. Address cards by name and zone in the script, not by id or position.
- **Two fixed, small decks** of simple cards, chosen so that the game covers the basics: keep a hand, play a land from hand, cast a creature and
  pay with lands, cast a spell with a target, attack, block, answer a prompt, pass the turn, win.
- **Checks:** both starting hands, the state each player sees after each turn, the winner, and no error message or browser console error.
- **No fixed waits:** wait for what the page shows. The components have no `data-testid` yet; add those the script needs.
- **No network:** serve the card data the decks need from a fixture, and answer the client's Scryfall image requests in the test.
- It runs with one command and in the GitHub build. Keep it to one game (a second only for a clear gap), because browser tests are slow and
  break easily. A run that fails keeps Playwright's trace and the server log.

**Prompt to start it:**

```
Do refactors-to-do.md entry 151: one end-to-end test that plays a fixed two-player game through the real client and server. Entry 19 must
have landed first; stop if it hasn't. Read AGENTS.md and agent-docs/ARCHITECTURE.md. Check that a seed from the server's configuration
gives the same starting player, hands and draws in two separate server processes, and find what still differs (UUID-keyed hash collections,
Set.of, timing). Show me the decks and the script of the game before writing the test. Then build it with Playwright: own port and
database, two browser contexts, no AI, no network, no fixed waits. Run it 20 times in a row and compare the game logs, which must be the
same apart from ids and times. Show that it fails when hand lands are refused again. Add it to the GitHub build. Don't commit.
```

---

## 152. Injected services and record components nothing reads
**Found:** 2026-12-28, deleting the methods nothing calls.
About 90 private fields of main classes are written but never read, mostly services a constructor still takes
(`AbilityActivationService` has six, `CombatService` five, `GraveyardChoiceHandlerService` five), and 67 `@Slf4j` loggers are never used. The
component `heldCard` of `PendingMayAbility` is passed on by every constructor and `with…` method and read by nobody. About 350 constructors
outside the card classes have no caller in main or test code (mostly shorter constructors of effect records). `scratch/R150/Fields.java` lists
the fields and `scratch/R150/out/constructors.tsv` the constructors. Likely fix: delete them; for the services also in the tests that build
the classes with mocks.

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
