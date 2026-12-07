# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 17. Waiting on the owner (effect cleanup)

**Status:** open · **Found:** 2026-11-26, closing the effect cleanup (step 11)

The effect cleanup's plan and queues were deleted when it closed (2026-11-26). Their last versions:
`git show 3b0d60d42d4:effect-cleanup-refactor.md` (plan, Standing knowledge, the owner's decisions, step 10's Findings) and
`git show 3b0d60d42d4:effect-cleanup-queues.md` (fold queue, defect queue). What the cleanup built for card and engine authors is in
`agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict and
`python3 -I scripts/effect-inventory.py` the inventory.

50 items: every open question of the owner's and every orchestrator decision logged for the owner to review (the date is
the run's). An answer that changes play becomes a new entry here (template at the bottom); one that confirms a decision just removes
its line.

The full text of each item is in the cleanup plan's last version, `git show 3b0d60d42d4:effect-cleanup-refactor.md`: the open
questions under "The owner's open questions", the decisions under "The owner's decisions" (grep the run name), the T1 question in
"Step 10, run T1"; the defect lines in `git show 3b0d60d42d4:effect-cleanup-queues.md`.

#### Open questions

- 2026-11-25, face-down board views (`missing-features-to-do.md` entry 81): a player can't tell their own face-down permanents apart on the board or in id-only prompts; needs a per-viewer permanent view and client work.
- 2026-11-25, "if you do" after a replaced draw (defect run D14, line 17): a draw replaced by drawing more (Alhammarret's Archive) records no cards, so `HappenedThisWay.drew()` and `AmountThisWay(DRAW)` read nothing; `EachOpponentDrawsCardEffect` waited for it (folded onto `DrawCardEffect` in entry 16 S6). Answered by rulings in DR-1 (2026-11-27): The Royal Scions ("If replacement effects cause you to draw five or more cards ... still triggers") and Ancient Excavation ("The number of cards that you actually drew") count a replacement's draws, so the DRAW step and `CardsDrawnThisResolution` now record them; Pact Weapon's ruling keeps "that card" for a draw no replacement changed. Nothing left to decide unless the owner disagrees.
- 2026-11-27, TK-1 (entry 18, lines S16 and L5): Asinine Antics and Twisted Sewer-Witch create one Role "attached to" each creature; when a replacement creates fewer Roles than creatures (the caster's Halving Season), which creatures get them? The engine spreads the Roles over the creatures in battlefield order (`AttachCreatedTokensToHostsEffectHandler`: Role i goes to creature i × creatures / Roles); neither CR 616.1 nor the Asinine Antics rulings say whether the creating player chooses.
- 2026-11-27, DR-1 (entry 18, line E6): "draw N cards, then discard one of them" (Casting of Bones, Krovikan Sorcerer, Soldevi Sage: `DiscardEffect`'s `onlyCardsDrawnThisResolution`) and `MayCastAnySpellFromHandWithoutPayingManaCostEffect.drawnCardsOnly` now offer every card the instruction drew, a replacement's draws included (a doubled draw used to offer none). That follows the count rulings (The Royal Scions, Ancient Excavation) and CR 614.6; only the singular "that card" readers (Pact Weapon, Jace, Mirror Mage) leave a replaced draw out (Pact Weapon's ruling). Is "them" right that way?
- 2026-11-27, PL-1 (entry 18, line S5): Gilded Ambusher "deals damage to them equal to the total mana value of the cards exiled
  this way": each opponent is dealt the total of their own two exiled cards (as now), or every opponent the total of all the cards
  exiled for every opponent? There is no ruling; the two readings differ only with two or more opponents.
- 2026-11-28, MC-2g (N93 in `git show 283841a860d:rules-fixes.md`): a masked creature (Illusionary Mask) that bites or fights
  is turned face up before it deals the damage (its Oracle text: "instead it's turned face up and ... deals damage"), but the
  amount is the power read as the effect began, the face-down 2/2's (a fight reads both powers before either deals damage).
  Should "damage equal to its power" be its face-up power instead? Neither the card's rulings nor CR 614 says whether the
  replacement changes an amount already fixed.
- 2026-11-28, O60 (entry 18): is mana an opponent contributes to a join forces spell or to Mana-Charged Dragon
  ("each player may pay any amount of mana": Minds Aglow, Shared Trauma, Collective Voyage, Alliance of Arms;
  `EachPlayerPaysAnyManaEffectHandler`) a tax for Tax Taker? Its reminder text counts each time "a spell you control or an
  ability of a permanent you control causes an opponent to pay extra mana". Today it isn't: the payment raises no tax-paid
  event. Reflect's payment (Mirrored Lotus) is, as rules-fixes run PY-1 decided.

#### Orchestrator decisions for the owner to review

- 2026-11-25, U3c Q1: the four "counter it" punisher cards (Brain Gorgers, Dash Hopes, Phantasmagorian, Temporal Extortion) use the plain loop, paid as each player chooses and countered after the last answer (CR 603.3).
- 2026-11-25, U3c Q3: Development's draw is the new `SourceControllerDrawsCost`.
- 2026-11-25, U3c Q4: the hard AI subtracts an estimate of a non-mana ransom and never pays life or damage at or above its life total.
- 2026-11-25, U3c Q5: the sacrifice-candidate guards (Sigarda, "can't be sacrificed", The Master's tokens) fixed in U3c, U2's ward included.
- 2026-11-25, U3b Q3: Spelltithe Enforcer asks only the opponent who cast the spell ("that player").
- 2026-11-25, U3b Q1, Q2, Q6, Q7: the per-payer branch and the Lurking Spinecrawler, Read the Runes and The Dalek Emperor fixes in U3b2; Decoy Gambit in U6; the `XOrY…Cost` fold in U7.
- 2026-11-26, U4 Q1: U4 split into U4a to U4d, the record and its handlers deleted at the end of U4d.
- 2026-11-26, U4 Q2: mandatory "do X. If you can't, Y" forms are steps plus a conditional, not `UnlessPaysEffect` (CR 118.12).
- 2026-11-26, U4 Q3: "that player" with no "target" (Tomb Blade, Pillar Tombs of Aku) is the event's player, not a declared target (CR 115.1).
- 2026-11-26, U4 Q4: Satya pays the token's mana value read as the delayed ability resolves, last-known once the token left (CR 608.2h), the payer still asked.
- 2026-11-26, U4 Q5: Fraying Line's exile is one event (CR 608.2c, 603.10a).
- 2026-11-26, U4 Q6: the hard AI keeps scoring a source-sacrifice branch as nothing (parity; a defect line asks for the source's value).
- 2026-11-26, U4 Q7: Balduvian Fallen moved in U4d; Flash in U4b, reduced by the full {2}.
- 2026-11-26, U4 Q8: "any player may pay" asks every player even after one paid (Icy Prison, Nakaya Shade, Rhystic Circle, Rhystic Shield; CR 101.4), an upkeep mana payer with no mana source isn't asked.
- 2026-11-26, U7 Q1, Q2: the client is unchanged: free-cast options keep today's order (discard first for Bone Shards, Demand Answers, Minion Missile) and "P pays {m} for C." stays where it is logged.
- 2026-11-26, U7 Q4: the mana alternative of an any-of cast cost is paid with the total cost (CR 601.2f).
- 2026-11-26, U7 Q6: the any-of chooser after targets is a defect line.
- 2026-11-26, U7 Q7: U7 split into U7a, U7b, U7c; the engine's free-cast chooser and the exile and library-top request fields in scope.
- 2026-11-26, Boost Q1: the survivor is `BoostEffect` (handler `BoostEffectHandler`), every call site on factories.
- 2026-11-26, Boost Q2: an explicit `AmountsRead {SOURCE, BOOSTED}` set by the factory.
- 2026-11-26, Boost Q3: a target or set boost refreshes the boosted creature's waiting abilities' snapshots too (CR 608.2h).
- 2026-11-26, Boost Q4: today's log lines kept.
- 2026-11-26, Boost Q5: `CreatureBoostEffect.targetedBoost` by `declaresTarget()`, AI only.
- 2026-11-26, Boost Q6 to Q8: parity, one defect line each.
- 2026-11-26, Boost Q9: split into B1 and B2.
- 2026-11-26, Damage P to R Q1: the player kinds leave `subject` null, so a misuse fails loudly.
- 2026-11-26, Damage P to R Q2: Curse of Thirst is `eachEvaluatedFor(PermanentCount(...), triggeringPlayer())`, pinned first.
- 2026-11-26, Damage P to R Q3: the player handler's prevention checks moved into the pools in defect run D26, failing-first (CR 616.1).
- 2026-11-26, Damage P to R Q4: Typhoon's record absorbed in P.
- 2026-11-26, Damage P to R Q5: the excess redirect waited for R (done in run X).
- 2026-11-26, Damage P to R Q6: Aegis of Honor's redirect before the player pool was a defect line (fixed in D26); the one-damage-event-per-effect rule is cited by no CR number.
- 2026-11-26, rest of step 10 Q1: run S's survivor is `CantAttackOrBlockUnlessEffect` with `attack` / `block` / `attackOrBlock`.
- 2026-11-26, rest of step 10 Q2: run D fixes every player's amount before anyone draws (CR 608.2h).
- 2026-11-26, rest of step 10 Q3: run D's AI own-draw rule (only the controller's draw is its card advantage).
- 2026-11-26, rest of step 10 Q4: R2's "this card" is `sourceObjectCard()` (the owner's "it" decision).
- 2026-11-26, rest of step 10 Q5: run T checked Esix's and Mirrormind Crown's rulings and kept the open case (the T1 question above).
- 2026-11-26, rest of step 10 Q6: `MakeAllCreaturesUnblockableEffect` stays out (CR 611.2c, Venser's ruling); `ExileCardsEffect.eventValueFilter` stays; the survivor's log line wins.
- 2026-11-26, gated runs Q2 (U8): an X chosen while paying is made the entry's X (CR 107.3f).
- 2026-11-26, gated runs Q3 (U8): X = 0 declines, as before (no card observes the CR 118.12 difference).
- 2026-11-26, gated runs Q4 (U8): the strict question rule for "pay X" (asked unless the payer certainly can't pay X = 1); a rare extra prompt.
- 2026-11-26, gated runs Q5 (R2): Bogardan Phoenix's counter is put after it enters (its Oracle), not "enters with".
- 2026-11-26, gated runs Q6: the only player-facing changes beyond the rules are the survivors' log lines and U8's prompt text ("Pay {X}{R}?").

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

**Status:** open · **Found:** 2026-11-30, doing entry 36

**Problem.** Some as-enters choices are still asked after the permanent is on the battlefield and put their counters
there, apart from the placement's one entry event: `ChooseCounterTypeOnEnterEffect` (escape's "with your choice of"
counters; `AsEntersInteractionService` → `applyAsEntersChosenCounterType`, one placement per counter), tribute
(`TributeHandler`), `MayReturnPermanentToHandAndEnterWithCountersEffect` and the subtype-dependent counters of
`BattlefieldPlacementService.applyDeferredEnterWithCounters`.

**Why it matters.** Each is its own counter event, so Hardened Scales adds again and another source's entry counter
(Grumgully, the Generous) is a separate event; the choice is also made after the permanent entered rather than before
(CR 614.12a).

**Proposed direction.** Ask them in `PreEntryChoiceSupport` before the permanent enters, as entry 36 did for devour and
the graveyard exiles (`ChoiceContext.AsEntersCounterTypeChoice.beforeEntry` already instructs the entering permanent),
and instruct the counters with `Permanent.enterWithCounters`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 39: ask the remaining post-entry counter choices (ChooseCounterTypeOnEnterEffect, tribute,
MayReturnPermanentToHandAndEnterWithCountersEffect, subtype-dependent entry counters) before the permanent enters via
PreEntryChoiceSupport and instruct their counters. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
agent-docs/architecture/entry.md. Start with failing Hardened Scales + Grumgully, the Generous card tests for a tribute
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
- `PackHuntEffectHandler` (Master of the Wild Hunt, "divided as its controller chooses among"): the `tappedHunters.size() == 1`
  shortcut counts unfiltered.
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
Do refactors-to-do.md entry 41: make the remaining cost validators, playable hints, convoke, Pack Hunt, Tariff and the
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

**Status:** open, blocked on missing-features-to-do.md entry 103 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

Entries 47 to 55 are what was left of entry 16 at step C124 (its last version: `git show 63bad900f3f:refactors-to-do.md`; what
the effect cleanup built is in `agent-docs/architecture/effect-building-blocks.md`). Each line is a record whose latest verdict in
`scripts/effect-audit-ledger.csv` is `blocked-*`; read its full note there before starting it. A fold rewrites the cards, deletes
the record and its handler, adds a ledger row (step name `entry <N> <run>`), updates agent-docs and lowers
`EffectCountRatchetTest`'s baselines. The owner decided (2026-12-05) that one-card records fold too, onto a general option named
in rules terms, never one named after the card. Multiplayer-only cases go to `required-by-multiplayer.md`.

**Problem.** 15 records run "each player chooses, then all act" (CR 101.4) or a per-player sequence in their own handler, because
the shared choice steps ask one question of every player and no step repeats a sequence per player (missing-features entry 103):

- `EachOpponentChoosesCreatureCreateTokenCopyWithTotalPowerToughnessEffect` (Benthic Anomaly): `oneForEach(eachOpponent(), ...)`
  fits the choice; left: a total power / toughness over the chosen set (`AmountThisWay` POWER / TOUGHNESS read only card steps and
  removals), a copy over `thisWay(CHOOSE_APART)` that is a colorless Eldrazi creature (`CreateTokenCopyOfTargetPermanentEffect`
  has no colorless override, keeps noncreature subtypes, and keeps devoid and colour-defining statics), and a second choice of
  "one of those creatures".
- `EachPlayerChoosesCreaturePutsVowCounterThenSacrificesRestEffect` (Promise of Loyalty): the choice, counters and sacrifice fit
  (C12); left: a lasting grant over `thisWay(CHOOSE)` that ends when the vow counters are gone and whose "you" is the spell's
  controller (`ApplyRuleToPermanentEffect` refuses a set; no `Duration` ends "for as long as it has a [kind] counter on it").
  Fold with it the four handlers that float `CreaturesCantAttackControllerUnlessPredicateEffect` by hand (Illusionist's Gambit, the
  d20 restriction, the counters-and-restrict choice, the until-next-turn record).
- `EachPlayerChoosesOneOrTwoCreaturesCreatesTokenCopyEffect` (Human-Time Lord Meta-Crisis): each chooser's copy is
  `forController(itsChooser())` (C48); left: the order of one player's picks and counters on "the token they created".
- `EachPlayerExilesPermanentsOrCardsFromHandEffect` (Nicol Bolas, Dragon-God; Descent into Madness): no choice step spans
  permanents and hand cards, and no exile step takes both at once.
- `EachPlayerMayPutCountersOnCreatureAndRestrictAttacksEffect` (Orzhov Advokist, Agitator Ant): the choice and counters fit
  (`eachChoosesOne(...).eachMayChooseNone()` + `PutCountersEffect(...).placedByEachController()`, Agitator Ant's goad over
  `thisWay(PUT_COUNTERS)`); left: Advokist's "creatures that player controls can't attack you" bound per player who put counters.
  Defect meanwhile: the handler puts each player's counters before the next player chooses.
- `EachPlayerNameCardRevealTopEffect` (Conundrum Sphinx): each player names, then reveals; a revealed card is compared with its
  own player's name, a miss goes to the bottom (`ChooseCardNameAtResolutionEffect` is one choice of the controller's).
- `EachPlayerPaysAnyLifeForTokensEffect` (Plague of Vermin): rounds of payments until nobody pays, then each gets tokens.
- `EachPlayerReturnsCreaturesOfChosenTypeFromGraveyardToHandEffect` (Grave Sifter): each player's type and then cards before the
  next player chooses, then all return together. Defect meanwhile: the handler asks every type first.
- `ExplosionOfRichesEffect`: the draws fit (`DrawCardEffect(1)` + `EachPlayerMayEffect` over `eachOpponent()`); left: one
  reflexive ability per card drawn this way, each with an opponent chosen at random, and a DRAW count that isn't stale when no
  opponent draws.
- `MakeAnExampleEffect`: each opponent separates their creatures (APNAP), then you choose every pile, then one sacrifice;
  `SeparateIntoPilesEffect.permanents` takes one group at a time.
- `ShuffleTargetPermanentsThenEachControllerMayCastEffect` (Guff Rewrites History): each player who controlled a shuffled
  permanent may cast the nonland card they exiled for free (`CastCardEffect.castBy(players)` offers only the first player).
- `EachPlayerShufflesOwnedCreaturesIntoLibraryThenRevealsCreatureEffect` (Collision of Realms): a shuffle step over
  `ownedBy(eachPlayer(), creature)` that records nontokens per player, then a per-player reveal-until and one put.
- `NihiloorEnterEffect` (Nihiloor; its engine-built `NihiloorTapAndStealEffect` goes with it): for each opponent, tap up to one
  creature and make one reflexive ability per creature tapped, naming that opponent.
- `ProtectionRacketEffect`: for each opponent in turn order, reveal, that opponent may pay life, exile or into your hand (the
  one-opponent pass composes; folding without the repeat would lose the multiplayer turn order).
- `ReturnTargetCreaturesUnlessControllersDrawEffect` (Decoy Gambit): `eachChoosesWhichToPayFor` takes only a mana or life ransom;
  left: target objects, one draw per payer who chose it, every draw before the returns (its ruling), and whether an opponent may
  choose "you draw" when you can't draw.

**Why it matters.** 15 handlers each keep their own APNAP loop, and two of them get the order wrong (Advokist, Grave Sifter).

**Proposed direction.** Build missing-features entry 103, then fold these onto it with the choice steps, `thisWay(CHOOSE)` and the
per-run player binding.

**Prompt to start it:**

```
Do refactors-to-do.md entry 47 now that missing-features-to-do.md entry 103 has landed: fold its records onto the per-player
step repeat and the existing choice steps. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 48. Fold the resolution-cast and cast-cost records once the casting path takes them

**Status:** open, blocked on missing-features-to-do.md entry 104 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 10 records cast at resolution, or carry a cost choice, in ways the casting path can't express yet
(missing-features entry 104):

- `RevealTopCardMayCastForManaOrPutLandOntoBattlefieldEffect` (Jadzi) and its engine-built paid-cast continuation
  `CastTopCardFromLibraryForManaEffect`: a {1} alternative-cost library cast (`CastCardEffect` casts library cards only for free);
  the land half is `PutCardsOntoBattlefieldEffect` over `revealedThisWay(land)` (not a land play, its ruling). Defect meanwhile:
  the cast charges no cost increases.
- `SharedColorDiscardAlternativeCostEffect` (Dream Halls): a non-mana alternative cost whose discard choice the cast request
  carries.
- `WebSlingingEffect` (Amazing Spider-Man): a web-slinging grant to each legendary coloured spell (CR 702.188a), a cast that is a
  web-slinging cast (Scarlet Spider reads it).
- `EmblemGrantsFlashbackEffect` (Jaya's emblem): `CastSpellsFromGraveyardEffect(instant or sorcery)` with an exile-instead option,
  once emblem graveyard permissions are read.
- `CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect` (Invoke Calamity; its engine-built router
  `CastInvokeCalamityChosenSpellEffect` goes with it): two free casts from a hand and a graveyard under one total cap.
- `RevealCardsChooseOneToCastEffect` (Extract Brain): the target chooses which cards you look at, then you cast one free.
- `GrantOffspringToWhiteCreatureCardInHandEffect` (Cottontail Caretaker): a perpetual offspring grant over `cardsThisWay(CHOOSE)`,
  once the cast path reads a perpetually granted additional cost.
- `CopyDrawnInstantOrSorceryAndMayCastCopyEffect` (God-Eternal Kefnet): the copy is created in and cast from the hand with {2} less.
- `CopyEnchantedInstantAndMayCastCopyEffect` (Spellweaver Volute): a card subject for the graveyard card the Aura enchants, as the
  Aura last existed, and a copy created in and cast from the graveyard.

**Why it matters.** Jadzi's cast skips cost increases today; the rest copy casting rules the shared cast steps already have.

**Proposed direction.** Build each part of missing-features entry 104, then fold these onto `CastCardEffect`,
`CastCardsWithoutPayingManaCostEffect`, `CastSpellsFromGraveyardEffect` and `CopyImprintedCardAndMayCastCopyEffect` options.

**Prompt to start it:**

```
Do refactors-to-do.md entry 48 for the records whose casting part (missing-features-to-do.md entry 104) has landed: fold them
onto the shared cast steps. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 49. Fold the as-enters and static records once they have shared homes

**Status:** open, blocked on missing-features-to-do.md entry 105 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 12 records are as-enters replacements or statics that no shared record expresses (missing-features entry 105):

- `ChoosePlayerOnEnterEffect` and `ChooseOpponentOnEnterEffect`: two as-enters player choices read by different paths (the
  opponent one by four: a sole opponent's auto-choice, its recorded chooser, the put-onto-battlefield support, cleanup hand size).
- `MayHaveThisLandEnterTappedForRadCountersEffect` (Mariposa Military Base): "you may have it enter tapped; if you do, [effect]".
- `MayReturnPermanentToHandAndEnterWithCountersEffect` (Rescuer Sphinx): asked after entry today; also waits for entry 39.
- `EnchantedCreatureIsCopyOfChosenCreatureEffect` and `ChooseCreatureOnEnterEffect` (Metamorphic Alteration): a static Aura copy
  kept by `AuraCopyService`, and its as-enters choice.
- `PreventAllDamageToAttachedCreatureEffect` (Caduceus): the equipped creature's quoted prevention ability, ended by ability loss.
- `EnchantedPlayerCantActivateNonManaNonLoyaltyAbilitiesEffect` (Overwhelming Splendor): a static player restriction over
  `enchantedPlayer()` that excepts loyalty abilities (`PlayerRestriction.Kind.ACTIVATE_NON_MANA_ABILITIES` includes them).
- `AllowPlayFromAnyLibraryTopEffect` (a plane, each player) and `GrantControllerLibraryTopPermissionForTargetPlayerUntilEndOfTurnEffect`
  (a floated target player, plus "spend mana as though it were mana of any color"): a library-owner option on
  `AllowCastFromTopOfLibraryEffect` / `PlayLandsFromTopOfLibraryEffect`.
- `AnimateControlledEnchantmentsEffect` (Starfield of Nyx): a count-gated layer 4 + 7b animation.
- `ProtectionFromNonSubtypeCreaturesEffect` (Harbinger of Spring, Spare from Evil): protection that covers creature spells too.

**Why it matters.** Each is a reader path of its own in the as-enters services, the layer system or `GameQueryService`.

**Proposed direction.** Build each home of missing-features entry 105, then fold these onto it.

**Prompt to start it:**

```
Do refactors-to-do.md entry 49 for the records whose home (missing-features-to-do.md entry 105) has landed: fold them onto it.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/effect-building-blocks.md first; read each record and its
readers to the end and its ledger note in scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with
get_rulings, verify CR numbers with get_rule. Rewrite the cards, delete the records and their readers, add a ledger row per class,
update agent-docs, lower EffectCountRatchetTest. Run the test classes of every card that used a deleted class
(python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 50. Fold the departed-object records once steps loop over them

**Status:** open, blocked on missing-features-to-do.md entry 106 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 8 records read objects that left, as they last existed, in ways no subject or step does yet (missing-features
entry 106):

- `DestroyAllPermanentsEffect`, `DamageEachDestroyedPermanentControllerUnlessPaysEffect` and the engine-built
  `EachPlayerTakesDamageUnlessPaysEffect` (Stench of Evil): destroy, ask about each destroyed land, sum the unpaid per player.
- `ReturnSourceCardFromGraveyardToBattlefieldEffect`: Bail Out's returned permanent as the dealer, falling back to the creature
  as it last existed; Runeblade Raiser's perpetual loss of a printed triggered ability (no verb removes a printed one;
  `RemovePerpetualTriggeredAbilityEffect` removes grants). Fold onto `PutCardsOntoBattlefieldEffect(sourceObjectCard())`.
- `DestroyTargetNonblackCreatureAndGainControlOfAttachedEquipmentEffect` (Murderous Spoils): the Equipment that was attached.
- `ExileTargetCreatureCardFromGraveyardDealPowerDamageToSourceEffect` (Selfless Exorcist): the exiled card as the damage source.
- `ManaEchoesEffect`: `AwardManaEffect(COLORLESS, PermanentSubjectCount(...))` fits once the triggering creature's last-known card
  is in `FilterContext`.
- `BecomeTargetPermanentCopyOfTriggeringSpellUntilEndOfTurnEffect` (The Myriad Pools): `BecomeCopyOfSubjectEffect.of(cardsOf(
  triggeringSpell())).by(target())` once the spell's last-known copiable values are readable.

**Why it matters.** Each handler keeps its own last-known snapshot logic beside the shared one.

**Proposed direction.** Build missing-features entry 106, then fold these onto the shared verbs and subjects.

**Prompt to start it:**

```
Do refactors-to-do.md entry 50 for the records whose part (missing-features-to-do.md entry 106) has landed: fold them onto the
shared verbs and subjects. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 51. Fold the damage doubler, redirect, trigger and division records once they take scopes

**Status:** open, blocked on missing-features-to-do.md entry 107 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 7 records (missing-features entry 107):

- `DoubleCombatDamageToCreaturesThisTurnEffect` (Blind Fury), `DoubleDamageFromTargetPermanentThisTurnEffect` (Overblaze) and
  `MultiplyCombatDamageFromTargetCreatureToOpponentsUntilNextTurnEffect`: floating doublers read only by their own
  `GameQueryService` method. The last one's team-game case is required-by-multiplayer.md entry 17.
- `RedirectChosenColorSpellDamageToControllerEffect` (Harsh Judgment): `SourceKeyedRedirectShield.spellFilter` with
  `CardAllOfPredicate(instantOrSorcery(), CardHasSourceChosenColorPredicate)`, once a static ability can hold it.
- `DealDamageToDamageSourceCreatureOrSpellControllerEffect` (Tephraderm): two `dealtDamage()` triggers, once a non-delayed damage
  trigger takes a source filter with a spell form.
- `SacrificeArtifactThenDealDividedDamageEffect` (Kuldotha Flamefiend): a `DealDividedDamageEffect` behind the sacrifice, once
  the division is announced through nested steps.
- `PackHuntEffect` (Master of the Wild Hunt): the TAP step exists; left: the divided damage back.

**Why it matters.** Each doubler and redirect is a `GameQueryService` case of its own.

**Proposed direction.** Build missing-features entry 107, then fold these onto the shared doubler, redirect, trigger and damage
steps.

**Prompt to start it:**

```
Do refactors-to-do.md entry 51 for the records whose part (missing-features-to-do.md entry 107) has landed: fold them onto the
shared damage pieces. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/effect-building-blocks.md first;
read each record and handler to the end and its ledger note in scripts/effect-audit-ledger.csv. Check Oracle text with get_card
and rulings with get_rulings, verify CR numbers with get_rule. Rewrite the cards, delete the records and handlers, add a ledger
row per class, update agent-docs, lower EffectCountRatchetTest. Run the test classes of every card that used a deleted class
(python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 52. Fold the mana-ability records once mana abilities run steps

**Status:** open, blocked on missing-features-to-do.md entry 108 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 4 records (missing-features entry 108):

- `RevealAnyNumberOfCardsFromHandEffect` (Metalworker, Sacellum Godspeaker; no handler): a reveal step and
  `AmountThisWay(REVEAL)` inside the mana ability.
- `BoostSelfOrPutCounterIfExactlyThreeColorsEffect` (Paragon of Modernity): `ConditionalReplacementEffect` with an
  activation-colours amount and an amount comparison.
- `AwardManaOfColorsInGraveyardEffect` (Corrupted Grafstone) and `AwardManaOfSourceCardColorsEffect` (Wrath of Sod's manabond):
  `AwardAnyColorManaEffect` values the potential-mana model can see (the survivor's land-replacement amount must also honour
  CR 106.5: no colour, no mana).

**Why it matters.** Each keeps its own mana estimate beside the shared one.

**Proposed direction.** Build missing-features entry 108, then fold these.

**Prompt to start it:**

```
Do refactors-to-do.md entry 52 now that missing-features-to-do.md entry 108 has landed: fold its records onto mana-ability steps
and AwardAnyColorManaEffect. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/effect-building-blocks.md
first; read each record and handler to the end and its ledger note in scripts/effect-audit-ledger.csv. Check Oracle text with
get_card and rulings with get_rulings, verify CR numbers with get_rule. Rewrite the cards, delete the records and handlers, add a
ledger row per class, update agent-docs, lower EffectCountRatchetTest. Run the test classes of every card that used a deleted
class (python3 -I scripts/effect-inventory.py --tests-for). Don't commit.
```

## 53. Fold the delayed-ability and draw-replacement records once their steps exist

**Status:** open, blocked on missing-features-to-do.md entry 109 · **Found:** 2026-12-07, moved from entry 16 (effect cleanup leftovers)

How to fold, and where the history is: entry 47's opening paragraph.

**Problem.** 6 records (missing-features entry 109):

- `CreateTokenAndLinkToSourceEffect` (Stangg, Tetravus, Splintering Wind, Mysterio, Mechtitan Core): `CreateTokenEffect` + a link
  step over `createdThisResolution()` + per-token `RegisterDelayedEventTriggerEffect` abouts.
- `PutCommanderFromCommandZoneOntoBattlefieldEffect` (Hellkite Courser; the choice is `PendingInteraction.CommanderBattlefieldChoice`,
  the return the engine-built `RETURN_TO_COMMAND_ZONE_AT_END_STEP` action).
- `PutLesserManaValueCreatureFromHandOrCommandZoneAndReturnAuraEffect` (Next of Kin).
- `RegisterDrawCardsAtNextUpkeepEffect` (Lodestone Bauble; the other 57 cards are `atNextTurnsUpkeep` + `ofThatPlayer`).
- `SharedFateDrawReplacementEffect` and `UnpredictableCycloneDrawReplacementEffect`: `DrawReplacementEffect` with the payload
  steps of missing-features entry 109, no longer run inline by `DrawService`.

Also stale here: `PendingExileReturn`'s counter, haste, additional-card and attach-to-primary fields have had no producer since
C42 to C45 but are still read in `PermanentRemovalService`; delete them and their reads.

**Why it matters.** Each is a path of its own in `StepTriggerService`, the commander zone or `DrawService`.

**Proposed direction.** Build missing-features entry 109, then fold these onto `RegisterDelayedStepTriggerEffect` /
`RegisterDelayedEventTriggerEffect` abouts and `DrawReplacementEffect`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 53 for the records whose part (missing-features-to-do.md entry 109) has landed: fold them onto the
delayed-ability abouts and DrawReplacementEffect. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md
and agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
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
