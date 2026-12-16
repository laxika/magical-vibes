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

## 56. Fewer Roles than hosts are spread in battlefield order instead of where their creator chooses

**Status:** open · **Found:** 2026-11-27, rules-fixes run TK-1; the owner decided 2026-12-13 (entry 17's open question)

**Problem.** Asinine Antics and Twisted Sewer-Witch create one Role "attached to" each creature. When a replacement makes fewer
Roles than there are creatures (an opponent's Halving Season: "half that many of each of those kinds of tokens instead, rounded
down"), `AttachCreatedTokensToHostsEffectHandler` gives Role `i` to host `i * hosts / Roles`, so the creatures earliest in
battlefield order get them.

**Why it matters.** No rule picks battlefield order. The owner's decision follows the nearest rule, CR 303.4d ("If a spell or
ability would cause an Aura to become attached to more than one object or player, the Aura's controller chooses which object or
player it becomes attached to"): the creating player chooses which hosts get the Roles. The split for as many Roles as hosts or
more (a doubler) stays: each host gets as many as were made of its token, as the Roles' Doubling Season ruling has it.

**Proposed direction.** When the Roles are fewer than the hosts, the Roles' controller chooses that many distinct hosts (a
multi-permanent choice; the AI picks the opponents' best creatures for a drawback Role, its own for a boon); with as many Roles
as hosts or more, keep today's split.

**Prompt to start it:**

```
Do refactors-to-do.md entry 56: when a token creation makes fewer Aura tokens than it has hosts
(AttachCreatedTokensToHostsEffectHandler), the tokens' controller chooses which hosts get them (owner's decision, by CR 303.4d);
keep today's split when there are as many tokens as hosts or more. Read AGENTS.md, agent-docs/ARCHITECTURE.md and the topic file
for player choices first. Check Asinine Antics' and Twisted Sewer-Witch's rulings with get_rulings and verify every CR number with
get_rule. Add the choice (engine, AI, client prompt if needed), then tests in AsinineAnticsTest and TwistedSewerWitchTest with an
opponent's Halving Season: two creatures, one Role, the creator picks the second creature. Run only the touched test classes by
FQCN. Don't commit.
```

---

## 58. Mana an opponent pays into join forces or Mana-Charged Dragon is not a tax for Tax Taker

**Status:** open · **Found:** 2026-11-28, rules-fixes entry 18 line O60; the owner decided 2026-12-13 (entry 17's open question)

**Problem.** `EachPlayerPaysAnyManaEffectHandler` ("each player may pay any amount of mana": Minds Aglow, Shared Trauma,
Collective Voyage, Alliance of Arms, Mana-Charged Dragon) raises no `ActionEvents.taxPaid` for mana an opponent pays, so Tax Taker
("Whenever an opponent pays a tax from a spell or permanent you control ... This happens each time a spell you control or an
ability of a permanent you control causes an opponent to pay extra mana") doesn't see it.

**Why it matters.** Reflect's optional payment (Mirrored Lotus) already counts as a tax (rules-fixes run PY-1), and a join forces
contribution is the same kind of voluntary payment an opponent's spell or permanent causes; the owner decided both count. Tax
Taker is a playtest card with no rulings, and the Comprehensive Rules define no "tax" beyond the commander tax (CR 903.8).

**Proposed direction.** `EachPlayerPaysAnyManaEffectHandler` raises `ActionEvents.taxPaid(gameData, payer, controller, amount)`
for each opponent of the effect's controller who pays more than 0, as `ResolutionCostPaymentService` does for other payments.

**Prompt to start it:**

```
Do refactors-to-do.md entry 58: mana an opponent pays to EachPlayerPaysAnyManaEffectHandler (join forces, Mana-Charged Dragon)
is a tax paid to the effect's controller (owner's decision, consistent with Reflect from rules-fixes PY-1). Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then how ResolutionCostPaymentService raises ActionEvents.taxPaid. Raise it once per paying
opponent with the amount they paid; the controller's own payment is no tax. Add tests to TaxTakerTest: an opponent pays 2 into
the Tax Taker controller's Minds Aglow and the controller creates two Treasures; paying 0 creates none; the controller's own
payment creates none. Run only the touched test classes by FQCN. Don't commit.
```

---

## 59. Graveyard returns that place their cards one by one lose a card when two pause for a pre-entry choice

**Status:** open · **Found:** 2026-12-13, doing entry 39 (Rise of the Dark Realms returning two Adaptive Automatons)

**Problem.** Several multi-card returns in `GraveyardReturnSupport` still put each card through
`putCardOntoBattlefield` / `BattlefieldEntryService.putPermanentOntoBattlefield` in a loop: `resolveReturnAll` when the
effect has riders (haste, end-step exile, counters, granted colour or types, entering attacking), the tracked "this turn"
returns (`returnTrackedCardsFromAllGraveyards` and the controller-only branch of `resolveReturnAll`),
`resolveReturnAllWithAttachments` and `putCardsFromGraveyardAndExileOntoBattlefieldSimultaneously`. When a card's entry
pauses for a `PreEntryChoiceSupport` choice (devour, "you may have it enter tapped", a creature-type choice that shapes
entry counters, "enters with your choice of" counters, tribute), the loop goes on, and the next paused card's prompt
replaces the first one's: the first card has left the graveyard but is never placed. A paused card also enters after
the rest rather than with them. A plain return-all already enters as one batch through `BattlefieldEntryBatchSupport`
(`isPlainBattlefieldReturnAll`), as does every return with `chooseAuraAttachment`.

**Why it matters.** A card vanishes (two Tributes returned by a haste-granting mass return; two devour creatures from a
tracked return), and a paused card's entry triggers don't see the others it entered with (CR 614.12, 603.6a).

**Proposed direction.** Route these returns through `BattlefieldEntryBatchSupport` too, carrying their riders on each
`BattlefieldEntryCard` (or as after-entry steps) the way `applyEnteringAs` carries counters and attack sides, then
remove the per-card loops.

**Prompt to start it:**

```
Do refactors-to-do.md entry 59: make the remaining multi-card graveyard returns enter as one batch through
BattlefieldEntryBatchSupport. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md.
Start with failing card tests: a rider return-all (haste or end-step exile) and a tracked "this turn" return, each
returning two creatures with a pre-entry choice (tribute, devour), asserting both enter and both choices are asked.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 60. "As this enters" choices outside `LinkedChoice` ignore copy effects and gains

**Status:** open · **Found:** 2026-12-13, doing entry 42 (gained abilities' linked choices keyed by gain link)

**Problem.** Only `LinkedChoice` choices are kept per `LinkedScope` (copy effect, gain link). The other "as this enters,
choose …" results are plain `Permanent` fields read by whatever ability refers to "the chosen …": `chosenColor` /
`chosenColors`, `chosenName`, `chosenSubtype`, `chosenCardType`, `chosenNumber`, `chosenManaValueParity` and others.
`ActivatedAbilityExecutionService.snapshotEffects` bakes `permanent.getChosenColor()` into a gained or copied
`AwardChosenColorManaEffect`. Read from the code, not yet pinned by a test: Vesuvan Doppelganger that entered as Voice of
All choosing blue, then copying Quirion Elves, adds blue with the Elves' "one mana of the chosen color" ability.

**Why it matters.** CR 607.5a (its second example is exactly that Doppelganger): an ability whose linked "choose" ability
was not copied or gained with it, or for which no choice was made, refers to an undefined choice and does nothing. CR 707.7
and 607.5 scope the choices of copied and gained pairs the same way.

**Proposed direction.** Move those choices under the same `LinkedScope` key as `LinkedChoice`, either as more
`LinkedChoice` pairs with typed values or as a scoped map per choice kind. Readers then pass the scope the way the
`LinkedChoice` readers pass `entry.getGainLink()`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 60: "as this enters" choices other than LinkedChoice (chosen color, name, creature type, card
type, number, parity) must be scoped by copy effect and gain like LinkedChoice (CR 607.5a, 707.7). Read AGENTS.md,
agent-docs/ARCHITECTURE.md and the "linked choice" rule in agent-docs/architecture/effect-building-blocks.md first; verify CR
numbers with get_rule. Start with a failing test (Vesuvan Doppelganger as Voice of All choosing blue, then copying Quirion
Elves: its chosen-color mana ability adds nothing), then propose the keying and show me before changing the readers. Run
only the touched test classes by FQCN. Don't commit.
```

---

## 61. Casts made while something resolves still fall back to a permanent's alternative cost by affordability

**Status:** open; every cast a player makes (from hand, the command zone, another player's hand, the top of a library,
exile, outside the game, the battlefield or a graveyard) names its alternative cost or permission and never falls back
(2026-12-15); only casts an effect makes while it resolves still do ·
**Found:** 2026-12-13, doing entry 43 (a hand cast names every alternative cost it pays)

**Problem.** A mana payment outside the hand's cast pipeline (`SpellCastingService.computeSpellManaPaymentInternal`
with no `GameData.castSource` and a zone other than the hand or the command zone) still pays a permanent's "rather than
pay the mana cost" (Jodah, Fist of Suns, Kentaro, Demon of Fate's Design, Nissa) by itself when the mana cost can't be
paid (`CastingCostService.findAffordableAlternativeCostSelection`), and never when it can. Those payments are the casts
an effect makes while it resolves and pays for: `payResolutionExileCastCost`, `castCardFromLibraryWhileSearching`, the
free-cast queue's graveyard casts (`ExileFreeCastQueueSupport`), `SplitCardCastSupport` and
`AlternativeCostPaymentSupport`'s spell-cost payments from a zone other than the hand.

**Why it matters.** CR 601.2b and 118.9a: the player picks the one alternative cost, also for a cast made during a
resolution. Such a cast whose mana cost can be paid can't be made for Jodah's {W}{U}{B}{R}{G}, and one that can pay
either gets whichever the engine finds first.

**Proposed direction.** Offer a permanent's alternative costs in those casts' prompts (as the hand list does,
`GameQueryService.handAlternativeCosts` with `HandAlternativeCost.Source.GRANTED_BY_PERMANENT`), carry the chosen id on
the answer, and drop the fallback, so `findAffordableAlternativeCostSelection` is left to the views' playability checks.

**Prompt to start it:**

```
Do refactors-to-do.md entry 61: let casts an effect makes while it resolves name a permanent's alternative cost
(Jodah, Kentaro, Demon of Fate's Design, Nissa) and drop the affordability fallback in
SpellCastingService.computeSpellManaPaymentInternal. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
casting-stack.md ("A hand cast names the alternative cost it pays"). Verify CR 601.2b and 118.9a with get_rule. Start
with a failing card test: a card an effect lets be cast from the graveyard while it resolves, with an affordable mana
cost, cast for Jodah's {W}{U}{B}{R}{G}. Run only the touched test classes by FQCN. Don't commit.
```

---

## 62. `ChooseCreatureTypeAtResolutionEffect` also chooses land types under a creature-type name

**Status:** open · **Found:** 2026-12-14, refactors entry 54 run 1b (Vision Charm)

**Problem.** Run 1b gave `ChooseCreatureTypeAtResolutionEffect` an `Offered` option (`CREATURE_TYPES`, `LAND_TYPES`;
`.landType()` is Vision Charm's "choose a land type"), and the pick is kept in `StackEntry.chosenCreatureType`, read by
`PermanentHasTypeChosenThisResolutionPredicate`. The record and the field still say "creature type". Separately,
`SpellNonbasicLandTypeChoice` (used by `EachControlledLandOfChosenNonbasicType…EffectHandler`) is a third subtype choice of its own.

**Why it matters.** Names in rules terms are how card authors find a step; a land-type step hidden under a creature-type name
gets re-invented.

**Proposed direction.** Rename the record to `ChooseSubtypeAtResolutionEffect` (and its handler, the field to a chosen-subtype
name; ~41 files), and make the nonbasic-land-type choice an `Offered` value if its handler folds onto the step.

**Prompt to start it:**

```
Do refactors-to-do.md entry 62: rename ChooseCreatureTypeAtResolutionEffect (+ handler, StackEntry.chosenCreatureType and its
accessors) to subtype names, and check whether SpellNonbasicLandTypeChoice's handler can use an Offered.NONBASIC_LAND_TYPES
option. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Update agent-docs and the ledger. Run the tests from
python3 -I scripts/effect-inventory.py --tests-for ChooseCreatureTypeAtResolutionEffect plus the architecture tests. Don't commit.
```

---

## 68. Close the turn history's remaining gaps

**Status:** open · **Found:** 2026-12-15, entry 66 (the TurnHistory migration)

**Problem.** Entry 66 moved "this turn" facts onto `GameData.turnHistory()` and its query classes in `model/rules`.
The first pass on this entry fixed Runed Terror's "last turn" records (`GameData.wholeTurnHistory`), dynamic tokens in
departures, mana abilities activated from a graveyard or hand, counters put by a cost or a damage replacement
(`PermanentCounterSupport.announceCountersPut`), Blazing Torch's sacrifice, the speed guard's name and most of the test
workarounds. Left:
- A graveyard-to-graveyard move (Timmerian Fiends) emits no `ZoneChangeEvent`: `RulesEventLog.arrived` drops a move
  whose zones match, but each player's graveyard is its own zone (CR 400.1). `ZoneChangeEvent` has one `ownerId`, which
  readers such as `TriggerIndex.leftGraveyardCandidates` take as the holder of both zones, so the event needs the
  holder of the zone it left first.
- The post-departure shuffle-or-exile fallback in `GraveyardService` (`GraveyardShuffleOrExileReplacementChoice`) keeps
  a departure drained with its first destination. Sacrifice and state-based deaths ask first (CR 616.1) and record
  the right zone; find out which paths still reach the fallback before changing it.
- `creatureTapCountsThisTurn` stays a field until the owner settles which earlier taps count for "becomes tapped for
  the first time during each of your turns" (Tale of Katara and Toph, Captain America, Living Legend). Neither card
  has a ruling. Then count from `TapEvent.BecameTapped` (about 30 emitters; a creature flag only if earlier
  noncreature taps don't count) and drop the field.
- The legacy `PermanentRemovalService.sacrificePermanentToGraveyard` (card tests only) emits no `ActionEvent.Sacrificed`.
- `LichsDuelMasteryRiderTest` still calls `gd.beginTurnRecords()` so Game of Chaos's flip-again is the turn's first
  flip for Edgar; a flip-again is always the turn's second flip, so the test needs a deterministic coin instead.
- Cost per event, unmeasured: `DamageRecords.snapshotCard` copies the card of every damaging permanent;
  `SpellEvent.AbilityResolved` goes through the trigger pipeline on every resolution with no trigger reading it; the
  discard-in-graveyard checks of `LibraryHistory` scan the whole history once per graveyard card in targeting loops.

**Why it matters.** Each event gap is a fact the history misses, and with it every trigger on the same occurrence.

**Proposed direction.** Give `ZoneChangeEvent` the left zone's holder and emit graveyard-to-graveyard moves. Trace the
fallback's callers. Settle the tap question, then count from `BecameTapped`. Measure before touching the per-event costs.

**Prompt to start it:**

```
Do refactors-to-do.md entry 68: close the turn history's remaining gaps. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
the TurnHistory entry in agent-docs/architecture/game-state.md first. Do each item in the entry, one per step, emitted
on every path, with a trigger or history test each. Run only the touched test classes by FQCN plus the card tests of
the cards involved. Don't commit.
```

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
