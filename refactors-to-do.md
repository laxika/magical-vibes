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

## 108. One Hard AI search iteration costs about 0.5 s of CPU, against the 18-28 ms its Javadoc assumes

**Found:** 2026-12-24, while measuring the simulation copy (entry 92)

`MCTSEngine.DEFAULT_TIME_BUDGET_MS` says 2,500 ms "buys roughly 90-140 iterations per decision". On the board of
`MCTSBenchmarkTest` (22 permanents, five root actions), one thread on a loaded machine, main at 1220e847821 took 437-855 ms of CPU
per iteration in seeded searches of 20, and finished 24-32 iterations in 15 s once warm. At that rate a 2.5 s decision gets about five
iterations. The run used the test harness's engine (`HeadlessSimulationContext`), not a running server, and nobody measured
when it became slow.

The copy of the game isn't the cause (under 0.1 ms). In 25 stack samples of one run, 24 were in `GameSimulator.applyAction`; nine were in
`LayerSystemService.beginPass`, seven in `GameQueryService.computeStaticBonus`, seven in `StateBasedActionService`. That is
too few samples to name the cause.

**Likely direction:** profile a search with JFR first (a real server's configuration too), then compare with older commits to see
whether one change did it.

---

## 110. Two AI estimates still judge targets without the engine's targetability

**Found:** 2026-12-24, refactors entry 104

**Problem.** `SpellEvaluator` scores targeted power/toughness boosts and +1/+1 counter spells by the AI's creatures without
asking `legalTargets`, so a creature no such spell can target still gives them a value. The estimate of an activated
ability judges its targets with the ability's source card, not as the ability of its permanent, so a "can't be the target of
abilities" rule is read as if a spell asked.

**Proposed direction.** Pass `legalTargets` the kind of source (`TargetabilityService.activatedAbility` for abilities) and
let the boost and counter branches take their best creature from `bestTargetValue`.

Likewise `AiDecisionEngine.hasMustBlockIfAbleRequirement` keeps a yes/no copy of `GameQueryService.mustBlockRequirementCount` (entry 89).

---

## 111. One "redirect the next damage" effect instead of a shield record per wording

**Found:** 2026-12-24, after the preventions became one effect.

`SourceDamageRedirectShield` (Harm's Way, Shining Shoal), `SourceKeyedRedirectShield` (Aegis of Honor, Harsh Judgment), `PlayerNextDamageRedirectShield`, `CreatureDamageRedirectShield` and `SourcePermanentAndControllerNextDamageRedirectShield` each have their own pool rule and their own recipient and source checks. `DamageMatch` + `DamageMatcher` already judge which damage is meant for every prevention; a floating `RedirectDamageEffect(DamageMatch, PreventedAmount, destination)` could reuse both and the float's duration.

---

## 112. Pricing a hand card swaps the player's hand while it is priced
**Found:** 2026-12-24, making cast availability side-effect free.
`CastingCostService.getCastCostModifier` puts a hand without the card into `gameData.playerHands` (and drops `layeredBoardCache`) while it
prices the card, because the spell has left the hand by then, and restores both under the game's lock. The last write an availability question
makes. Likely fix: let hand-size readers take "cards that count as gone" through the query scope instead of the live list.

---

## 113. An attack declaration is judged by three judges, and the last two don't know the restrictions the first weighs

**Found:** 2026-12-25, block requirements get one judge (R89); read from the code; the stuck declaration reproduced.

`CombatAttackService.declareAttackers` counts most attack requirements in one search (`validateMaximumAttackRequirements`,
`AttackRequirementBranching`, CR 508.1d), then runs two checks of its own kind each: `validateAttackTogetherRequirements` ("if a creature
attacks, this creature attacks if able": Ekundu Cyclops, Viashino Bey, War's Toll, Magnetic Web) and `validateOpponentRequiredAttackTargets`
("attack with at least one creature" / "attack you or a planeswalker you control": Seeker of Slaanesh, Trove of Temptation).
- Each refuses by itself, so a declaration can be refused although it obeys as many requirements as possible: a requirement of one kind can
  only be traded for one of another kind inside the search (a creature that must attack player A while Trove names B; one attacker allowed).
- `enforcedOpponentRequirementTargets` asks only whether some creature can attack for free, not whether a declaration within the restrictions
  exists. With Trove against exactly two Orcish Conscripts ("can't attack unless at least two other creatures attack") both are attackable,
  every non-empty attack is illegal and the empty one is refused: the player has no accepted declaration.
- The refusal messages of the search name an index ("Creature at index 3 must attack this combat"), not the creature.

**Refactor.** Give the search both kinds: "at least one creature attacks one of these targets" is one more unit of gain on the first attacker
into those targets (a parallel arc), and "if a trigger creature attacks, X attacks" is a requirement that is obeyed while no trigger creature
attacks, so it needs a branch on whether one does. Count each as `BlockRequirements` in `CombatBlockService` does, build the message from the
better declaration, delete both checks, and compare the verdicts with a brute-force count on small random boards as `RandomBlockBoard` does.
Not done with R89: the conditional kind changes the branching and has rulings of its own (four cards), so it is not small.

---

## 114. ReturnTargetEquipmentFromGraveyardAndAttachToCreatedTokenEffect is a returned card attached to the triggering permanent

**Found:** 2026-12-25, entry 86 stage 0. `ReturnCardFromGraveyardEffect.attachTo(Subjects.triggering())`, which Forum Filibuster uses, may already say the same thing: a targeted Equipment returned with `attachTo` attaches without a prompt unless `attachOptional` is set (Magnetic Snuffler). Not done here; compare its "up to one" target and its attachment check with the handler's before folding.

---

## 115. "Can't be the target of ... this turn" still has a record of its own

**Found:** 2026-12-25, while checking which records ending in "until end of turn" were left.

`GrantTargetingRestrictionToTargetUntilEndOfTurnEffect` (AutumnsVeil, DisplayOfDominance, VeilstoneAmulet,
VinesOfVastwood) is a static effect, a subject and a duration. Its handler floats `GrantNonAbilityEffectEffect`, which
the layered pass hands to `TargetabilityService` and to the client's ability list with the static restrictions. To drop
it, let the one-target form be `ApplyRuleToPermanentEffect` and the sets `GrantStaticEffectToPlayerEffect` with a
subject on the restriction (as `CantBlockEffect` has), and have `TargetabilityService` and `GrantedAbilityViewFactory`
read the floats too; `FloatedRuleFixingService` then writes "your opponents" (`withOpponentsOf`) into the rule. Saves
about 100 lines and costs a second reader in each place.

---

## 116. The AI's mana payment doesn't know mana abilities that have another cost than tapping

**Found:** 2026-12-25, refactors entry 103.

`PotentialManaService` counts abilities that cost mana or remove a counter (Terrarion, Crystalline Crawler), which
`AiManaManager.canPay` and `tapSourcesPaying` never use. The AI therefore leaves out a kicker, or taps more creatures for
convoke, where a player could pay with those permanents, and gives up a spell only they could pay for.

The simulator has the same gap one step on: when a mana ability it activates for a cast asks a question of its own (Evendo
Brushrazer's "sacrifice a land"), `CastStepPolicy` answers the payment step with nothing and that line ends, so the search
doesn't see casts paid that way. The live AI answers the question and then pays.

---

## 118. Only some triggers accept an ability's own target filter, though every one would read it

**Status:** open · **Found:** 2026-12-26, entry 86's stage 6, from reading the code after a token's trigger lost its filter

**Problem.** `TriggeredAbility.requireTargetFilterReader` throws for `withTargetFilter(...)` on any trigger but six kinds (casting, "you gain life", "you draw",
"when you cycle this card", "whenever a creature dies", "your upkeep"). Its reason was that only those collectors read the filter. Now
`TriggeredAbilityStackService.abilityEntry` puts it on the entry of every matched ability, and `TriggerTargetLegality.instructionsOf` reads it from there.
The Javadoc of `LifeTriggers.trigger` still says that it throws on such a filter; it doesn't.

**Why it matters.** An ability without a card of its own (a created token's, a granted one) can't say what it targets where it is declared.
`CreateTokenEffect.tokenTargetFilter` therefore means two things: what an Aura token enchants, and what any other token's triggered abilities target
(Gwaihir, Greatest of the Eagles; The Coming of Galactus), which `TokenCardFactory` has to bind to them. A token with two abilities that target differently can't be written.

**Proposed direction.** Remove the guard and its five tests in `TriggeredAbilityTest` (check first that no ability reaches the stack past `abilityEntry`: delayed and
made abilities set their own). Let the two tokens use `withTargetFilter`, and let `CreateTokenEffect` refuse a target filter on a token that isn't an Aura.

---

## 119. The largest evaluators are always interpreted: their switch methods are too long for HotSpot to compile

**Status:** open · **Found:** 2026-12-26, entry 97's stage 5a, from JFR profiles of the AI search and the class files (`javap -c`)

**Problem.** HotSpot never compiles a method of more than 8,000 bytes of bytecode (`DontCompileHugeMethods`, on by default; not to be changed by a JVM flag).
Such a method runs in the interpreter forever, in production too. All there are in domain, engine and ai (main f4662ef6b7d; `java
~/.cache/mv-refactor/scratch/R97/huge/Huge.java 8001 <module>/build/classes/java/main ...` lists them in seconds):

| method | bytes | reached by the AI search (JFR, boards with threshold creatures, 86,049 samples) |
|---|---|---|
| `PredicateEvaluationService.matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)` | 19,014 | yes, 127 samples; more on boards whose effects filter permanents |
| `ConditionEvaluationService.isMet(.., Integer)`, since entry 97 `isMetByType` | 18,091 | yes, the hottest: 6,989 samples in the method itself (8%), 19,575 with what it calls |
| `LibraryChoiceHandlerService.handleLibraryCardChosen(GameData, Player, int, boolean)` | 13,825 | no |
| `CardSubtype.<clinit>` | 11,408 | no, runs once: leave it |
| `AmountEvaluationService.evaluate`, since entry 97 `evaluateByType` | 8,970 | 6 samples before entry 97's stage 5a, 7,077 (8%) once thresholds were amounts |
| `PredicateEvaluationService.matchesCardPredicateInternal` | 8,027 | yes, 7,859 samples in the method itself (9%), most for a null filter |

What it costs, by a probe with a 290-case switch over record types (`huge/Sw2.java`): JIT as in production, interpreted 185-215 ns a call, the same switch
compiled 5-22 ns, a front of three `instanceof` 3 ns; with the test JVMs' C1 only 280-430, 143-255 and 5 ns.

Entry 97 gave `isMet` and `evaluate` such a front (`AmountComparison`; `Fixed`, `CardsInGraveyard`, `PermanentCount`): what the static abilities of a board ask in
every assembly. Every other condition, amount and predicate still enters an interpreted switch. Keep the fronts short: they are no place for each new type.

**Proposed direction.** `matchesCardPredicateInternal` (27 bytes over) and `evaluateByType` (970 over; `SourcePower`, `ManaSpentToCast`, `TurnsBegunSinceForetell`,
`SourceIntensity` have the longest bodies) come under the limit by moving a few case bodies into methods. `isMetByType` (about 450 cases) and
`matchesPermanentPredicate` don't: the bare cases alone come near or over 8,000 bytes, so they need sealed families of the condition and predicate types, with one switch per
family that stays exhaustive (a `default` would lose the compile error for a forgotten type). `matchesCardPredicate` should also answer a null filter before
the switch. An architecture test over the class files that fails for any method over the limit (but `CardSubtype.<clinit>`) keeps it so: both amounts and card
predicates crossed it unnoticed. Measure with `tools/cpucost` on boards that use what is changed; the standard boards hide it.

---

## 120. The layer pass of a board with leveler creatures seems to cost more than twice a normal one, perhaps in the dependency trials

**Found:** 2026-12-26, refactors entry 97 stage 5b, measuring the seeded AI search (150 iterations a seed) on a board with a Student of Warfare and a Knight of Cliffhaven on
each side: on main and on the branch alike the test's three warm-up searches had not finished after 13 CPU minutes, when I stopped the run, where the same board with Baloth Pup and Ainok Artillerist instead needs about 110 s a search. A single stack
dump showed `computeBoardState` -> `applyLayer6` -> `orderByDependency` -> `dependencyRelation` -> `trial` -> `applyStaticInstanceViaHandlers`; one sample, so the cause is a guess until it is profiled.

**Problem.** `LayerSystemService.orderByDependency` finds dependencies (CR 613.8) by applying each effect of a layer against trial states of the others, so its cost grows with the
square of the effects in the layer. A leveler has two or more keyword effects in layer 6 for itself alone.

**Proposed direction.** Profile it with JFR, then skip the trials of pairs that cannot depend on each other: effects whose condition and affected permanents read nothing the
other changes (a counter threshold with a grant to its own source reads no keyword).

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
