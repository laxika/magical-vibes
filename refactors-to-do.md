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

## 54. One-card effect records that each need a small general option

**Status:** open · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

Entries 54 and 55 are what is left of entry 16 at step C124 (its last version: `git show 63bad900f3f:refactors-to-do.md`; what
the effect cleanup built is in `agent-docs/architecture/effect-building-blocks.md`). Entry 47, the per-player records, closed on
2026-12-14 with Benthic Anomaly's fold (ledger steps `entry 47 1` to `entry 47 12`). Each line is a record whose latest verdict in
`scripts/effect-audit-ledger.csv` is `blocked-*`; read its full note there before starting it. A fold rewrites the cards, deletes
the record and its handler, adds a ledger row (step name `entry <N> <run>`), updates agent-docs and lowers
`EffectCountRatchetTest`'s baselines. The owner decided (2026-12-05) that one-card records fold too, onto a general option named
in rules terms, never one named after the card. Multiplayer-only cases go to `required-by-multiplayer.md`.

**Problem.** 14 records each wait for one part only their card needs; each line names it. Build it as a general option on a
shared verb, subject, predicate, amount or condition, then fold:

- `ConjureRandomCreatureWithManaValueEffect` (Variable Solutions, Cosmic Sovereign, Anina, Expansive Reapplication, Fear of
  Change; found by run 1a): `ConjureCardsEffect.atRandomWithManaValue(CREATURE, amount, ontoBattlefield())` now exists; its
  temporary form also needs haste for the turn and exile at the next end step as steps over `createdThisResolution()`.
- `ConjureCardOntoBattlefieldEffect` (engine-built option of `DraftFromSpellbookEffect`): `ConjureCardsEffect` with a
  drafted-not-conjured form (Brood Astronomer) and entering counters (Volatile Orbit's eight charge counters).
- `MayCastExiledCreatureCardsWithHatchingCountersEffect`: a card subject over face-down exiled cards judged by their face
  (`exiledCards(...)` judges a face-down card without characteristics, CR 406.3a).
- `GrizzledHuntmasterEffect`: `IntuitionEffect` over a hand (an `andHand()` zone) and an amount of the exiled cards that came
  from the hand.
- `PutTimeCountersOnTargetExiledCardWithSuspendEffect` (Soovril): a "put into exile from your graveyard this turn" predicate, and
  a choice among the exiled-card counter verbs.
- `GainControlOfTargetUntilRansomEffect` (Squidnapper): a granted activated ability that binds its granting player and source for
  `PayRansomEffect`.
- `ExileTargetCreatureCardFromGraveyardPutPowerCountersEffect` (Flesh // Blood): a target exile step bound to the fused mode's
  graveyard slot (`AmountThisWay.exiledPower()` exists).
- `ExileOpponentsGraveyardsAndCreateArtifactTokenCopyEffect` (Espers to Magicite): a card target filter that reads the made
  entry's carried `cardsThisWay(EXILE)` as its target is chosen (`TriggerTargetCollector` has no step results).
- `ChooseCardFromGraveyardAndConjureDuplicateIntoHandEffect` (Nashi): a secret choice that both the choice and the conjure keep
  out of the log, and a perpetual flash grant to a nonland duplicate.
- `HuntedByTheFamilyEffect`: a facing-player subject (or a `facedBy` that keeps the target), with the eight cards that read
  `targetPlayerDeclaredElsewhere()` after `facedBy` moved onto it.
- `EachPlayerDiscardsHandThenConjuresFromAdjacentPlayerLibraryEffect` (Juggle the Performance): `DiscardHandEffect(eachPlayer())`
  fits; left: a `ConjureCardsEffect` of N random cards from the library of the player to each conjurer's right with the perpetual
  any-mana-type grant (`perpetualAnyColorManaForCastCardIds`). If not worth building, re-file the class as `unique`.
- `ConjureDuplicateOfTargetExiledCardIntoHandEffect`: each face is `ConjureCardsEffect.duplicateOf(targetCardExiledWithSource(
  filter), intoHand())` + perpetual steps over `cardsThisWay(CONJURE)`, once the specialize trigger's made ability can carry them.
- `FatesealEffect`: `ChoosePlayerEffect` (an opponent) + `ScryEffect` over `playersThisWay(CHOOSE)`, once the scry handler has a
  controller-arranges option for another player's untargeted library.
- `ReturnedPermanentReturnsTargetPermanentCardFromGraveyardEffect` (Jailbreak): Torpor Orb judged on the card, and the mana-value
  bound (fold run 6c's reasons).

**Why it matters.** The owner decided (2026-12-05) that fewer effect types pays off on its own, even one card at a time.

**Proposed direction.** A few lines per run, each part named in rules terms and documented in agent-docs.

**Prompt to start it:**

```
Do refactors-to-do.md entry 54 for "<records>": build each one's general option and fold the record onto the existing verbs and
subjects. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 55. Sibling records and client prompts to unify before their folds

**Status:** open · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 54's opening paragraph.

**Problem.** 8 records wait for a sibling path, a client prompt or a floating payload to be unified first, and two survivors
could take their siblings' options:

- `ReturnDyingCreatureToBattlefieldEffect`: the same card by two paths (attach and steal tracking here, exile origin and a control
  effect there); one path first.
- `MustBlockTargetCreatureEffect`: two positional targets (blocker and blocked), with `MustBlockSourceEffect` as its floating
  payload; no verb floats a payload on one target that names another.
- `GoadCreaturesUntilNextTurnEffect` (Kardur): a floating rule over a predicate, also requirement-only; not the locked goad
  designation of the target verb.
- `LookAtTopCardsHandTopBottomEffect` (Expressive Iteration's sibling) and `LookAtTopCardsHandBottomExileEffect`: folding them into
  one destination set changes the client prompt (`handBottomExile` and `handTopBottom` are separate frontend flows).
- `GuidedPassageEffect`: `ChooseCardEffect.oneOfEach` asks one quality at a time, so a land creature taken as the creature can
  leave the land choice empty; today's one prompt validates the whole set.
- `ReboundCastFromExileEffect`: `CastCardsWithoutPayingManaCostEffect.upTo(1, that exiled card)` offers a pick-the-spells prompt,
  not rebound's may: the fold changes the prompt of every rebound card (about 40 test classes) and needs a card subject for a
  delayed ability's referent in its exile stay.
- `ReturnTargetSpellOrNonlandPermanentToHandAndPerpetuallyIncreaseCastCostEffect` (Nightclub Bouncer, Talion): unify the
  spell-or-permanent returns (`ReturnTargetSpellOrCreatureToHandEffect`, `ReturnTargetSpellOrPermanentToHandEffect`) into one verb
  that records RETURN (`BounceSupport.returnSpellToOwnerHand` records none), then `ReturnToHandEffect` +
  `PerpetuallyChangeCastCostEffect(cardsThisWay(RETURN), 2)`.
- Not blocked: `CopySpellEffect` (token-with-haste, colour, legendary and target-controller options) and
  `CopyTargetActivatedOrTriggeredAbilityEffect` (dynamic copy count, "can't be copied" marker) could become
  `CopySpellOrAbilityEffect.target(filter)` options over the same `copy`.

**Why it matters.** Two paths for one rule drift apart; each client flow kept for one record is frontend code to maintain.

**Proposed direction.** One sibling pair or prompt per run; the prompt folds need a frontend change in the same run.

**Prompt to start it:**

```
Do refactors-to-do.md entry 55 for "<line>": unify the sibling path or client prompt it names, then fold the record. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/effect-building-blocks.md first (and the frontend topic file for a prompt
fold); read each record, handler and reader to the end and its ledger note in scripts/effect-audit-ledger.csv. Check Oracle text
with get_card and rulings with get_rulings, verify CR numbers with get_rule. Rewrite the cards, delete the records and handlers,
add a ledger row per class, update agent-docs, lower EffectCountRatchetTest. Run the test classes of every card that used a
deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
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

## 57. "Discard one of them" and "drawn cards only" offer cards a replacement drew

**Status:** open · **Found:** 2026-11-27, rules-fixes run DR-1; the owner decided 2026-12-13 (entry 17's open question)

**Problem.** `StackEntry.drawnCardIdsThisResolution` (filled by `DrawCardEffectHandler`) holds every card a draw instruction drew,
a replacement's draws included. Two readers treat it as "the cards drawn" and act on them: `DiscardEffect`'s
`onlyCardsDrawnThisResolution` (`DiscardEffectHandler`; Casting of Bones, Krovikan Sorcerer, Soldevi Sage: "draw N cards, then
discard one of them") and `MayCastAnySpellFromHandWithoutPayingManaCostEffect.drawnCardsOnly` (and its `revealDrawnCards`). DR-1
made them offer a replacement's draws (a doubled draw used to offer none).

**Why it matters.** CR 614.11b: "If an effect would have a player both draw a card and perform an additional action on that
card, and the draw is replaced, the additional action is not performed on any cards that are drawn as a result of that
replacement effect" (also CR 121.6c; Pact Weapon's and Jace, Mirror Mage's rulings apply it). Discarding or casting one of the
drawn cards is such an action, so with Alhammarret's Archive doubling every draw, Casting of Bones draws six and discards none.
The counts stay as they are: `CardsDrawnThisResolution` and "if you drew N" include a replacement's draws (The Royal Scions' and
Ancient Excavation's rulings).

**Proposed direction.** Keep `drawnCardIdsThisResolution` for counts; the two card readers read only the cards whose draw no
replacement changed (`GameData.unreplacedDrawnCards`, as `DrawCardEffectHandler` already does for `cardsThisWay(DRAW)`'s "that
card").

**Prompt to start it:**

```
Do refactors-to-do.md entry 57: DiscardEffect.onlyCardsDrawnThisResolution and MayCastAnySpellFromHandWithoutPayingManaCostEffect's
drawnCardsOnly / revealDrawnCards must offer only the cards whose draw no replacement changed (CR 614.11b, owner's decision),
while CardsDrawnThisResolution keeps counting a replacement's draws. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
DrawCardEffectHandler's unreplacedDrawnCards bookkeeping. Verify every CR number with get_rule. Find the DR-1 tests that assert a
replacement's draws are offered (CastingOfBonesTest, KrovikanSorcererTest, SoldeviSageTest and the free-cast readers' tests) and
rewrite them to the new rule; add one where a draw is partly replaced (only the unreplaced cards are offered) and one where every
draw is (nothing to discard). Run only the touched test classes by FQCN. Don't commit.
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

## 61. Casts outside the hand still fall back to a permanent's alternative cost by affordability

**Status:** open · **Found:** 2026-12-13, doing entry 43 (a hand cast names every alternative cost it pays)

**Problem.** A cast from hand or the command zone pays a permanent's "rather than pay the mana cost" (Jodah, Fist of
Suns, Kentaro, Demon of Fate's Design, Nissa, Worldsoul Speaker) only when it names it. A cast from exile, the top of a
library or a graveyard still has no way to name one: `SpellCastingService.computeSpellManaPaymentInternal` falls back to
the first affordable one (`CastingCostService.findAffordableAlternativeCostSelection`) when the mana cost can't be paid,
and never uses one when the mana cost can be.

**Why it matters.** CR 601.2b and 118.9a: the player picks the one alternative cost, from any zone. A card cast from
exile whose mana cost can be paid can't be cast for Jodah's {W}{U}{B}{R}{G}, and one that can pay either gets whichever
the engine finds first.

**Proposed direction.** List a permanent's costs for exile and library-top casts too (as the hand list does,
`GameQueryService.handAlternativeCosts` with `HandAlternativeCost.Source.GRANTED_BY_PERMANENT`), carry the chosen id on
those requests and views (the graveyard's own `castPermissionId` list for graveyard casts), and drop the fallback.

**Prompt to start it:**

```
Do refactors-to-do.md entry 61: let exile, library-top and graveyard casts name a permanent's alternative cost
(Jodah, Kentaro, Demon of Fate's Design, Nissa) and drop the affordability fallback in
SpellCastingService.computeSpellManaPaymentInternal. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
casting-stack.md ("A hand cast names the alternative cost it pays"). Verify CR 601.2b and 118.9a with get_rule. Start
with a failing card test: a card cast from exile with an affordable mana cost, cast for Jodah's {W}{U}{B}{R}{G}. Run
only the touched test classes by FQCN. Don't commit.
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

## 63. Multi-group triggered abilities prompt for an optional group before finding a required group has no target

**Status:** open · **Found:** 2026-12-14, refactors entry 54 run 2c (Earth Rumble)

**Problem.** `ETBTokenTargetService.processNextETBTokenMultiTargetTrigger` walks a made or triggered ability's target groups
one by one and only learns that a later required group has no legal target when it reaches it. Earth Rumble's reflexive fight
with no creature an opponent controls first asks for the optional "up to one target creature you control", then removes the
ability (CR 603.3d). The outcome is right, but the prompt is pointless; Favored Enemy and the other multi-group triggers act the
same. Its skip log also says "enter-the-battlefield ability" for every ability.

**Why it matters.** A player is asked to choose for an ability that can't go on the stack, and the AI spends a decision on it.

**Proposed direction.** Before the first prompt, check that every required group has a legal target (the same check the walk
does per group); if one has none, remove the ability without prompting. Word the log for any triggered ability.

**Prompt to start it:**

```
Do refactors-to-do.md entry 63: in ETBTokenTargetService.processNextETBTokenMultiTargetTrigger, check every required target
group for a legal target before prompting for the first; remove the ability (CR 603.3d, verify with get_rule) without any prompt
when one has none, and fix the "enter-the-battlefield ability" wording of its skip log. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first. Add a test to EarthRumbleTest (no opposing creature: no prompt at all) and FavoredEnemyTest.
Run only the touched test classes by FQCN. Don't commit.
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
