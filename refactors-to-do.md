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

**Waiting on it.** `LichsDuelMasteryRiderTest` calls `gd.beginTurnRecords()` so Game of Chaos's flip-again is the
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

## 81. Per-card resolution progress lives on `GameData` instead of the resolving stack entry

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices)

**Problem.** `GameData` holds 18 per-card progress holders for effects that pause mid-resolution: `TormentState`,
`ForbiddenRitualState`, `VillainousChoiceState`, `WintersChillState`, `ForgottenLoreState`, `EumidianWastewakerState`,
`GoblinGameState`, `LifeBidState`, `ScytheSpecterState`, `CaitCageBrawlerState`, `ExpertLevelSafeState`,
`EachPlayerPayManaState`, `WhirlwindDenialState`, `CloneOperationState`, `WarpWorldOperationState` and others. Their
classes total 919 lines, and `GameData.simulationFrameCopy` spends 224 hand-written lines copying them. They are driven
by "store the answer in a global, set `rerunCurrentEffectAfterInteraction = true`".

**Why it matters.**
- **Verified copy gap.** `TormentState.deferEachIteration` and `targetedFlow` are set by `TormentOfHailfireEffectHandler`
  but not copied by `simulationFrameCopy`, which copies every other Torment field. An AI simulation taken during a
  deferred or targeted Torment starts from the wrong state.
- **Stale state risk.** Each holder's `active` guard is reset only when its handler finishes normally, so a flow cut off
  part-way leaves stale state. `resolution.md` already moved `unless` answers onto `StackEntry.unlessAnswer` for this
  reason.

**Proposed direction.** A typed progress slot on `StackEntry` (`entry.progress(TormentProgress.class)`), copied with the
entry and gone when the entry leaves the stack. A penalty or mode answer is written into that slot by one generic "resume
with answer" context instead of a `ChoiceContext` and handler per card. This moves these families toward the step model of
`leave-battlefield-redesign.md` step 14. Estimated 1,100–1,300 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 81: move per-card resolution progress from GameData holders onto the resolving StackEntry.
Read AGENTS.md, agent-docs/ARCHITECTURE.md (simulation copies) and agent-docs/architecture/resolution.md, and step 14 of
leave-battlefield-redesign.md. First write a failing deep-copy test: a simulation copy taken during a deferred Torment of
Hailfire keeps deferEachIteration and targetedFlow. List the GameData *State holders, their fields and their handlers,
and propose the StackEntry progress slot and the generic resume-with-answer context; show me. Then migrate one holder per
run, deleting its GameData field, copy lines, ChoiceContext record and handler branch, and record the progress in step
14's Findings if it retires rerunCurrentEffectAfterInteraction users. Run only the touched test classes by FQCN. Don't
commit.
```

---

## 82. Library searches and hand-card choices are flag records read by giant interpreters

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices)

**Problem.** `LibrarySearchParams` (603 lines) is a record with about 59 components, 25 of them booleans:
`restToGraveyard`, `restToExile`, `restToHand`, `reorderRemainingToTop/Bottom`, `finalCardToHand`, `grantHaste`,
`sacrificeAtEndStep`, `exileAtEndStep`, `returnToHandAtEndStep`, `battlefieldIfOpponentControlsMoreLands`, …. It has 8+
hand-written `withX` constructors that re-list every field. Its interpreter, `LibraryChoiceHandlerService.handleLibraryCardChosen`,
is one method of about 1,900 lines (lines 239–2144) with 235 `if`s and 87 early `return`s.
`PendingInteraction.HandCardChoice` has the same shape (about 36 components: `enterAttacking`, `faceDown*`,
`drawAndRepeat*`, `thenEffect`, `untapSourceIf…`), interpreted by `CardChoiceHandlerService.handleHandCardChosen`.

**Why it matters.** Every new card adds a flag, and combinations of flags are interpreted by whatever order the branches
happen to be in. The "rest of the cards", "then" and delayed riders re-implement what the resolution scratchpad and
following effects already do. No broken combination has been confirmed yet.

**Proposed direction.** A search becomes a pure selection step (filter, count, distinct name or power, mana value bounds)
that records the chosen cards in the resolution scratchpad ("cards found this way"). The destination, "the rest go to …"
and the delayed riders become ordinary following effects that read `thisWay`. Do the same for `HandCardChoice`.
Estimated 1,500–2,500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 82: turn library searches into a selection step plus ordinary following effects. Read
AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md (the scratchpad) and
effect-building-blocks.md. Group LibrarySearchParams' components into selection (filter, count, distinctness, bounds),
destination, "rest" handling and riders, and count the cards using each. Propose the selection step and which existing
effects express each destination and rider over thisWay; show me before changing code. Migrate the components one group
per run (destinations first), rewriting the affected cards and deleting each flag and its branch in
handleLibraryCardChosen. Run the affected card tests by FQCN. Don't commit.
```

---

## 83. Leaving the battlefield for any zone but the graveyard bypasses `DepartureService`

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (zone changes)

**Problem.** `leave-battlefield-redesign.md` steps 1–13 built `DepartureService` (gather, choose, perform, report), but
only for departures to the graveyard; `DepartureIntent` has no destination. `PermanentRemovalService` (about lines
1260–1780) has its own near-identical route per destination: `returnPermanentToHand`, `removePermanentToCommandZone`,
`removePermanentWithoutDestination`, `removePermanentToExile`, `removePermanentToLibraryTop`, `…Bottom`, `…Position` and
`removePermanentToLibrary`. Each repeats `beginBatch`, `markDynamicToken`, the exile replacement,
`removeFromBattlefield`, the Werewhat companion, placing the cards, `handleExileReturnOnLeave` and `endBatch`. They have
about 120 call sites (`removePermanentToExile` alone has 69 in 46 files). Last-known information is snapshotted two ways:
- `performSimultaneousRemovals` saves six `simultaneousDying*` maps. It skips `simultaneousDyingTriggerKeywordInstances`,
  departed attachments and stack-source power.
- `DepartureService.snapshot` does all three.

The seven `simultaneousDying*` maps (about 142 references in 10 files) were meant to become the snapshot (redesign step
2), but `DepartureService.perform` still writes them and restores them afterwards.

**Why it matters.** The routes disagree. Verified:
- **Missing shuffle.** `removePermanentToLibraryTop(…, shuffle = true)` returns early when "exile it instead" applies, so
  Void Stalker's "then shuffle" never happens. `removePermanentToLibrary` shuffles in the same case.
- **Four token rules.**
  - The top-of-library route puts token cards into the library unchecked.
  - Bottom and position check `card.isToken()`.
  - The shuffle route uses `isToken(gameData, …)`, which also covers effect-made tokens.
  - Exile clears effect-made tokens, while the hand route puts them in hand.
- **Guard on some routes only.** `triggeredAbilityCanMoveCreatureToken` is checked only on the exile, sacrifice and
  destroy routes.
- **Exile replacement never a choice.** On the hand and library routes "exile it instead" is applied outright, never
  offered as a CR 616.1 choice as graveyard departures are.
- **Commander moves done twice.** The hand route parks a `CommanderBounceContext`, while library moves rely on
  `deferCommanderZoneMove` wrappers.

**Proposed direction.** Give `DepartureIntent` a `Destination`: graveyard, exile (with source or face down), hand, library
top / bottom / position / shuffled, command zone, none. Send every route through `DepartureService.depart`, so gather,
choose, perform and report cover every destination. The batch carries the snapshot; delete the `simultaneousDying*` maps
and have readers take the snapshot from the batch. The `removePermanentTo*` methods become one-line wrappers or go.
Estimated 600–900 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 83: send departures to every zone through DepartureService. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/architecture/entry.md and replacement-damage.md, and leave-battlefield-redesign.md's
design and Findings. First write failing tests: Void Stalker under an "exile it instead" replacement still shuffles; a
token put on top of a library doesn't stay there as a card. Tabulate what each PermanentRemovalService destination route
does (token rule, guards, replacement handling, commander, snapshot) and propose a Destination on DepartureIntent and the
per-destination perform step; show me. Then move one destination per run (library, hand, exile, command zone, none),
and finally replace the simultaneousDying* maps with the batch's snapshot. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 84. Replacement effects on graveyard moves and draws are listed in one place and applied in another

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (zone changes)

**Problem.** "Would be put into a graveyard" replacements are written three times:
- `PermanentRemovalService.deathExileReplacementOptionsInScope` (125 lines) lists the CR 616.1 options.
- `processGraveyardAndTriggers` (170 lines, plus about 250 lines of helper predicates) detects each replacement again and
  applies it with its own priority.
- `GraveyardService.addCardToGraveyard` is a fixed chain over 10 overloads: extra turn, egg counters, own library
  replacement, shuffle, own exile, Wheel of Sun and Moon, Yawgmoth's Testament, Nita, "exile your cards this turn", then
  the battlefield-wide exiles.

Draws are the same. `DrawService.collectDrawReplacementOptions` lists options, while `resolveCurrentDrawCardInEvent` is a
separate fixed chain of about 15 `find…Source` / `resolve…` pairs (Uba Mask, Quantum Riddler, doublers, study counters,
redirects, …).

**Why it matters.** Whether the affected player gets a CR 616.1 choice depends on where the card comes from. For a
battlefield death, the option list offers both Wheel of Sun and Moon and an "exile it instead" replacement. For a
discard, a mill or a resolving spell, `addCardToGraveyard`'s fixed order always applies Wheel first and asks no one. Its
"shuffle or exile" prompt weighs only `graveyardExileReplacements`, not Wheel, Testament or the card's own exile. Listing
and applying are kept in step by hand.

**Proposed direction.** A replacement registry per event kind (to a graveyard, draw, leaving the battlefield). Each entry
provides `applies(ctx)`, `option(ctx)` and `apply(ctx)`. One driver lists the applicable entries, asks the affected
object's controller or the affected player when there is more than one (CR 616.1), applies the chosen one and loops.
Options and application can no longer drift. It pairs with entry 83. Estimated 800–1,200 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 84: one replacement registry per event kind, used both to list choices and to apply them.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/replacement-damage.md. First write a failing test:
a card discarded by a player enchanted by Wheel of Sun and Moon while an opponent controls Rest in Peace asks that player
which replacement to apply (CR 616.1). Inventory the graveyard replacements in deathExileReplacementOptionsInScope,
processGraveyardAndTriggers and GraveyardService.addCardToGraveyard, and the draw replacements in DrawService; propose
the registry entry interface and driver and show me. Migrate graveyard replacements first, then draws. Run only the
touched test classes by FQCN. Don't commit.
```

---

## 85. Damage triggers are 36 hand-written shapes with their own collectors

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (triggers)

**Problem.** `DamageTriggers` (3,532 lines) and `CombatDamageTriggers` (1,616 lines) have 62 public methods.
`DamageTrigger.DamageEvent` has 36 fixed shapes (`DEALS_DAMAGE_TO_OPPONENT`,
`OPPONENT_DEALT_NONCOMBAT_DAMAGE_BY_RED_INSTANT_SORCERY_OR_PLANESWALKER`, …), each with its own `check…Triggers`
collector. `CombatDamageTriggers` calls about 21 of them directly instead of emitting events. Zone changes already use one
declarative `ZoneChangeTrigger`, `TriggerIndex.observerCandidates` and `TriggerMatcher.matchedTrigger`.
`DamageDealtEvent` has separate `CombatToPermanent`, `CombatToCreature` and `CombatToPlayer` variants, and
`DamageTriggers.trigger` gives `CombatToPermanent` only `checkAnyPermanentDealtDamageTriggers`.

**Why it matters.** Which objects can trigger depends on the shape:
- 34 places scan the battlefields directly, which leaves out emblems and delayed triggered abilities.
- 12 places use `eventAbilitySupport.watchers`, which includes them.
- Planar sources are handled by about six methods of their own.

For example, `checkOpponentDealtDamageTriggers` scans battlefields only while `checkOpponentCreatureDealtDamageTriggers`
uses watchers. No card broken by this has been found yet. Every new damage trigger wording needs a new shape and
collector.

**Proposed direction.** Split `DamageTrigger` into a source relation and filter, a recipient kind, relation and filter,
combat / noncombat / excess flags, and per-source versus once-per-batch. Emit one `DamageDealtEvent(source, recipient,
amount, combat, excess)` per damage event, combat included, and match through `TriggerIndex` candidates and one generic
matcher, as zone changes do. Best done after entry 87. Estimated 2,500–3,500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 85: move damage triggers onto the generic trigger index and matcher. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, and grep agent-docs/architecture/triggers.md for the zone-change matcher and damage sections.
Tabulate the 36 DamageTrigger.DamageEvent shapes: source relation, recipient, combat flag, batching, and how each
collector finds watchers (battlefield scan vs watchers vs planar). Propose the declarative DamageTrigger fields and the
single DamageDealtEvent, and show me. Then migrate shapes in batches, rewriting their cards' trigger declarations, and
add a test that an emblem or delayed trigger with a damage condition fires. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 86. Trigger target choices are named after where the trigger came from, and Sagas copy them

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (triggers)

**Problem.** `TriggeredAbilityStackService.routeEntry` already decides by what is chosen, but parks the ability in records
named after an origin: `AttackTriggerTarget` serves every single-target choice, `ETBTokenMultiTargetTrigger` every
group-by-group walk, `SpellGraveyardTargetTrigger` graveyard choices. Saga chapters copy the set with their own
`SagaChapterTarget`, `SagaChapterPlayerTarget` and `SagaChapterGraveyardTarget` and `processNextSagaChapterMultiTarget`.
In `TriggeredAbilityQueueService`, about 590 lines are specific to Sagas. The other pumps are
`processNextSpellGraveyardTargetTrigger` (about 400 lines), `processNextAttackTriggerTarget` (about 180) and
`processNextEntersTriggerTarget` (about 90); `ETBTokenTargetService` adds 1,061 lines. Every record copies the entry's
fields (controller, effects, source, X, event value) and also holds the entry itself.

**Why it matters.** A fix to one pump (target legality, "up to" handling, removing a trigger with no legal target) has to
be repeated in the others and in the Saga copies. Copied fields can disagree with the entry they came from.

**Proposed direction.** One `TriggerTargetChoice(entry, kind, progress)`. The kind is single target, group walk,
graveyard cards, player then that player's graveyard, battlefield plus graveyard, mode, or opponent chooses. Everything
else is read from the parked entry. Saga chapters route through the same `routeEntry`, and one pump drives every kind.
Estimated 1,000–1,500 lines removed, plus the matching `PermanentChoiceContext` records.

**Prompt to start it:**

```
Do refactors-to-do.md entry 86: one trigger-target choice keyed by what is chosen, shared by Saga chapters. Read
AGENTS.md, agent-docs/ARCHITECTURE.md and grep agent-docs/architecture/triggers.md for target choice and Saga sections.
Map each parked-trigger record (AttackTriggerTarget, ETBTokenMultiTargetTrigger, SpellGraveyardTargetTrigger, the three
SagaChapter* records) to the kind of choice it really is and to its pump in TriggeredAbilityQueueService /
ETBTokenTargetService, noting behavioural differences between pumps. Propose TriggerTargetChoice and show me. Migrate one
kind per run, Sagas last. Run only the touched test classes by FQCN. Don't commit.
```

---

## 87. Combat damage is applied by its own copy of the damage code, which skips several rules

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (damage)

**Problem.** Combat and non-combat damage share the replacement pool (`ReplacementOrderService`), then split.
`DamageSupport.finishDamage` sends combat events to `CombatDamageService.recordCombatDamageEvent`, which re-implements
dealing the damage in index-keyed accumulators applied at the end of the step:
- **Damage to a player, three copies:** `DamageSupport.finishPlayerDamage`; `recordCombatEventToPlayer` +
  `applyDamageToEachPlayer` + `applyPlayerDamage`; `dealRedirectedCombatDamageToPlayer`.
- **Damage to a permanent, three copies:** `finishPermanentDamage`; `recordCombatEventToCreature` /
  `recordCounterCombatDamage` / `applyStepDamageToPermanents`; `applyPlaneswalkerDamage` and
  `dealRedirectedCombatDamageToPermanent`.
- **Keywords twice:** lifelink and proliferatelink each have two implementations.
- **Size:** `CombatDamageState` has 41 fields, including six battlefield-index maps; the combat application code is about
  600 lines.

**Why it matters.** The copies disagree. The first two are verified in the code, the rest are from reading:
- **"Can't lose life" ignored in combat.** Combat damage to a player checks only `canPlayerLifeChange`
  (`CombatDamageService:1847`, `:1852`), never `canPlayerLoseLife`, which adds `PlayersCantLoseLifeThisTurnEffect`. So
  Everybody Lives doesn't stop combat life loss. Non-combat and redirected combat damage do check it.
- **Floor and multiplier in opposite orders.** Combat applies the life floor (Worship-style), then the loss multiplier;
  non-combat multiplies first. With both active, combat can drop a player below the floor.
- **Redirected combat damage to a player skips the life-loss path.** It sets the life total directly. It fires no
  `LifeEvent.Lost` and skips `damageDoesNotCauseLifeLoss`, the Lich shield, the Phyrexian Unlife conversion and the
  life-loss departure.
- **No counter triggers from combat wither or infect.** The -1/-1 counters fire none (`notifyCountersPlaced`,
  `fireMinusOneMinusOneCounterPutOnCreatureTriggers`), while non-combat does.
- **No loyalty loss for creature planeswalkers.** A creature that is also a planeswalker loses no loyalty to combat
  damage (CR 120.3c); only the non-combat path removes loyalty.

**Proposed direction.** Generalize `finishPlayerDamage` / `finishPermanentDamage` to take a multi-portion `DamageEvent`, and
have combat finish each recipient's event through them. A small `CombatStepBatch` holds what must wait for the end of the
step: trigger emission, lifelink and proliferatelink totals, commander, toxic and monarch bookkeeping, and the
state-based actions. Life loss from damage moves into one `LifeSupport.loseLifeFromDamage`. This also removes the
index-keyed state that `required-by-multiplayer.md` entry 5 says blocks multi-defender combat. Estimated 500–700 lines
removed, plus most of `CombatDamageState`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 87: finish combat damage through the same code as non-combat damage. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/replacement-damage.md. First write failing tests: under Everybody
Lives an unblocked attacker's combat damage causes no life loss; a creature with wither dealing combat damage fires a
"-1/-1 counter put on a creature" trigger; combat damage to a creature planeswalker removes loyalty (CR 120.3c);
redirected combat damage to a player fires "whenever a player loses life". Then design the multi-portion finish and
CombatStepBatch, show me, and migrate player damage first, then permanent damage, deleting the combat copies and the
CombatDamageState fields they used. Run only the touched test classes by FQCN. Don't commit.
```

---

## 88. Damage prevention shields are about 20 bespoke types across three rule registries

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (damage)

**Problem.**
- **Service size.** `DamagePreventionService` is 3,478 lines with 33 public `has*` / `is*` and 56 public `apply*`
  methods, many of them overload ladders.
- **Shield types.** There are 20 `*Shield` record types, several named after cards (`ComeuppanceDamagePreventionShield`,
  `JudgmentOfAlexander…`, `EyeForAnEyeShield`, `ChannelHarmShield`). `PreventionScope` has 48 values, each checked by
  hand.
- **Card-named methods.** 15 in `DamagePreventionService` and 8 in `DamageSupport`.
- **Three registries with two interfaces.** `PlayerDamagePreventions` (37 families), `PermanentDamagePreventions` (29) and
  `DamagePreventionService.buildCreatureDamageSteps` (about 41 steps).
- **Families written twice.** Eight families exist in both the player and permanent registries; five more in both the
  player rules and the creature steps.

**Why it matters.** Each shield's "has" check and "apply" code are separate predicates, and the player and permanent
copies drift. For example, `GlobalPreventionShield` and `AllCombatDamagePrevented` are `.whole()` on the player side but
not in the creature steps; whether that gives a wrong result hasn't been checked. Every new prevention wording becomes a
new record, scope value and pair of methods.

**Proposed direction.** One `PreventionShield` data record with:
- a recipient matcher (player or permanent)
- a source matcher (reusing predicates)
- a combat / noncombat scope
- an amount mode (all, N remaining, half, all but N)
- a duration and uses
- riders as `CardEffect` lists ("gain that much life", "deals that much damage", draw, counters)

One candidate source emits one CR 616.1 option per shield instance for any recipient, so "has" and "apply" share one
`matches()`. Card-named shields become data. Estimated 1,500–2,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 88: make damage prevention shields data. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
agent-docs/architecture/replacement-damage.md. Tabulate every shield record, PreventionScope value, PlayerDamagePreventions /
PermanentDamagePreventions family and creature damage step: recipient, source filter, scope, amount mode, duration, rider,
and where the player and permanent versions differ (check the .whole() difference for GlobalPreventionShield and
AllCombatDamagePrevented with a test). Propose the PreventionShield record and the single candidate source, and show me.
Migrate families in batches, deleting their records, scopes and methods. Run only the touched test classes by FQCN. Don't
commit.
```

---

## 89. Block requirements are checked by six local validators before the exact search

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (combat)

**Problem.** `CombatBlockService.validateBlockRequirementsInScope` runs six per-kind validators (about 560 lines with their
helpers): `validateMaximumBlockRequirements` (with its own max-flow), `validatePerCreatureMustBlockRequirements`,
`validateMustBeBlockedIfAbleRequirements`, `validateMustBeBlockedByMatchingCreatureIfAbleRequirements`,
`validateMustBlockIfAbleRequirements` and `validateMustBlockEachAttackingCreatureRequirements`. Only when one throws does the
exact CR 509.1c maximizer, `BlockRequirementSearch` (about 500 lines), run. That search is already the sole judge for the
AI's `requirementObeyingDeclaration`.

**Why it matters.** There are two definitions of a legal block declaration. One that passes all six local checks is
accepted without asking whether more requirements could be obeyed (CR 509.1c). No failing case has been built yet. Every
new requirement kind needs a local validator as well as search support. `bugs-to-fix.md` entry 2 shows the same
requirement-versus-restriction confusion on the attack side.

**Proposed direction.** Judge every declaration with requirements by `BlockRequirementSearch` alone: reject when it finds a
declaration obeying more requirements, and build the error message from that better declaration. Keep the budget bound
(`BRANCHING_FLOW_BUDGET`) and measure the cost on the combat tests. Estimated 500–600 lines removed. Check whether the
attack side (`AttackLegalityService`, `bugs-to-fix.md` entry 2) wants the same single-judge treatment while doing it.

**Prompt to start it:**

```
Do refactors-to-do.md entry 89: make BlockRequirementSearch the only judge of block requirements (CR 509.1c). Read
AGENTS.md, agent-docs/ARCHITECTURE.md and the CombatBlockService / BlockRequirementSearch Javadoc. Try to build a
declaration the six local validators accept but the search would reject, and add it as a failing test if one exists.
Replace validateBlockRequirementsInScope's validators with the search, deriving the error message from the better
declaration, delete the validators, and measure the combat test suite's runtime before and after. Run only the touched
test classes by FQCN. Don't commit.
```

---

## 90. Per-turn facts are still stored in fields beside the TurnHistory that records them

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** The TurnHistory refactor derived many "this turn" facts from events, but `GameData` still has about 30
`*ThisTurn` fields and 13 `*LastTurn` / `SinceTheirLastTurn` fields. `Permanent` has about 18 per-turn or per-combat
fields (`attackedThisTurn`, `attacksThisTurn`, `blockedThisTurn`, `creaturesThatCrewedThisTurn`,
`timesRegeneratedThisTurn`, `loyaltyActivationsThisTurn`, `chosenModeLabelsThisTurn`,
`permanentIdsThatDealtDamageThisTurn`, …). They are reset by hand in four places: `GameData.beginTurnRecords` (52 resets),
`TurnCleanupService.resetEndOfTurnModifiers` (22), `TurnProgressionService` (41) and `KarnRestartGameEffectHandler` (54).
19 fields that cleanup clears are not cleared by the Karn restart (`spellsGrantedHasteOnEntry`,
`drawStepFirstDrawTaken`, `conspiredSpellCopyCounts`, …). The Runed Terror split of field state by active player
(`EndOfTurnStateShare` 248 lines, `EndOfTurnStateField` 80, `Permanent.captureEndOfTurnState`) exists only because these
are fields; `TurnHistory.endTurnHistoryOf()` already splits events.

**Why it matters.** The same fact is stored twice, as a flag and as an event, and can drift. Every new per-turn fact needs
a reset at every reset site (cleanup, turn start, Karn restart, sequential phases), against the invariant that lasting
state isn't a field with a cleanup reset.

**Proposed direction.** Per-turn and per-combat facts become queries over `turnHistory()`. "Last turn" facts read the
previous turn's history, as `recordSpellCastsAsLastTurn` already does. Remove the fields, their reset lines and the
`EndOfTurnStateShare` machinery, adding events to `model/rules/` where a fact has none yet. Estimated 1,000–1,500 lines
removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 90: derive the remaining per-turn facts from the TurnHistory. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/game-state.md and DOMAIN_EVENTS.md. List every *ThisTurn,
*LastTurn, per-combat field on GameData and Permanent, which rules event (if any) already records the same fact, and its
reset sites (beginTurnRecords, TurnCleanupService, TurnProgressionService, KarnRestartGameEffectHandler); check whether the
fields Karn's restart misses can survive into the new game and add a failing test if one does. Show me the table, then
migrate fields in batches, adding events where none exists, and finally delete the EndOfTurnStateShare machinery. Run only
the touched test classes by FQCN. Don't commit.
```

---

## 91. Spell grants are kept in `GameData` sets keyed by card id instead of on the spell

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData` keeps grants made to a spell on the stack in maps and sets keyed by card id:
`spellsGrantedHasteOnEntry`, `spellsGrantedPermanentHasteOnEntry`, `spellsGrantedSuspendHasteOnEntry`,
`spellsGrantedRiotOnEntry`, `spellGrantedSubtypesOnEntry`, `spellAdditionalEnterCounters`, `spellsMadeUncounterable`,
`conspiredSpellCopyCounts`, `casualtySpellCopyCounts` and `castCopyCreationZones`. Cleanup clears them.
`spellsGrantedHasteOnEntry` alone has about 25 add/remove sites in 10 files. `StackEntry` already has matching fields:
`grantedKeywordsOnEntry`, `grantedSubtypesOnEntry`, `suspendHasteOnEntry`, `additionalEnterCounters` and
`grantedEntryCounters`.

**Why it matters.** A grant outlives the spell. `ManaSpendRules` adds a spell's card id to `spellsGrantedHasteOnEntry` when
haste mana is spent on it (Generator Servant). If that spell is countered, only cleanup removes the id. The free-cast
routes remove it on their own paths, and `recordSpellCast` / `clearSpellEntryGrants` clear only
`spellAdditionalEnterCounters`. So the same card cast again that turn without that mana is a new object (CR 400.7) but
enters with haste. The same holds for riot and "can't be countered". This comes from reading the code and has not been
reproduced.

**Proposed direction.** The cast writes these grants onto its `StackEntry`, and the permanent's entry reads them from
there. They go when the stack object goes, with no cleanup reset and no removal sites. Pairs with entry 72 (the finalizer
is where cast-time grants are stamped). Estimated 300–500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 91: move spell grants from GameData card-id sets onto the spell's StackEntry. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/architecture/casting-stack.md and entry.md. First write a failing test: a creature
spell cast with Generator Servant's mana is countered, returned to hand and cast again with other mana the same turn; it
enters without haste (CR 400.7). List every add/remove/read site of the GameData spell-grant collections, map each to the
StackEntry field it should use, and migrate one collection per run, deleting its cleanup reset and copy lines. Run only the
touched test classes by FQCN. Don't commit.
```

---

## 92. `StackEntry`'s copy constructor drops 11 fields, and simulation copies are 1,650 hand-written lines

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData.simulationFrameCopy()` is about 1,170 lines. The `StackEntry` copy constructor plus
`copyTriggerEventFrom` is 320 lines, the `Permanent` copy constructor 180, and `model/` has 127 more `deepCopy` /
`copyForSimulation` methods. `SimulationCopyCompletenessTest` covers `GameData`, but only checks that a field's name
appears in the copy body. No test covers the whole `StackEntry` or `Permanent` copy; `TriggerEventCopyCompletenessTest`
checks only the `triggering*`, `event*` and `*AtTrigger` fields. The `StackEntry` copy constructor serves both the
simulation copy and the rules copy (`copyForNewStackObject`). Dead fields are copied faithfully: `chosenSpellParity` and
`pendingEachPlayerDrawUpToInitialCount` are never written; `combatDamageExemptPredicate` and
`combatDamageExemptControllerId` are never set.

**Why it matters.** The `StackEntry` copy constructor doesn't copy 11 fields (verified for the first five):
- `madness`, `sourcePermanentControllerId`, `createdPermanentIds`, `tokenCopyXValue`, `amountsDeterminedOnce`
- `artifactManaSplitSecond`, `resolvingEffectTargetGroup`, `deferredLibraryShuffleOwnerIds`,
  `addedByReplacementPermanentIds`, `playersDealtDamageThisResolution`, `permanentsDealtDamageThisResolution`

`resolvingEntry` and `pendingEffectResolutionEntry` are copied with `new StackEntry(...)`, so an AI copy taken mid-resolution
loses "this resolution" state. For example, Gilt-Leaf Ambush pausing for its clash leaves the copy's `createdPermanentIds`
empty, so in the simulation its tokens don't get deathtouch. Entry 81's Torment gap is the same class on `GameData`; commit
`cda93b3de63` ("Carry the 24 fields simulationCopy silently dropped") was an earlier round.

**Proposed direction.** First, field-level completeness tests for `StackEntry` and `Permanent` that fail on an uncopied
field unless it is listed with a reason; fix the 11 gaps and delete the dead fields. Then split the simulation copy from
the rules copy, which must not carry resolution state into a new stack object. Then replace the hand-written copies:
group `GameData` state into sub-objects that copy themselves (combat damage, cast in progress, resolution in progress,
turn structure), or use one reflective or annotated deep copy, as `restoreMutableStateFrom` already does. Estimated
1,000+ lines removed in the last stage.

**Prompt to start it:**

```
Do refactors-to-do.md entry 92: close the StackEntry and Permanent copy gaps and shrink the hand-written simulation copy.
Read AGENTS.md and agent-docs/ARCHITECTURE.md (simulation copies). Add field-level completeness tests for StackEntry's
and Permanent's simulation copies modelled on SimulationCopyCompletenessTest but checking values, not names; fix every
field they flag (madness, sourcePermanentControllerId, createdPermanentIds, … ) and delete the never-written GameData
fields. Then propose how to separate the simulation copy from copyForNewStackObject and how to replace
simulationFrameCopy's hand-written body (self-copying groups or a reflective copier), with a benchmark of AI copy cost;
show me before doing that stage. Run only the touched test classes by FQCN. Don't commit.
```

---

## 93. Added phases and steps are 39 counter fields instead of a queue

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData` models the turn's added phases and steps with 39 fields: `additionalCombatMainPhasePairs`,
`…AfterSecondMain`, `…ReturnStep`, `additionalBeginningPhasesAfterPostcombatMain`, `…BeforeQueuedCombat`,
`additionalCombatPhasesOnly`, `aggressiveCombatPhasesOnly`, `additionalUpkeepStepsAfterCombat`,
`additionalEndStepsPending`, the `extraTurn*` fields, `runedTerror*`, `combatPhasesThisTurn` and more. They have 135
references in `TurnProgressionService`, whose `advanceStep` is about 360 lines of interlocking counter branches, and 157
in `GameData`. All are reset by hand in `beginTurnRecords` and the Karn restart.

**Why it matters.** CR 500.8 says the most recently created extra phase after the same phase occurs first. Here that is
hand-coded through combinations of counters, so every interaction of two kinds of added phase needs a new counter pair and
branch.

**Proposed direction.** A `Deque<TurnPart>` of upcoming phases and steps, built at the start of each turn. An "additional
phase" effect inserts after the named phase, most recent first, so CR 500.8 ordering comes for free; `advanceStep` pops,
and skip effects filter what is popped. Estimated 400–600 lines and about 30 fields removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 93: replace the added-phase counter fields with a queue of upcoming turn parts. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/game-state.md. Inventory the GameData fields that add, skip or
reorder phases and steps and every card that sets them, and write tests pinning today's order for each combination the
cards can produce, plus a CR 500.8 test with two extra combat phases created after the same phase. Propose the TurnPart
queue and how each effect inserts into it; show me. Then migrate the effects, rewrite advanceStep over the queue and
delete the fields and their resets. Run only the touched test classes by FQCN. Don't commit.
```

---

## 94. "This turn" effect records are thin wrappers that float a static effect

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** 108 effect records end in `ThisTurn`, `UntilEndOfTurn` or `Until(Your)NextTurn`. 100 of them have a dedicated
handler (6,058 lines in all), and 65 of those handlers only call `addFloatingEffect` or `addEffectOnPermanent`. Eleven
have a static twin: `CantBlockThisTurnEffect` / `CantBlockEffect`, `PlayersCantGainLifeThisTurnEffect` /
`PlayersCantGainLifeEffect`, `GrantSubtypeUntilEndOfTurnEffect` / `GrantSubtypeEffect`, `SetCardTypesUntilEndOfTurnEffect`,
`GrantFlashToCardTypeThisTurnEffect`, `DamageCantBePreventedThisTurnEffect`,
`ReduceCastCostForMatchingSpellsUntilEndOfTurnEffect`, …. For example, `CantBlockThisTurnEffectHandler` (140 lines) only
floats a `CantBlockEffect` per subject. Generic wrappers already exist: `ApplyRuleToPermanentEffect(rule, subject,
duration)`, `GrantStaticEffectToPlayerEffect` and `GrantStaticEffectToSourceEffect`.

**Why it matters.** Each wrapper resolves its subjects and durations its own way; `CantBlockThisTurnEffect` rejects any
duration other than end of turn or end of combat. A rule fix to the static effect doesn't reach its "this turn" twin's
handler, and the owner wants single-purpose records folded onto general options.

**Proposed direction.** The static record is the single definition. Resolution uses the generic "apply effect E to subject
S for duration D" wrappers, one for permanents and one for players, with one handler each. Delete the twin records and
their float-only handlers, rewriting their cards. Estimated up to 4,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 94: fold the "this turn" wrapper effects onto the generic apply-static-for-a-duration
wrappers. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/effect-building-blocks.md and
agent-docs/LAYER_SYSTEM.md. List every effect record ending in ThisTurn / UntilEndOfTurn / Until(Your)NextTurn, whether its
handler does more than float a static effect, its static twin if any, and its card count. Show me the list, then fold the
float-only ones in batches onto ApplyRuleToPermanentEffect / GrantStaticEffectToPlayerEffect (extending them if a subject
or duration is missing), rewriting their cards and deleting the records and handlers; update agent-docs/EFFECTS_INDEX.md
and the other agent-docs files that list them. Run the affected card tests by FQCN. Don't commit.
```

---

## 95. Whether an ability can target a permanent is coded in eight places that disagree

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (targeting)

**Problem.** Spells share one check, `TargetLegalityService.checkSpellPermanentTargetableReason`. For abilities, "can this
target this permanent" is coded separately in at least eight places:
- activation (two throw-based blocks in `TargetLegalityService`)
- `isLegalFlagbearerAbilityTarget`
- trigger target choice, `checkTriggeredPermanentTargetableReason` (13 callers: `TriggerTargetCollector`,
  `TriggeredAbilityQueueService`, `StepTriggerService`, `ETBTokenTargetService`, …)
- two resolution rechecks (an inline block and `isBattlefieldTargetLegalOnResolution`)
- the UI and AI list, `ValidTargetService.isValidAbilityPermanentTarget`
- the AI's own `SpellEvaluator.canBeRemovalTarget` and `HardAiDecisionEngine.canEffectRemoveCreature`

The hexproof-from-colour, monocolored and multicolored logic exists four times. `ValidTargetService.isBlockedByHexproofOrGrantedEffect`
re-implements `untargetableReason`. Four private helpers are copied word for word between the two services
(`findSourceChosenSubtype`, `hasCostDerivedManaValueTarget`, `isFlagbearerTarget`, `targetFilterAllowsPlayer/Permanent`).
About 52 `cantBe*` / `hasProtection*` / `hasHexproof*` queries are spread through `GameQueryService`.

**Why it matters.** The copies disagree. The first three are verified in the code:
- **Ability restrictions skipped at trigger target choice.** `checkTriggeredPermanentTargetableReason` checks only
  protection and `untargetableReason`. It never asks `cantBeTargetOfOpponentAbilities` (Shanna, Sisay's Legacy) or
  `cantBeTargetedByAbilityFromCardType`, which resolution does check through `isBlockedByAbilityTargetingRestriction`.
  So an opponent's trigger is offered Shanna and then fizzles.
- **"Hexproof from monocolored / multicolored" not lifted by permanent-hexproof effects.** That check lifts only for
  `ignoresOpponentCreatureHexproof`, while the per-colour check right below it uses `opponentHexproofLifted`, which also
  covers `ignoresOpponentPermanentHexproof`. CR 702.11e says an effect that ignores hexproof also ignores every
  "hexproof from" ability.
- **Exile-target spells always count as castable.** `ValidTargetService.hasValidTargetsForSpell` returns `true` on its
  exile branch whatever the enumeration found.
- **The two resolution rechecks differ.** One applies `isProtectedFromSource` only to ability entries, the other to every
  entry.
- **The source is identified differently at choice time and at resolution.** Resolution uses the granted-ability source;
  choice time looks the colours up by card id.
- **The AI's checks are incomplete.** They ignore Glaring Spotlight, `cantBeChosen`, Shanna and hexproof from
  mono/multicolored, and the Hard AI applies hexproof from colour without checking who controls the target.

**Proposed direction.** One `TargetabilityService.reason(gameData, target, TargetSource)` returning `Optional<GameText>`.
`TargetSource` holds the kind (spell, activated, triggered), the source card, the source permanent with the granted-ability
rule applied, its effective colours, the controller and the filters. Activation, trigger target choice, the UI/AI list,
both resolution rechecks and the AI all call it, and the targetability queries move out of `GameQueryService` behind it.
Pairs with entry 96 and covers the targeting half of entry 79. Estimated 700–1,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 95: one targetability check for spells and abilities, used at choice time, for the target
list, on resolution and by the AI. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/TARGET_PREDICATE_PLAN.md and
agent-docs/architecture/casting-stack.md. First write failing tests: an opponent's triggered ability can't choose Shanna,
Sisay's Legacy as its target; an effect that lets you target an opponent's permanents as though they didn't have hexproof
also lifts "hexproof from monocolored" (CR 702.11e); a spell whose only targets are exiled cards isn't offered when no
exiled card is a legal target. Tabulate the eight ability-target checks and which rules each applies, propose
TargetabilityService and TargetSource, and show me. Then move the callers over one stage at a time (resolution rechecks,
trigger choice, activation, ValidTargetService, AI), deleting the copies and the duplicated helpers. Run only the touched
test classes by FQCN. Don't commit.
```

---

## 96. Legality rules are written twice, once throwing and once returning a reason, and exceptions answer yes/no questions

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (targeting)

**Problem.** `TargetLegalityService` keeps throwing `validateX` methods beside `checkX` / `xReason` / `fitsX` versions of
the same rule: `validatePermanentTargetable` / `untargetableReason`, `validateHexproofFromColor` /
`hexproofFromColorReason`, `validateSpellTargeting` / `checkSpellTargeting`, `validateGraveyardRetargetCandidate` /
`check…`, and six `validateAtMost…` / `fitsAtMost…` pairs. Callers that need a yes/no turn the throwing version into a
boolean:
- `TargetLegalityService.passes(Runnable)` catches `IllegalStateException`; it is used six times.
- `PredicateEvaluationService.validateTargetFilter` throws, and `ValidTargetService.passesTargetFilter`, both resolution
  paths and the AI's `SpellEvaluator` catch it.
- Across the engine services there are 76 `catch (IllegalStateException` sites, 14 of them in `SpellCastingService` and 9
  in `PermanentChoiceSpellHandlerService`.

**Why it matters.** An `IllegalStateException` thrown by a real defect (missing entry, bad state) is silently read as
"not a legal target" or "can't be cast", and shows up as a fizzle or a missing option instead of an error. Each rule exists
twice and the copies drift; the hexproof difference in entry 95 is one.

**Proposed direction.** Every legality rule returns `Optional<GameText>`, and validation becomes
`check(...).ifPresent(reason -> throw …)`. The predicate service gets `matches` / `reason` APIs. Delete `passes(Runnable)`
and the catch-to-boolean wrappers; a catch of `IllegalStateException` that only converts to a boolean is banned by an
architecture test. Estimated 400–600 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 96: make legality rules return reasons, and stop catching exceptions to answer yes/no. Read
AGENTS.md and agent-docs/ARCHITECTURE.md. List every validateX / xReason pair in TargetLegalityService and
PredicateEvaluationService and every catch (IllegalStateException ...) in the engine and AI main sources, classifying
each catch as "converts a rule check to a boolean" or "other". Replace each pair with one reason-returning method plus a
throwing wrapper, delete passes(Runnable), and convert the boolean catches to the reason API; then add an architecture
test banning new boolean catches. Do it alongside or after entry 95 if that is in progress. Run only the touched test
classes by FQCN. Don't commit.
```

---

## 97. About 95 threshold conditions duplicate amounts that already exist

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (conditions and amounts)

**Problem.** `model/condition` has 504 condition records. 95 of them are thresholds (`…AtLeast`, `…AtMost`, `…OrMore`,
`…MoreThan`, `…Count`), about 1,910 lines of records plus their cases in `ConditionEvaluationService`. At least 20 have a
direct twin in `model/amount`:
- `CardsInHand` ↔ `CardsInHandAtLeast` / `…AtMost`; likewise `CardsInLibrary` and `CardsInExile`
- `TotalPower` / `ToughnessOfControlledCreatures` ↔ `ControlledCreaturesTotalPower` / `ToughnessAtLeast`
- `DevotionToColor`, `ColorsAmongControlledPermanents`
- `CreatureDeathsThisTurn` ↔ three separate conditions
- `SpellsCastThisTurn` ↔ `ControllerCastTwo` / `Three` / `FourOrMore…`
- `PermanentCount` ↔ `ControlsPermanentCount` / `…AtMost`, and others

Six `FixedIf*` amounts duplicate `FixedIfCondition` in the other direction. The root cause: `AmountAtLeast` exists, but it
returns false unless there is a resolving stack entry (`ConditionEvaluationService` around line 654), because
`ConditionContext` (957 lines) and `AmountContext` (266 lines) have parallel factories (`forStackEntry`,
`forStaticEffect`, `forCasting`). Player comparisons ("controls more lands than", …) are separate code in about 12
conditions, 6 amounts and 4 `GameQueryService` methods.

**Why it matters.** Twins compute the same number differently. From reading the code, not reproduced:
- In static evaluation, the total-power and total-toughness conditions use `getEffectivePower`, while the amounts use the
  recursion-safe `powerForStaticFilter` / `toughnessForStaticFilter`.
- "Spells cast this turn" is computed three ways. `hasControllerCastAnotherSpellThisTurn` counts a cast X in mana value
  (CR 202.3e); the `…Two/Three/FourOrMore…` queries don't; `AmountEvaluationService.countSpellsCastThisTurn` uses its own
  source-index logic.

Every new "if you have N or more …" card adds a record and a case instead of reusing an amount.

**Proposed direction.** Derive an `AmountContext` from any `ConditionContext`, so `AmountAtLeast` / `AtMost` / `Compare`
work in static, intervening-if, activation and casting contexts. Replace the twins with card-facing factories
(`Conditions.cardsInHandAtLeast(n)`), so the roughly 700 card usages change mechanically (`ControlsPermanentCount` alone is
in 202 card files). Do the same for one "player A's amount compared with player B's" condition. Estimated 1,500–2,500
lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 97: fold threshold conditions onto "amount compared with N". Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/PREDICATES_REFERENCE.md and agent-docs/architecture/effect-building-blocks.md. First
make AmountAtLeast/AtMost/Compare evaluate in every ConditionContext (static, intervening-if, activation, casting) by
deriving an AmountContext, with tests for each context. Then list every threshold condition with an amount twin, note
where the two compute differently (total power in static evaluation; spells cast this turn and cast X), add tests pinning
the rules-correct value, and fold the twins in batches behind factory methods, rewriting cards mechanically and deleting
the records and cases. Update agent-docs that list them. Run the affected card tests by FQCN. Don't commit.
```

---

## 98. Card views still carry the cast-assembly hints only the old client read

**Status:** open · **Found:** 2026-12-19, entry 73b (the client casts through the cast session)

**Problem.** Since entry 73b the client begins every cast with a `BeginCastRequest` and answers the session's prompts,
so it reads of a card view only what picks the way a card is cast (`alternativeCosts`, `adventure`, `grantedAdventure`,
`freeCastOffered`/`freeCastOfferedFaces`, `castPermissions`, `castAsAdventure`, `hasFlashforward`, `libraryOwnerId`,
`hasAlternateCastingCost` and `alternateCostManaCost`). `CardViewFactory` and `GameViewProjectionFactory` still compute
and send about 50 fields that only the deleted client assembly read: `costParts` and each view's `parts`
(`AlternativeCostView`, `CastPermissionView`), `kickerObjects`, `repeatableCostOptions`, `additionalCostAlternatives`,
the `additionalCost*`, `alternateCost*` (but `alternateCostManaCost`), `graveyardCast*`, `additionalBehold*`, `buyback*`,
`kicker*`, `phyrexianMana*`, `modalOptional`/`modalModesMayRepeat`/`modalChoicesEqualX`, `ModalOptionView.targetCount`
and `handOnly`, `AlternativeCostView.faces`, `modalDoubleFaced`, `exileCastCounterCost` and `flashforwardCost`. The
TypeScript `Card` interface still lists them.

**Why it matters.** Each is computed for every card in every state batch (the cost parts and "[A] or [B]" payability
for each hand card), and each is a second statement of cast legality the engine no longer needs anyone to read.

**Proposed direction.** Delete them from `CardView`, its factories and their tests, and from the TypeScript interfaces,
keeping what the way picker, the card display (check `card-display` and the tutorial mock data) and the AI read. Check the
AI and webservice modules for readers first.

**Prompt to start it:**

```
Do refactors-to-do.md entry 98: delete the card-view fields only the old client cast assembly read. Read AGENTS.md and
agent-docs/ARCHITECTURE.md (view immutability). For each field the entry lists, grep the networking, engine, AI,
webservice and frontend main sources (/usr/bin/grep) for readers; delete those with none from CardView, CardViewFactory,
GameViewProjectionFactory and the frontend's websocket.service.ts, and their tests. Run only the touched test classes by
FQCN and the touched frontend specs. Don't commit.
```

---

## 99. Waterbend is the one non-mana cost no `CostHandler` pays

**Status:** open · **Found:** 2026-12-20, closing refactors entry 75 (one activation pipeline)

**Problem.** Every other non-mana cost of a spell, an activated ability or a resolution is judged and paid by its
`CostHandler`, and an activation pays them in one pass (`ActivationCosts.pay`). `WaterbendCost` ("tap any number of
untapped artifacts and creatures you control; each pays for {1}") has none: `AbilityActivationService` checks and pays
it itself (`minimumWaterbendTaps`, `canPayWaterbendMana`, `payWaterbendCost`), choosing the fewest taps that leave a
generic part the pool can pay after the creature-mana taps, and `ActivationCosts` skips it (`paidByRoute`). Casts pay it
in `SpellCastingService` (`paysWaterbend`, `applyWaterbendCost`, `validateExileWaterbendTaps`,
`tapExileWaterbendPermanents`) and resolutions in `ResolutionCostPaymentService.payWaterbend`, each its own way.
`PayMulticoloredSourceManaCost`'s "total of two mana" check also stays in the ability's mana affordability.

**Why it matters.** Four payers of one cost drift, as the other costs did before their handlers: the ability route
picks the taps automatically, while a cast names them; a fix to one (summoning-sick creatures, "can't be tapped") has
to be made four times.

**Proposed direction.** A `WaterbendCostHandler` whose objects are the chosen artifacts and creatures and whose
`validate` asks whether the mana left over is payable given the mana-spend context; ActivationCosts chooses the taps
like any other tap cost (or the request names them), and the cast and resolution routes call the same handler.

**Prompt to start it:**

```
Do refactors-to-do.md entry 99: give WaterbendCost a CostHandler. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
agent-docs/architecture/casting-stack.md ("One handler per cost type", "Every cost is chosen and checked before any is
paid"). Map the four payers (AbilityActivationService.payWaterbendCost and its checks, SpellCastingService's waterbend
methods, ResolutionCostPaymentService.payWaterbend, ActivationCosts.paidByRoute) and the mana-spend context each needs,
then propose the handler and how an activation chooses or is told the taps. Show me the design first. Run the
waterbend card tests and the touched service tests by FQCN only. Don't commit.
```

---

## 100. A permanent spell and an instant or sorcery still pay their costs differently

**Status:** open · **Found:** 2026-12-20, refactors entry 76h (merging the two payment branches)

**Problem.** `SpellCastingService.payTotalCost` pays every spell's total cost, but it still branches on
`permanentSpell` in 17 places, kept so the merge changed no behaviour. Each branch is marked with a comment that cites
this entry. Some are rules bugs:
- **Splice** (CR 702.47a): an instant creature (MB1 Lightning Colt, Visitor from Planet Q) with a card spliced onto it
  gains the text, but its splice cost is never checked or paid.
- **Per-target generic mana** (CR 601.2f, 118.9d): a permanent spell with {X} drops it. An instant or sorcery adds it
  to X.
- **X set by an additional cost**: a permanent spell ignores `AdditionalCostPayment.resolvedXValue()`.
- **Repeatable hand-discard cost** (CR 601.2h, 734.1): an instant or sorcery is never pre-checked for it, so the
  cost can be paid only in part.
- **Converge and colors-spent snapshot**: an instant or sorcery takes it before its checks, assistance taps and
  cost-reduction sacrifices. A permanent spell takes it right before paying mana. CR 702.44a counts the mana spent to
  cast the spell.
- **Target-based reduction check**: a permanent spell asks the cost modifier without kicker or collect evidence.
- **Delve maximum** (CR 601.2f, 702.66a): an instant or sorcery takes it before the sacrifice and counter cost
  reductions. A permanent spell takes it after them but leaves out the per-target generic mana. Neither is fully
  right.

The rest only change which error wins or the order of deferred cost triggers (CR 601.2h lets non-random costs be paid
in any order):
- the imposed-tax check position
- casualty before or after the repeatable costs
- the X life counted in `castLifePayments` and `payAdditionalCosts`
- the kicker and buyback mana folded into a convoke cost in `castLifePayments`
- `clearSpellEntryGrants`
- the cost selection waterbend taps from
- the toughness an alternative cost sacrificed
- creature-spell counters and behold-and-exile, which only creatures have today

Also known from entry 76's survey:
- An instant or sorcery validates its divided-damage and counter assignments only after paying (CR 601.2d, 601.2h).
- A random buyback discard is paid before the non-random costs (CR 601.2h).
- A permanent spell calls `finishSpellCast` without `castModalBackFace`, so a modal double-faced card's back-face
  permanent's cast triggers see its front face.
- An instant or sorcery that stops to ask for its graveyard targets becomes cast later, in
  `completeHandCastAfterGraveyardTargets`, and on that path never logs or reveals the hand card its cast chose for an
  explicit "costs {N} more unless you reveal a [subtype] card" cost (`CastContext.beholdCostRevealedCard`): it passes
  `null`, as the old `GameData` field had been cleared by then. The immediate path reveals it.

`SpellCastingService.stampCast` (refactors entry 76i) stamps both kinds of spell, with `cast.permanentSpell()` guards
that cite this entry:
- Only a permanent spell is stamped with sneak (enters tapped, attacked target), warp, web-slinging, evoke (with prowl
  and spectacle inside the evoke condition), the alternative cost's kind and the cleanup-sacrifice flash flag. Sneak
  instants (TMT techniques), a web-slinging instant (OM1 Spider-Sense) and an evoke instant (YECL Aquatic Subtlety)
  exist.
- Only an instant or sorcery is stamped with the controller its first target fixes (`CONTROLLED_BY_FIRST_TARGET`),
  `castWithAdventure` and the power of what it beheld. It records an alternative cost only when one was paid, with
  prowl and spectacle outside the evoke condition.
- A permanent spell's physical card falls back to the printed card in hand. It records every back face as cast
  transformed, a modal one's too. Its convoking creatures are stamped last, an instant's or sorcery's first.

**Why it matters.** Every one of these lets the same cost behave differently depending on the spell's type, and the
two rules bugs in splice and X are reachable by implemented cards.

**Proposed direction.** One branch at a time:
1. Decide the rules-correct behaviour, with rulings and the CR.
2. Write a failing card test for the kind that is wrong.
3. Drop the `permanentSpell` condition.
4. Move the divided and counter assignment checks before `payTotalCost`.
5. Pay random discards last.

**Prompt to start it:**

```
Do refactors-to-do.md entry 100: remove payTotalCost's permanentSpell branches. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md. List each branch (grep "refactors entry
100" in SpellCastingService) with the rules-correct behaviour (verify every CR number with get_rule) and a card that
shows the difference; show me the list first. Then fix one branch per run with a failing test first, running the
touched card categories in full by FQCN. Don't commit.
```

---

## 101. The AI never casts from a graveyard, exile or the top of a library

**Status:** open · **Found:** 2026-12-20, refactors entry 77 (one cast legality); filed instead of a stage

**Problem.** `CastLegality.legalCasts` now lists every legal cast and land play from the hand, the command zone, a
hand Sen Triplets opens, the graveyard (one `CastOption` per permission route), exile, outside the game and the top
of a library. `CastOption` is immutable and holds no live `Card`, so the AI can keep it across deep copies. But the
AI reads only the hand and commander façades on `GameActionAvailabilityService`. `AiDecisionEngine`, its Easy,
Medium and Hard subclasses and `GameSimulator` have no move that calls `playFlashbackSpell`, `playCardFromExile`,
`playCardFromLibraryTop`, `playGraveyardLand`, `playLandFromExile` or `playLandFromLibraryTop`.

**Why it matters.** An AI with flashback cards, a foretold card, an adventurer on an Adventure, Bolas's Citadel,
Future Sight, Crucible of Worlds or a "you may cast that card" exile permission never uses them. That weakens AI decks
built around those mechanics and leaves the simulator's move list incomplete for MCTS.

**Proposed direction.** The AI iterates `legalCasts` and turns each non-hand `CastOption` into its `CastRequest` and
the matching `GameService` call. The route names the graveyard permission; the zone owner and card id name the
exile or library card. `GameSimulator` generates the same moves. Evaluation scores them like hand casts, plus the
card advantage of casting from a zone other than the hand. Keep the MCTS iteration counts CI-safe.

**Prompt to start it:**

```
Do refactors-to-do.md entry 101: let the AI cast and play lands from the graveyard, exile and the library top through
CastLegality.legalCasts. Read AGENTS.md, agent-docs/ARCHITECTURE.md (AI section, deep copies) and
agent-docs/architecture/casting-stack.md (availability listing entries). Map each CastOption route to the GameService
call and CastRequest it needs, then add the moves to AiDecisionEngine and GameSimulator with tests per zone
(flashback, foretell, Adventure from exile, Bolas's Citadel, Crucible of Worlds). Run the AI module tests and the
touched card tests by FQCN. Don't commit.
```

---

## 102. Availability still writes `GameData` while it only asks

**Status:** open · **Found:** 2026-12-20, refactors entry 77 (stages 77b, 77c, 77f, 77g)

**Problem.** `CastLegality` is meant to be side-effect free, but three paths it reaches still write game state:
- `CastingPermissionService.hasLibraryTopCardFreePlayPermission` ends a Temporal Aperture-style free-play permission
  ("for as long as that card remains on top") lazily, when it is next asked, so `libraryTopCasts` and the view's
  decoration can write it.
- `getCastableExiledCardIds` → `materializeWildcardExileCastPermissions` turns wildcard exile permissions into
  per-card ones whenever availability asks.
- `CastLegality` sets `commandCastPlayerId` / `commandCastCardId` while it judges a command-zone card, inside
  `synchronized(gameData)` with try/finally. `CastingCostService`'s alternative-cost and kicker helpers and
  `ManaSpendRules.castFacts` read the commander tax and the cast zone from those fields.

**Why it matters.** The view projection and the AI ask availability for every recipient and every simulated state. A
write there makes the answer depend on who asked first, can race with the game thread if a caller ever leaves the
lock, and makes AI deep copies diverge from the real game in ways no test sees.

**Proposed direction.**
- End the library-top free-play permission eagerly, at every change of a library's top card.
- Materialize wildcard exile permissions when they are granted or when a card is exiled, not when asked.
- Thread the cast zone through the commander-tax and kicker cost helpers, which takes a zone parameter on about 10
  public `CastingCostService` methods, and delete the scoped write.
- Then add an architecture or unit test that availability leaves a `GameData` snapshot unchanged.

**Prompt to start it:**

```
Do refactors-to-do.md entry 102: make CastLegality's availability side-effect free. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md. Handle the three writes one at a time, each
with a test that legalCasts leaves GameData unchanged (compare a deep copy before and after) and the card tests of
Temporal Aperture-style, wildcard-exile-permission and commander cards in full by FQCN. Don't commit.
```

---

## 103. The live AI pre-fills whole cast requests instead of answering the cast session's steps

**Status:** open · **Found:** 2026-12-21, refactors entry 79 (decision D1)

**Problem.** Since entry 79 the live AI and `GameSimulator` pick every cost object through one `AiCostPlanner`, but
they still reach it in two ways. The simulator begins a cast and answers its steps (`CastStepPolicy` →
`AiCostPlanner.answer`). The live AI plans the whole cast up front in `AiDecisionEngine.buildSpellCastingPlan`,
re-derives the X value, the modes and the cost arithmetic (delve and March counts, convoke sums, Torgaar reductions,
targeting tax), and sends one filled-in `CastRequest`; `castStarted` then checks that the engine took it. Five of those
pre-filled payments (reduction ids, evidence, single and multi discard, behold) are still keyed by
`CastCosts.AdditionalSlot` instead of the cost part's key. Hard re-plans a cast that MCTS already chose instead of
replaying MCTS's X, modes and costs.

**Why it matters.** The AI's mana and count arithmetic is a second copy of what the cast session computes; a change to
cost reduction or payment order reaches the simulator but not the live AI's planning. About 80 mocked `handlePlayCard`
expectations in the AI tests pin the pre-fill shape.

**Proposed direction.** The live AI begins the cast like the simulator and answers each step through
`AiCostPlanner.answer` and `CastStepPolicy`'s target and payment answers; Hard replays the MCTS-chosen steps. Delete
`buildSpellPlayCardRequest`'s cost fields, the AI's delve/March/convoke/reduction arithmetic and `castStarted`.
Rewrite the mocked AI tests against the harness.

**Prompt to start it:**

```
Do refactors-to-do.md entry 103: move the live AI onto the cast session's steps. Read AGENTS.md,
agent-docs/ARCHITECTURE.md (the magical-vibes-ai notes), agent-docs/architecture/casting-stack.md and the memory note on
CI timeouts for Hard AI tests. List every AiDecisionEngine path that sends a filled-in CastRequest and every AI test that
mocks handlePlayCard; propose the stage order and show me. Run only the touched AI test classes by FQCN. Don't commit.
```

---

## 104. The AI's estimates still skip targetability, and ward costs are read twice

**Status:** open · **Found:** 2026-12-21, refactors entry 79 (stages c2c, d1, d2)

**Problem.**
- Entry 79 sent `SpellEvaluator`'s removal score and Hard's `canEffectRemoveCreature` through
  `SpellEvaluator.canTargetWithRemoval` (the engine's `ValidTargetService`). Other `SpellEvaluator` estimates still never
  ask whether the target is legal: permanent steal (`bestTargetCreatureValue`), tap-target value, and the aura and
  damage target estimates. The damage estimate also picks `CreatureOrWarpedCardChoice.best`, which doesn't skip a
  creature that can't be chosen.
- `TriggerIndex.wardCosts` (79d2, a pure read for the AI) repeats about 25 lines of
  `TargetTriggers.collectBecomesTargetOfOpponentCounterTriggers`' filtering, and doesn't cover the collector's ward on
  an Aura's source. A change to ward suppression (Nowhere to Run style) must be made in both.
- `CastCostQuestions.singleObject` lists the spell itself among a behold-and-exile cost's hand candidates when asked
  before the spell moves to the stack; the AI filters it out (`costCandidatesFor`). Check that the engine's own prompt,
  asked after the move (CR 601.2a), never offers it, and drop it from the candidates if a caller can see it.

**Why it matters.** The AI scores spells it can't cast on that target and then fails at the engine; ward drift would
make the AI misprice warded targets.

**Proposed direction.** Route every `SpellEvaluator` target estimate through `canTargetWithRemoval` (rename it to
`canTarget`); have the ward collector build its counter triggers from `TriggerIndex.wardCosts`' filtering so there is
one copy.

**Prompt to start it:**

```
Do refactors-to-do.md entry 104: the AI's remaining target estimates onto the engine's targetability, and one ward-cost
read. Read AGENTS.md and agent-docs/architecture/triggers.md. Each estimate fix gets a failing SpellEvaluatorTest first;
for the ward collector run the ward card tests (grep magical-vibes-card-test for Ward) by FQCN. Don't commit.
```

---

## 105. Card-named interactions still have their own records, handlers and projectors

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices); stage two of entry 80, left open when
stage one landed 2026-12-22

**Problem.** Entry 80 put every `ChoiceContext`, `PermanentChoiceContext` and `MultiPermanentChoiceContext` record
behind one `ChoiceContinuationRegistry` (validate, clear, apply, epilogue). The other `PendingInteraction` kinds still
answer by hand, and many are named after one card: `PlarggAndNassari*`, `BrilliantUltimatum*`, `HostileNegotiations*`,
`Werewhat*`, `DoomsdayChoice`, `AminatousAuguryChoice`, `ForbiddenRitualRepeatChoice`, `LimDulsVault*`,
`TurtlesForever*`, `VerdantMastery*`, … Each has its own `*InteractionHandler`, a projector in the ~1,800-line
`InteractionPromptProjectionRegistry` and `instanceof` cases in `InteractionState.deepCopy`. The opponent-pick
continuations (`ChosenOpponentChoiceContinuation`) still keep five identical `ChooseOpponent*` records that differ only
in what follows the pick.

**Why it matters.** Each handler gets the clear-after-validate order and its ending right or wrong on its own, as the
list, permanent and multi-permanent handlers did before entry 80 (it found four live wedges there).

**Proposed direction.** Fold the card-named records into generic card, pile, order and list shapes whose answers run
through the registry with a continuation per record (or per follow-up), and project them through the generic
projectors. Fold the five `ChooseOpponent*` records into `ChooseOpponentThen` with a follow-up.

**Prompt to start it:**

```
Do refactors-to-do.md entry 105: fold the card-named PendingInteraction records onto generic shapes answered through
ChoiceContinuationRegistry. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/resolution.md (the
choice continuation section). Inventory every PendingInteraction record that is not ColorChoice, PermanentChoice or
MultiPermanentChoice: its handler, projector, deepCopy case, which generic shape it fits, and where its handler clears
before validating. Propose the shapes and the stage order and show me. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 106. Choice answers end in inconsistent ways, and some resume the parked resolution first

**Status:** open · **Found:** 2026-12-22, refactors entry 80 (decisions D3, D4)

**Problem.** Entry 80 moved every list, permanent and multi-permanent choice onto a continuation that names its
`Epilogue`, keeping each ending exactly as it was. Those endings disagree for the same kind of answer:
- `UntapChosenPermanent` ends SBA-keeping-passes but `UntapChosenPermanents` keeps passes without SBA;
  `ReturnTargetPermanentsToHand` keeps passes, `ForcedReturnToHand` runs SBA; resolution-cost payments end S or SP by
  half; Clone's copy choice runs a hand-rolled `performStateBasedActions` then the plain epilogue where an Aura choice
  returns `SBA_MAY_THEN_AUTO_PASS`. About 15 continuations still call `performStateBasedActions` and return
  `MAY_THEN_AUTO_PASS`, which skips the SBA epilogue's suspended-prompt and departure resumption.
- 24 sites resume the parked resolution before the epilogue's prelude, now through
  `InputCompletionService.resumeParkedResolutionThen` (80z). Some do so on purpose (a may ability finishes the
  resolution that asked before other queued "you may"s, CR 603.3); for the rest it was never decided.
- `TriggerTargetQueueSupport.continueQueuedChoices` starts the next queued choice and ends with nothing even when that
  choice asked nothing (a possible stall). `ToymakersTrapEffectHandler.completeGuess` ends with nothing when no
  resolution is parked. `StackResolutionService.resumeWordOfCommandIfReady` repeats ICS's and `SubgameService` calls
  `resolveEffectsFrom` directly, outside the ratchet.
- `CardChoiceHandlerService`'s `hasPreboundTarget` branch is dead: `DiscardFollowUp.thenEffectTargetId` is never set.

**Why it matters.** Whether SBA run, priority passes are kept or the parked resolution resumes before other pending
choices decides when triggers go on the stack and who gets priority (CR 117.5, 603.3, 704.3).

**Proposed direction.** Decide per family which ending the rules call for, with a test for each change; replace the
hand-rolled SBA-then-epilogue with `SBA_MAY_THEN_AUTO_PASS` where equal; decide each `resumeParkedResolutionThen` caller
(resume first, or end through the plain epilogue); end the queue-drain tail through an epilogue when nothing was asked;
delete the dead branch.

**Prompt to start it:**

```
Do refactors-to-do.md entry 106: make choice endings consistent. Read AGENTS.md and agent-docs/architecture/
resolution.md (epilogue kinds, resumeParkedResolutionThen). List every continuation in service/input/choice whose
Epilogue differs from its siblings', every hand-rolled performStateBasedActions followed by an epilogue, and every
resumeParkedResolutionThen caller; for each say which ending CR 117.5, 603.3 and 704.3 call for and which card test
shows the difference. Show me before changing behaviour. Run only the touched test classes by FQCN. Don't commit.
```

---

## 107. Leftovers of the choice continuation migration

**Status:** open · **Found:** 2026-12-22, refactors entry 80 (stages c3–e3)

**Problem.**
- Dead code: `MultiPermanentChoiceContext.SacrificeSelfToDestroy` has no begin site (only its own replay builds it);
  `DestructionSupport.returnPlayerMatchingPermanents`, the only begin of `ForcedReturnToHand`, has no caller, and its
  "return N" has no exact-count `selectionCount`.
- `ProtectionColorChoice` with ARTIFACT or COLORLESS chosen and a non-empty `playerIds` throws a null pointer (no card
  does both today).
- `ReplacementOrderService.answer` can still throw after the clear if the chosen replacement stopped applying between
  prompt and answer.
- `InteractionState.permanentChoiceContext` (the pre-seed slot begin sites copy into `PermanentChoice.context`) can
  outlive one interaction; continuations read only `PermanentChoice.context()`, but the slot still exists.
- `MultiPermanentChoice` records hold `StackEntry`s that `InteractionState.deepCopy` shares with the real game in AI
  simulation copies (only five records are deep-copied).
- The 23 mana-colour records `ChosenManaContinuation` serves differ only in restriction and rider; they could be one
  `RestrictedManaColorChoice` with parameters.
- `InputHandlerEpilogueRatchetTest` doesn't scan the three effect helpers that call `invalidateAllPlayerViews`.
- `ZndrsplatsJudgmentSelection` implements `PermanentChoiceContext` but is never a permanent choice.
- Venture's continuation has no case for the Undercity; check whether a player can be asked to choose it there.
- `CastAnnouncer`'s TARGETS step casts an effect-cast spell with no targets only for card target groups and (since the
  Razor Demon fix) `ReturnTargetCardsFromGraveyardToBattlefieldEffect`. Other "up to N" graveyard effects
  (`ReturnCardFromGraveyardEffect.upTo`, `TargetedGraveyardCardsEffect`) with nothing to target still throw "The spell
  has no legal target" there; one predicate shared with `MayCastHandlerService.choosesUpToZeroGraveyardTargets` should
  cover them all.

**Why it matters.** Dead records and slots invite new code to use them; the deep-copy sharing lets a simulation change
the real game's stack entries.

**Proposed direction.** Delete the dead record and helper (or give `ForcedReturnToHand` its count), fix the null pointer
and the race with tests, drop the pre-seed slot by passing the context at every begin, deep-copy the stack entries,
fold the mana records, widen the ratchet, move `ZndrsplatsJudgmentSelection` out of the sealed hierarchy, and settle the
Undercity question.

**Prompt to start it:**

```
Do refactors-to-do.md entry 107: clean up the choice continuation leftovers. Read AGENTS.md and
agent-docs/architecture/resolution.md. Take the bullets one at a time, smallest first; each behaviour change gets a
failing test first. Run only the touched test classes by FQCN. Don't commit.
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
