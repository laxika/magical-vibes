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

## 66. Derive "this turn" facts from a kept turn history instead of a field per fact

**Status:** open · **Found:** 2026-12-14, a code-size survey

**Problem.** `GameData` has 187 `…ThisTurn` fields. A typical one has a single writer (for example
`PermanentRemovalService` adding to `playersWhoSacrificedArtifactsThisTurn`), one or two readers (usually a branch in
`ConditionEvaluationService` or `AmountEvaluationService`), a `clear()` in `TurnProgressionService` (166 clears) and a copy
line in `simulationCopy`. Many also have a second `clear()` in `KarnRestartGameEffectHandler`, which has only 55, so most
per-turn facts aren't reset there; whether each missing one is a bug is unchecked. Several fields record the same
occurrence: `permanentsSacrificedThisTurn`, `sacrificedPermanentCountThisTurn`, `sacrificedPermanentSubtypeCountThisTurn`,
`playersWhoSacrificedPermanentsThisTurn` and `playersWhoSacrificedArtifactsThisTurn` are all one sacrifice. Meanwhile
`RulesEventLog` already emits typed events for these occurrences (`ZoneChangeEvent` with the last-known snapshot and cause,
`SpellEvent`, `CounterChangeEvent`, `AttackEvent`, `LifeEvent`, `LibraryEvent` and others), then drops them once the
trigger pipeline has taken them.

**Why it matters.** Each new "if you … this turn" card adds a field and five edits, and forgetting the reset, the Karn
restart or the simulation copy is a silent bug. The parallel fields can also disagree about one occurrence.

**Proposed direction.** Keep each turn's rules events in a `TurnHistory` (immutable events, appended as batches close,
cleared at the turn's start, shared rather than copied by `simulationCopy`). Replace the fields that are pure history with
queries over it (for example "players who sacrificed an artifact this turn" = zone-change events with cause sacrifice
whose last-known snapshot is an artifact, grouped by controller). Fields that are real state rather than history stay:
`oncePerTurn…PermissionsUsedThisTurn`, `additionalLandsThisTurn`, and any other permission or budget. Emit an event where
an occurrence (scry, surveil, investigate, venture, coin flip, library search) has none yet. Migrate cluster by cluster,
deleting each field's declaration, writer, clears and copy line.

**Prompt to start it:**

```
Do refactors-to-do.md entry 66: keep each turn's rules events in a TurnHistory and replace GameData's pure-history
…ThisTurn fields with queries over it. Read AGENTS.md and agent-docs/ARCHITECTURE.md first (GameData deep copies for the AI,
thread safety), then the RulesEventLog Javadoc and agent-docs/architecture/triggers.md. First classify all 187 …ThisTurn
fields: pure history derivable from existing events, history needing a new event, or real state that stays. Also list which
fields KarnRestartGameEffectHandler doesn't clear and whether each is a bug. Show me the classification and the
TurnHistory design (where it lives, how simulationCopy shares it, query API) before changing code. Then migrate one cluster
per step (sacrifices first), deleting each field's declaration, writer, clears and copy. Run only the touched test classes
by FQCN plus the card tests that read each migrated field. Don't commit.
```

---

## 67. The mana pool as mana units with a spend restriction and riders, not a bucket per restriction

**Status:** open · **Found:** 2026-12-14, a code-size survey

**Problem.** `ManaPool` is 5.9k lines with 474 public methods. Each spending restriction is its own field or per-colour
map: `artifactOnlyColorless`, `myrOnlyColorless`, `powerstoneOnlyColorless`, `kickedOnlyGreen`,
`legendarySpellOnlyColorless`, `xSpellOnlyColorless`, `spellOnlyMana`, `abilityOnlyMana`, `landAbilityOnlyMana`,
`commanderOnlyMana` and about 25 more. Several have a `promoted…` twin they are moved into the regular pool through while
an ability is being paid for, and a tag (`spellProhibitedMana`, `nonartifactSpellProhibitedMana`) that "may transiently
exceed the bucket while the bucket is promoted; reads clamp it". Each rider is its own tag map: `hasteGrantingMana`,
`permanentHasteGrantingMana`, `subtypeHasteGrantingMana`, `uncounterableGrantingMana`, four kinds of counter-granting mana,
`riotGrantingMana`, `copyGrantingMana`. Duration is kept the same way (`persistentMana`, `combatMana`).

**Why it matters.** Every new restricted-mana card adds a bucket, its promote and restore paths, its drain rule, its copy
and the payment code that knows about it. The promote/clamp dance is fragile, and a unit that is both restricted and has
a rider has no single place to live.

**Proposed direction.** CR 106.6 models restriction and riders as properties of the mana itself. Hold the pool as mana
units `(colour, spend restriction, riders, expiry)`. The restriction is a predicate over what is being paid for (spell or
ability, the spell's or source's characteristics, kicked, X, commander), parameterized like `PermanentPredicate` rather
than one class per card. A payment spends the units whose restriction accepts it, unrestricted and rider-less last where a
rider can't fire. The restriction carries over when mana is doubled or copied (CR 106.6's Doubling Cube example). The
promoted buckets go away. Keep `ManaPool`'s public read API (`get`, `getTotal`) during the migration so callers move in
steps.

**Prompt to start it:**

```
Do refactors-to-do.md entry 67: re-model ManaPool as mana units (colour, spend restriction predicate, riders, expiry) per
CR 106.6 (verify with get_rule), replacing the per-restriction buckets, their promoted twins and the per-rider tag maps.
Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the casting-stack topic file. First inventory every bucket, tag
and promote path, every caller outside ManaPool (CastingCostService, PotentialManaService, AI, card handlers) and the cards
behind each bucket. Propose the unit type, the restriction-predicate set and the payment's choice of units, and show me
before changing code. Then migrate one restriction family per step behind the existing public API, deleting the buckets as
they empty. Run only the touched test classes by FQCN plus the card tests of each migrated family. Don't commit.
```

---

## 70. Key cost payments to the cost they pay, not to a former field name

**Status:** open · **Found:** 2026-12-14, the cost-payment refactor

**Problem.** The `CostId` values are the old `CastRequest` fields in enum form, not costs.
- `SACRIFICE` carries the one permanent that pays any one-permanent cost: a sacrifice, a blight
  (`PutCounterOnControlledCreatureCost`), a return to hand, an exile, or an "[A] or [B]" alternative.
- `ADDITIONAL_COST_SACRIFICE` carries the permanents of a tap cost.
- `PlayCardRequestDispatchService` renames ids for each cast route: the wire's `ALTERNATIVE_COST` becomes `TAP` on a
  flashback cast, and `DISCARD` becomes `RETRACE_DISCARD`, which `SpellCastingService.graveyardPermissionRequest` then
  moves again to the ids the graveyard permission's costs read (`PERMISSION_CARDS`, `PERMISSION_SACRIFICE`,
  `COUNTER_REMOVAL`).
- A cast from the top of a library, exile or a graveyard names its kicker's and repeated payments' objects under
  `KICKER` and `REPEATED_COST`, which `SpellCastingService.sourceHandRequest` moves onto the shared entries a hand cast
  names them with.

**Why it matters.** Two costs of one spell that both want "one permanent" can't both be paid in one request, and the
dispatch's per-route renaming is a table that must be kept in step with every cast path. A reader can't tell from a
payment which cost it pays (CR 601.2b announces the choices for each cost).

**Proposed direction.** Key each payment to the cost it pays: the card's cost (casting cost, optional cost, kicker,
alternative cost) by its position, or a stable cost id the card view publishes. The client then names objects per
offered cost, and the dispatch stops renaming. One casting pipeline reads the payments for every zone now.

**Agreed design (2026-12-15).**
- **Key.** `CostKey(Group group, int part, int alternative)`, a typed domain record (`model/`). `Group`: `ADDITIONAL`,
  `KICKER`, `BUYBACK`, `REPEATED`, `ALTERNATIVE`, `PERMISSION`, `IMPOSED`, `CASUALTY`, `CONSPIRE`, `SPLICE`. `part` is the
  cost effect's position within its group; `alternative` is the chosen side of an "[A] or [B]" cost, -1 otherwise.
  `ALTERNATIVE` parts are relative to the request's `alternativeCostId` (one alternative cost per spell, CR 118.9a),
  or, for a cast forced onto its alternative cost that names none, to the only one there is, so the key never repeats
  that id. An alternative cost is paid only when named or forced, never inferred from the payments (step 4). `PERMISSION` parts are relative to the permission the cast uses: from a graveyard
  the request's `castPermissionId` or the only one that applies; from a library's top or exile the one
  `CastingPermissionService` finds, which the request doesn't name. `CastCosts.CastChoices` therefore carries the
  cast's `CastSource`, not a `castPermissionId` (step 2).
- **One enumeration.** An engine class (working name `CastCosts`) lists a cast's
  `PayableCost(CostKey key, String label, Object cost, Takes permanents, Takes handCards, Takes graveyardCards)` for
  the face (`label` feeds `CostPartView`; `cost` is `Object` because alternative-cost and permission parts are
  `CastingCost`s and kicker/buyback are `KickerEffect`/`BuybackEffect`, not `CostEffect`s),
  named alternative cost or permission, kicked and buyback choices. The cast path and the card view both read it. A
  payment whose key isn't listed, or whose objects don't fit its `Takes`, is refused in validation before anything is
  paid (CR 601.2h). That replaces `PlayCardRequestDispatchService.HAND_CAST_COSTS`, `requireNoOptionalCostObjectsApart`
  and `CostId`'s own `Takes`.
- **View.** `CardView.costParts: List<CostPartView(key, label, action, takes…)>`; an alternative cost's and a cast
  permission's parts hang off their `AlternativeCostView` / `CastPermissionView`. The client echoes keys, never builds
  them, and picks the part a flow collects objects for by its `CostAction`, never by its label. The existing per-cost
  flags stay.
- **Transition.** `CostId` and `CostKey` both implement a sealed `CostRef`; `CostPayment` is keyed by `CostRef` until
  the last `CostId` is gone, then `CostRef` folds into `CostKey`.
- **Plot and warp.** The empty-`ALTERNATIVE_COST` sentinel goes: warp is named by its `alternativeCostId`, plotting by an
  explicit wire flag (a special action, CR 116.2k).
- **Steps** (each deletes the ids it empties, and updates the engine, the dispatch, `AiDecisionEngine`,
  `GameSimulator`, the harness, the frontend `cost-payments.ts`/`targeting-choice.service.ts`, the tests and
  `agent-docs/architecture/casting-stack.md`):
  1. Scaffolding: `CostKey`, `CostRef`, `CostPayment` keyed by `CostRef`, the `CastCosts` enumeration, `CostPartView`,
     frontend types.
  2. Permission costs: `TAP`, `RETRACE_DISCARD`, `COUNTER_REMOVAL`, `PERMISSION_SACRIFICE`, `PERMISSION_CARDS` →
     `PERMISSION`. Deletes `graveyardPermissionRequest`/`ownGraveyardCastRequest`/`grantRiderRequest`/
     `filteredPermissionRequest` renaming, `splitPermissionGraveyardExiles`' guessing, `sourceHandRequest`'s
     permission-sacrifice split and the dispatch's `.as(...)` renames.
  3. Optional costs: `KICKER`, `REPEATED_COST` → `KICKER`, `BUYBACK`, `REPEATED`. Deletes the rest of
     `sourceHandRequest`'s moves; kicker and buyback stop sharing `sacrificePermanentId` with the spell's costs.
  4. Alternative costs: `ALTERNATIVE_COST`, `ALTERNATIVE_COST_DISCARD` → `ALTERNATIVE`, plus the plot/warp change. Ends
     the count-based sacrifice/tap/return split of the alternative permanents and the pitch split of `DISCARDS`.
     Done with these deviations: a cost reduction's sacrifices (Torgaar, Dargo) moved to `ADDITIONAL_COST_SACRIFICE`,
     not `ALTERNATIVE`, as they aren't an alternative cost; a Dream Halls cast from the graveyard names
     `granted-discard` with `fromGraveyard`; the engine keeps its forced-cast plot route (the harness and a wire
     `alternateCost` on a plot card still plot through it) beside the wire's `plot` flag (`GameService.plotCard`).
  5. The spell's own additional costs: `SACRIFICE`, `DISCARD`, `DISCARDS`, `GRAVEYARD_EXILE`,
     `ADDITIONAL_COST_SACRIFICE`, `BEHOLD`, `BEHOLD_SELECTION` → `ADDITIONAL`; `CostSelection` fed from keyed payments;
     an "[A] or [B]" cost takes its side from the key, not from which slot is filled (`chosenAlternative`).
     Done with these deviations: a part is the cost's position among the extracted costs, costs that take no objects
     counted too; after them come the cost reductions' sacrifices and counter removals (Torgaar, Dargo), a "behold or
     pay {N}" static whose caster names the object (Kinsbaile Aspirant), then the costs of a caster-chosen modal
     spell's modes (every mode); an aftermath half cast from a graveyard keys its own costs; an "exile X cards from
     your graveyard" no payment names exiles none; `CastCostChoices` lost its payments (every route passes them on
     the request, keyed); `CastRequest`'s empty-`GRAVEYARD_EXILE` exception of `dropEmpty` went with the id (no other
     exception remains), `payLifeForAdditionalCost` stays for step 6.
  6. Empty payments: a payment naming no object but a key is an announcement (the life side of an "[A] or [B]" cost);
     retires `payLifeForAdditionalCost` and the remaining empty-payment exceptions of `CostPayment.dropEmpty`.
     Done with these deviations: an empty keyed payment on a part that isn't a side names no object, the same as no
     payment (the cost's own rule decides: any-number costs pay none, fixed counts are refused), save that a source
     cast's unnamed sacrifice/behold prompt is skipped for it (`CastRequest.names` stays for that; the wire
     `PlayCardRequest.names` went); an empty `CostId` payment is still dropped until step 7. The life and mana sides
     are listed as `PAY_LIFE`/`PAY_MANA` parts taking nothing; the builders' `pay` skips empty payments and a new
     `announce(key)` adds one. Each life-or-mana cost (the spell's own and each Defiler's) is its own `ADDITIONAL`
     position whose life side is announced separately, replacing the "smallest affordable set" search of the old one
     answer; `CardView.additionalCostLifeKey` publishes the printed life-or-mana cost's life side for the client.
  7. The rest: `IMPOSED_SACRIFICE`, `CASUALTY`, `CONSPIRE`, `SPLICE` → their groups; delete `CostId`, fold `CostRef`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 70: key CostPayment to the specific cost of the spell it pays instead of the CostId kinds.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md first; verify every CR number
with get_rule. First map every CostId to the cost effects whose objects it carries today (per cast route, including the
dispatch's and graveyardPermissionRequest's renamings and sourceHandRequest's moves), and propose how a cost is
identified on the card view and in the request. Show me that design before changing code. Migrate one cost family per
step, deleting the old id when it empties. Run only the touched test classes by FQCN plus the card tests I name.
Don't commit.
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
