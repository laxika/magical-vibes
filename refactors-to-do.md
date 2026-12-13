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

## 38. A resolving permanent spell whose entry pauses skips its after-entry bookkeeping

**Status:** open · **Found:** 2026-11-30, doing entry 36 (devour and the as-enters sacrifices asked before entry)

**Problem.** `StackResolutionService` puts a resolving permanent spell onto the battlefield and then, only if the
permanent is already there (`findPermanentById(...) == null` returns early), does the rest of its entry: the
non-owner control tracking (`keepWithNonOwnerController`), suspend haste, dash's return, escape's exiled-card link,
sneak attack state, warp's exile, beheld returns, the evoke / prowl / madness / spectacle flags, the "enters the
battlefield" log, the carried sacrificed card and gift on its entry triggers. An entry paused by a choice made before
it enters (CR 614.12a: riot, unleash, amplify, as-enters discards, life loss, positioning, and now devour, the
as-enters sacrifices, counter removals and graveyard/exile moves in `PreEntryChoiceSupport`) resumes through
`place` + `handleCreatureEnteredBattlefield` and never runs those steps.

**Why it matters.** A riot or devour creature cast with dash isn't returned at end of turn; an evoked or
escaped one loses its flag; casting an opponent's devour creature doesn't track it as stolen; the resolution logs no
entry.

**Proposed direction.** Move the after-entry steps into one continuation keyed on the spell's `StackEntry` that the
placement runs when the request's `sourceStackEntry` permanent finishes entering (directly or after a pause), so every
resumption gets them once.

**Prompt to start it:**

```
Do refactors-to-do.md entry 38: run a resolving permanent spell's after-entry bookkeeping (StackResolutionService's
steps after putResolvedPermanentOntoBattlefield) also when its entry paused for a pre-entry choice and resumed. Read
AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md and casting-stack.md. Start with
failing card tests: a riot creature cast with dash returns to hand at end step, and a devour creature that devoured
logs its entry. Run only the touched test classes by FQCN. Don't commit.
```

---

## 39. Post-entry as-enters counter choices still put their counters as separate events

**Status:** open, Rescuer Sphinx's return landed 2026-12-12 (a static `UnlessPaysEffect` with an `EnterWithCountersEffect`
"if you do", asked by `PreEntryChoiceSupport`; ledger step `entry 49 9`) · **Found:** 2026-11-30, doing entry 36

**Problem.** Some as-enters choices are still asked after the permanent is on the battlefield and put their counters
there, apart from the placement's one entry event: `ChooseCounterTypeOnEnterEffect` (escape's "with your choice of"
counters; `AsEntersInteractionService` → `applyAsEntersChosenCounterType`, one placement per counter), tribute
(`TributeHandler`) and the subtype-dependent counters of `BattlefieldPlacementService.applyDeferredEnterWithCounters`.

**Why it matters.** Each is its own counter event, so Hardened Scales adds again and another source's entry counter
(Grumgully, the Generous) is a separate event; the choice is also made after the permanent entered rather than before
(CR 614.12a).

**Proposed direction.** Ask them in `PreEntryChoiceSupport` before the permanent enters, as entry 36 did for devour and
the graveyard exiles (`ChoiceContext.AsEntersCounterTypeChoice.beforeEntry` already instructs the entering permanent),
and instruct the counters with `Permanent.enterWithCounters`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 39: ask the remaining post-entry counter choices (ChooseCounterTypeOnEnterEffect, tribute,
subtype-dependent entry counters) before the permanent enters via PreEntryChoiceSupport and instruct their counters.
Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md. Start with failing Hardened Scales + Grumgully, the Generous card tests for a tribute
creature whose opponent pays tribute. Run only the touched test classes by FQCN. Don't commit.
```

---

## 40. A graveyard return's "put N counters on it" is put as an entry counter

**Status:** open · **Found:** 2026-11-30, doing entry 36 (graveyard return riders instructed before entry)

**Problem.** `ReturnCardFromGraveyardEffect` can't tell "returns with / enters with N counters" (an entry counter,
CR 614.1c, 122.6) from "Return it. Put N counters on it" (a separate event after the return). `GraveyardReturnSupport`
instructs the +1/+1 rider before entry (`instructReturnCounters`) for both, so Miraculous Recovery (VIS 13, "Put a
+1/+1 counter on it"), Defy Death (AVR 16), Fearsome Awakening (FRF 69), Kardur's Vicious Return chapter III
(KHM 217), Okiba Salvage (NEO 118, when its condition already holds) and Call a Surprise Witness (MKM 6, flying
counter) put their counters as part of the entry event. Soul Exchange's +2/+2 counter is already a separate event.

**Why it matters.** Miraculous Recovery returning a non-Human creature under Grumgully, the Generous and Hardened
Scales should give four counters (entry 1 + 1, then put 1 + 1); the engine gives three. Entry triggers also see the
counters too early.

**Proposed direction.** Split the "put" wording out of the record: the "put" cards resolve a `PutCountersEffect` on the
returned permanent as a step after the return (compose with `SequenceEffect`), and only "returns/enters with" riders stay
on `ReturnCardFromGraveyardEffect` and are instructed before entry.

**Prompt to start it:**

```
Do refactors-to-do.md entry 40: make the graveyard returns worded "Return ... Put N counters on it" put their counters
as a separate event after the return instead of instructing them as entry counters. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md. Check each card's Oracle text with the Scryfall
MCP. Start with a failing card test: Miraculous Recovery returning a non-Human creature under Grumgully, the Generous
and Hardened Scales gives four +1/+1 counters. Run only the touched test classes by FQCN. Don't commit.
```

---

## 41. A few cost validators and hints still count permanents that can't be chosen

**Status:** open · **Found:** 2026-11-30, entry 24's caller sweep

**Problem.** Entry 24 made the prompt callers, the activation cost handlers, the resolution cost payments and the shared
candidate helpers drop a permanent that can't be chosen (`GameQueryService.cantBeChosen` / `choosablePermanentIds`) before
they count, auto-pick or prompt. These still count it:
- `AdditionalSpellCostService`: the `BeholdAndExileCost` and `BeholdCost` cases of `satisfiableWithoutManaCost`, both
  `validateBeholdCost` methods, `validateTapAnyNumberOfPermanentsCost`, `validateSingleTapCost`, `validateTeamworkCost`.
- The waterbend "playable" hints: `GameActionAvailabilityService.canPayWaterbendCost`,
  `GameViewProjectionFactory.canPayWaterbendFromExile` (the cast itself now agrees with the cost).
- Convoke, ordinary and madness (`MayCastHandlerService` `madnessConvokeCandidates`): a lone Glimpse opens a
  decline-only prompt instead of the cannot-pay branch.
- `CreateTokenCopyOfTargetPermanentEffectHandler`, target subject: with no targets and the filtered group down to one, it
  falls back to `targetIds()`, not the group.
- Target choices: valid-target computation (`ValidTargetService`, `TargetLegalityService`, `TriggerTargetCollector`,
  `ExileCastTargetSupport`) doesn't ask `cantBeChosen`; several callers filter the result themselves.

**Why it matters.** Only Glimpse, the Unthinkable (a playtest card, with shroud) has the ability, so targets are moot and
the rest only shows with Glimpse paying one of these costs. The next permanent that can't be chosen would hit them.

**Proposed direction.** Filter at each helper, as entry 24 did for the cost handlers; for targets, one check next to shroud
in the shared target legality.

**Prompt to start it:**

```
Do refactors-to-do.md entry 41: make the remaining cost validators, playable hints, convoke, Tariff and the
token-copy target fallback drop permanents that can't be chosen (GameQueryService.cantBeChosen / choosablePermanentIds),
and decide whether target legality should ask it too. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Pin each with a
Glimpse, the Unthinkable (playtest) test in GlimpseTheUnthinkablePlaytestTest. Run only the touched test classes by FQCN.
Don't commit.
```

## 42. Linked abilities gained from another object read the gainer's own choices

**Status:** open · **Found:** 2026-11-30, refactors entry 20 (linked choices keyed by pair and copy scope)

**Problem.** `Permanent.getLinkedChoice` keys a choice by its `LinkedChoice` pair and `Card.copyScopeId`, which separates a
copy's abilities from the object's earlier ones (CR 707.7) but not abilities the object gained from another object. A gained
"the chosen creature" ability reads the gainer's own choice of that pair. Read from the code, not yet pinned by a test:
Scheming Fence that chose Dauntless Bodyguard gains "Sacrifice this: the chosen creature gains indestructible", and
`ActivatedAbilityExecutionService` bakes the Fence's own `CHOSEN_PERMANENT` (the Bodyguard) into it.

**Why it matters.** CR 607.5a: a gained ability whose linked ability wasn't gained with it, or for which no choice was made,
refers to an undefined choice and does nothing. CR 607.5: a pair gained by one effect is linked only to each other (Quicksilver
Elemental gaining Sisters of Stone Death's abilities). The gainers today use the `GainActivatedAbilitiesOf…` and
`GainActivatedAbilitiesOfExiledCardsEffect` (with `.andTriggered`) records (Scheming Fence, Myr Welder, Experiment Kraj, Mairsil, Dark
Impostor, …).

**Proposed direction.** Put the grant into the key: an ability gained from another object reads and records its choices under
the granting effect (its grant source and the object it was copied from) instead of the gainer's printed scope, so a lone
gained reader finds nothing (CR 607.5a) and a pair gained together finds only its own choice (CR 607.5).

**Prompt to start it:**

```
Do refactors-to-do.md entry 42: abilities an object gains from another object must not read the gainer's own linked
choices (CR 607.5, 607.5a). Read AGENTS.md, agent-docs/ARCHITECTURE.md and the "linked choice" rule in
agent-docs/architecture/effect-building-blocks.md first; verify CR numbers with get_rule. Start with a failing test (Scheming
Fence that chose Dauntless Bodyguard sacrifices itself with the gained ability: no creature gains indestructible), then
propose how a gained ability's choices are keyed and show me before changing the gainers. Run only the touched test classes
by FQCN. Don't commit.
```

---

## 43. Some alternative costs are still picked from the request's payment, not named

**Status:** open · **Found:** 2026-11-30, doing entry 37 (a hand cast names which of a card's alternative costs it pays)

**Problem.** A hand cast names one of the costs `GameQueryService.handAlternativeCosts` lists (printed, perpetual, the
prowl, blitz, evoke and freerunning a permanent grants). Every other alternative route is still inferred in
`SpellCastingService.playCardInternalImpl` from what the request carries, what the card has or what can be paid: bestow
(`usingBestowCost`), web-slinging, Dream Halls' shared-color discard, collect evidence, a granted warp, and a
permanent's "rather than pay the mana cost" (an ordinary cast falls back to it when the mana cost can't be paid; a
forced cast reaches it only for a card with no printed alternative cost, `choosingBattlefieldAlternativeCost`). A forced
cast that names nothing also still falls back by affordability (`chooseHandAlternativeCost`), for requests from tests
and the AI.

**Why it matters.** CR 601.2b and 118.9a: the player picks the one alternative cost. A card with a printed alternative
cost whose mana cost can be paid can't be cast through Fist of Suns' or Jodah's cost, and a card with both a listed cost
and one of these routes gets whichever the payload implies.

**Proposed direction.** List these routes in `handAlternativeCosts` too (each with its own id and the payment the client
collects), so the cast pays only the named one; then make the AI name its pick and drop the affordability fallback.

**Prompt to start it:**

```
Do refactors-to-do.md entry 43: add bestow, web-slinging, shared-color discard, collect evidence, granted warp and
battlefield "rather than pay the mana cost" routes to GameQueryService.handAlternativeCosts so a hand cast names them,
and drop the unnamed fallback in SpellCastingService.chooseHandAlternativeCost. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then casting-stack.md. Verify CR 601.2b and 118.9a with get_rule. Start with a failing
card test: a card with a printed alternative cost and an affordable mana cost cast through Fist of Suns'
{W}{U}{B}{R}{G}. Show me how each route's payment appears in AlternativeCostView before changing the client. Run only
the touched test classes by FQCN. Don't commit.
```

---

## 44. Non-mana alternative costs other than exiling from hand skip cost increases

**Status:** open · **Found:** 2026-12-01, fixing a fuzz failure (Pyrokinesis under Defense Grid on an opponent's turn)

**Problem.** `SpellCastingService` charges a spell's cost increases on an alternative cost without a mana part only when
that cost exiles cards from hand (`ExileCardsFromHandCastingCost`) or has no parts at all. Any other non-mana alternative
cost (return a permanent like Daze, Gush; sacrifice, tap, pay life, discard or reveal without exiling) returns early from
`computeAlternateCastingManaPayment` (`!altCast.costs().isEmpty()`), and the validation pass and
`CastingCostService.canPayAlternateHandCast` likewise check the increase only for the exile and empty-cost cases.

**Why it matters.** CR 118.9d and 601.2f: cost increases apply to whatever alternative cost is paid. Daze cast by
returning an Island under Thalia, Guardian of Thraben or on an opponent's turn under Defense Grid should cost {1} or {3}
more; today it costs nothing.

**Proposed direction.** Charge (and check) `getCastCostModifier` from the pool once for every alternative cost without a
`ManaCastingCost`, replacing the exile-only branches, so the validation pass, the payment and the playability query share
one rule.

**Prompt to start it:**

```
Do refactors-to-do.md entry 44: make every alternative cost without a mana part pay the spell's cost increases
(CR 118.9d, 601.2f — verify with get_rule) in SpellCastingService's alternate-cast validation and payment and in
CastingCostService.canPayAlternateHandCast. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then casting-stack.md.
Start with failing card tests: Daze cast by returning an Island on an opponent's turn under Defense Grid needs {3}.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 45. Out-of-battlefield characteristic grants miss text changes, noncreature subtypes and static-time colours

**Status:** open · **Found:** 2026-12-02, refactors entry 16 C3 (characteristic grants' reach past the battlefield)

**Problem.** Entry 16 C3 gave `GrantColor/CardType/Subtype/SupertypeEffect` a `CardSubject cards` scope, read one card at
a time by `GameQueryService.cardHasType`, `cardHasSupertype`, `cardHasSubtype` and `getEffectiveCardColors`. Three gaps
were left as they were:
- A text change on the source (Mind Bend on Celestial Dawn) changes its battlefield half only; the grant to cards
  outside the battlefield still reads the printed colour or type.
- `GameQueryService.getCardSubtypes` doesn't list a granted noncreature subtype (a Desert grant), although
  `cardHasSubtype` sees it.
- While static abilities are being evaluated, a battlefield card's colour falls back to its own colours instead of
  including the global colour grants.

**Why it matters.** Each gives a wrong answer for a card whose characteristics depend on these grants: a Mind Bent
Celestial Dawn still makes cards in hand white instead of the new colour; a subtype list shown or counted from
`getCardSubtypes` misses the Desert; a static that reads a permanent's colour during layer evaluation can miss a grant.

**Proposed direction.** Route the `cards` scope's grant through the source's text-changed values, make `getCardSubtypes`
use the same reader as `cardHasSubtype`, and give the static-time colour read the global grants in timestamp order.

**Prompt to start it:**

```
Do refactors-to-do.md entry 45: close the three gaps entry 16 C3 left in the out-of-battlefield characteristic grants
(text changes on the granting source, getCardSubtypes missing granted noncreature subtypes, static-time colour reads
missing global grants). Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the layer-system topic file. Verify
every CR number with get_rule before citing it. Start with failing card tests (Mind Bend on Celestial Dawn with a card
in hand; a Desert grant listed by getCardSubtypes). Run only the touched test classes by FQCN. Don't commit.
```

---

## 46. Rhystic Cave activated while paying a resolving spell's cost loses or re-asks that payment

**Status:** open · **Found:** 2026-12-04, refactors entry 16 R4 (audit of plain nested `resolveEffects` calls)

**Problem.** `ActivatedAbilityExecutionService` resolves a mana ability with `ChooseColorAtResolutionEffect` (Rhystic
Cave) through a plain `EffectResolutionService.resolveEffects`. Activated while a resolution is parked for a mana
payment (Force Spike's "unless its controller pays {1}", CR 605.3a), the cave's entry stops for its colour choice and
takes the parked Force Spike's place as `pendingEffectResolutionEntry`, so Force Spike stays on the stack. Switching to
`resolveNestedInCurrentResolution` keeps Force Spike parked behind the cave, but shows a second defect: only the cave's
first prompt nests under the payment prompt (`InteractionState.openNestedPromptWindow` is closed by then). Once the colour
is chosen, `InputCompletionService.resumeSuspendedInteraction` puts Force Spike's payment question back before the cave's
"unless any player pays {1}" questions, and that first answer is spent before the cave's mana exists. Force Spike asks again
after the cave finishes.

**Why it matters.** A mana ability resolves at once (CR 605.3b), so all of its own questions come before the player
answers the payment again. Today the payment is lost; with the nested call alone it is asked twice, out of order.

**Proposed direction.** Resolve the cave nested in the parked resolution, and let a nested resolution begun inside a
nested-prompt window keep the window open, or be resumed before the suspended interaction, until it finishes.

**Prompt to start it:**

```
Do refactors-to-do.md entry 46: make Rhystic Cave activated during a mid-resolution mana payment (Force Spike's
"unless pays {1}") finish all of its own prompts before the payment question returns, and keep the paying spell parked.
Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the resolution topic file. Verify every CR number with get_rule
before citing it. Start with a failing RhysticCaveTest case: Force Spike targets Llanowar Elves, player1 taps Rhystic
Cave at the payment prompt, chooses green, both players decline the cave's payment, player1 pays {1}; the stack must
then hold only Llanowar Elves. Run only the touched test classes by FQCN. Don't commit.
```

## 47. Fold the per-player records once a step sequence runs once per player

**Status:** open, each record blocked on the piece its line names (none is a to-do entry yet) · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

Entries 47, 54 and 55 are what is left of entry 16 at step C124 (its last version: `git show 63bad900f3f:refactors-to-do.md`; what
the effect cleanup built is in `agent-docs/architecture/effect-building-blocks.md`). Each line is a record whose latest verdict in
`scripts/effect-audit-ledger.csv` is `blocked-*`; read its full note there before starting it. A fold rewrites the cards, deletes
the record and its handler, adds a ledger row (step name `entry <N> <run>`), updates agent-docs and lowers
`EffectCountRatchetTest`'s baselines. The owner decided (2026-12-05) that one-card records fold too, onto a general option named
in rules terms, never one named after the card. Multiplayer-only cases go to `required-by-multiplayer.md`.

**Problem.** 5 records run "each player chooses, then all act" (CR 101.4) or a per-player sequence in their own handler. The step
repeat over players, `RepeatEffect.forEachPlayer`, landed on 2026-12-11 (Grave Sifter, Orzhov Advokist, Agitator Ant and
Protection Racket folded, ledger step `entry 47 1`), then one reflexive ability per permanent, `QueueReflexiveAbilityEffect.eachAbout`
with `ChoosePermanentsEffect.upToOneOfThemForEach` (Nihiloor and Explosion of Riches folded, ledger step `entry 47 2`), then a
repeat until no one does it, `RepeatEffect.untilNoOne` (Plague of Vermin folded, ledger step `entry 47 3`), then a name chosen
by each player and kept by player, `ChooseCardNameAtResolutionEffect.by` with `CardHasNameChosenThisResolutionPredicate.byItsOwner`
(Conundrum Sphinx folded, ledger step `entry 47 4`), then piles every player separates before any is chosen,
`SeparateIntoPilesEffect.eachSeparatesTheirOwn` (Make an Example folded, ledger step `entry 47 5`), then a cast offered to each
player in turn, `forEachPlayer` over `CastCardEffect.castBy(triggeringPlayer())`, with a shuffle step that records its
permanents for `controllerOf(departedThisWay(SHUFFLE_INTO_LIBRARY))` (Guff Rewrites History folded, ledger step `entry 47 6`),
then each player's picks kept in the order made, `ChoosePermanentsEffect.eachChoosesBetween` read by `Subjects.nthChosenByEach(n)`
and `NthChosenPower(n)`, with `PutCountersEffect...placedByEachController().evaluatedForEach()` working the amount out for each
placer (Human-Time Lord Meta-Crisis folded, ledger step `entry 47 7`); each record below still needs the piece its line names:

- `EachOpponentChoosesCreatureCreateTokenCopyWithTotalPowerToughnessEffect` (Benthic Anomaly): `oneForEach(eachOpponent(), ...)`
  fits the choice; left: a total power / toughness over the chosen set (`AmountThisWay` POWER / TOUGHNESS read only card steps and
  removals), a copy over `thisWay(CHOOSE_APART)` that is a colorless Eldrazi creature (`CreateTokenCopyOfTargetPermanentEffect`
  has no colorless override, keeps noncreature subtypes, and keeps devoid and colour-defining statics), and a second choice of
  "one of those creatures".
- `EachPlayerChoosesCreaturePutsVowCounterThenSacrificesRestEffect` (Promise of Loyalty): the choice, counters and sacrifice fit
  (C12); left: a lasting grant over `thisWay(CHOOSE)` that ends when the vow counters are gone and whose "you" is the spell's
  controller (`ApplyRuleToPermanentEffect` refuses a set; no `Duration` ends "for as long as it has a [kind] counter on it").
  Fold with it the three handlers that float `CreaturesCantAttackControllerUnlessPredicateEffect` by hand (Illusionist's Gambit, the
  d20 restriction, the until-next-turn record).
- `EachPlayerExilesPermanentsOrCardsFromHandEffect` (Nicol Bolas, Dragon-God; Descent into Madness): no choice step spans
  permanents and hand cards, and no exile step takes both at once.
- `EachPlayerShufflesOwnedCreaturesIntoLibraryThenRevealsCreatureEffect` (Collision of Realms): a shuffle step over
  `ownedBy(eachPlayer(), creature)` (it records the permanents it shuffled since entry 47 6); left: the nontoken ones read per
  player, then a per-player reveal-until and one put.
- `ReturnTargetCreaturesUnlessControllersDrawEffect` (Decoy Gambit): `eachChoosesWhichToPayFor` takes only a mana or life ransom;
  left: target objects, one draw per payer who chose it, every draw before the returns (its ruling), and whether an opponent may
  choose "you draw" when you can't draw.

**Why it matters.** 7 handlers each keep their own APNAP loop.

**Proposed direction.** Build the piece each record's line names, then fold it onto that with the choice steps,
`thisWay(CHOOSE)` and `RepeatEffect.forEachPlayer` (that player `triggeringPlayer()` in their run).

**Prompt to start it:**

```
Do refactors-to-do.md entry 47: build the piece one record's line names, then fold that record onto it,
RepeatEffect.forEachPlayer and the existing choice steps. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 54. One-card effect records that each need a small general option

**Status:** open · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 21 records each wait for one part only their card needs; each line names it. Build it as a general option on a
shared verb, subject, predicate, amount or condition, then fold:

- Roalesk, Prime Specimen (`PayXManaConjureRandomCreatureWithManaValueAndCloakEffect`): a step that cloaks a card from a hand, a
  grant lasting `WHILE_FACE_DOWN`, and `UnlessPaysEffect.youMayPayX` (`ConjureCardsEffect.intoHand()` exists). Defect meanwhile:
  the handler puts the card straight onto the battlefield cloaked instead of conjuring it into the hand first.
- `ConjureCardOntoBattlefieldEffect` (engine-built option of `DraftFromSpellbookEffect`): `ConjureCardsEffect` with a
  drafted-not-conjured form (Brood Astronomer) and entering counters (Volatile Orbit's eight charge counters).
- `MayCastExiledCreatureCardsWithHatchingCountersEffect`: a card subject over face-down exiled cards judged by their face
  (`exiledCards(...)` judges a face-down card without characteristics, CR 406.3a).
- `AttachSourceAuraToRandomOpponentEffect` (Maddening Hex): a filter for the opponents the Aura could enchant, and a verb that
  attaches the source Aura to a player.
- `EarthbendTargetLandThenFightEffect` (Earth Rumble): two target groups, one optional, on an ability a resolution makes.
- `GrizzledHuntmasterEffect`: `IntuitionEffect` over a hand (an `andHand()` zone) and an amount of the exiled cards that came
  from the hand.
- `LandsOfChosenTypeBecomeChosenBasicTypeUntilEndOfTurnEffect` (Vision Charm): a land-type choice step (any land type) and a
  chosen-land-type predicate.
- `PutTargetExiledCardOwnedByDamagedPlayerOnBottomOfOwnersLibraryAndGainLifeEffect` (Time Reaper): a card-owner predicate on
  `targetExiledCard`.
- `PutTimeCountersOnTargetExiledCardWithSuspendEffect` (Soovril): a "put into exile from your graveyard this turn" predicate, and
  a choice among the exiled-card counter verbs.
- `SuspectChosenOtherCreatureEffect` (Frantic Scapegoat): `SuspectEffect` recording a step for "if you do" (`UnsuspectEffect`
  exists), and the choice among the triggering creatures inside the may.
- `GainControlOfTargetUntilRansomEffect` (Squidnapper): a granted activated ability that binds its granting player and source for
  `PayRansomEffect`.
- `ExileTargetCreatureCardFromGraveyardPutPowerCountersEffect` (Flesh // Blood): a target exile step bound to the fused mode's
  graveyard slot (`AmountThisWay.exiledPower()` exists).
- `ExileOpponentsGraveyardsAndCreateArtifactTokenCopyEffect` (Espers to Magicite): a card target filter that reads the made
  entry's carried `cardsThisWay(EXILE)` as its target is chosen (`TriggerTargetCollector` has no step results).
- `ChooseNameAndNumberRevealLibraryDamageEffect` (Mindblaze): a count-equals-the-chosen-number condition and a whole-library reveal.
- `ErestorOfTheCouncilEffect`: a player subject for "each opponent who voted for a choice you voted for" over the triggering vote.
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

How to fold, and where the history is: entry 47's opening paragraph.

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
