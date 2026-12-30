# ARCHITECTURE

The module map and the invariants every engine change must respect. Read this file whole before
changing anything beyond a card class and its test. Then read the topic file for the area you are
changing (table below). Do not read the other topic files.

Gradle multi-module project: a collectible card game with WebSocket-based real-time multiplayer.

## Topic files

Each holds the invariants of one area as short entries (rule, owner, why). The mechanism is in the
Javadoc of the owner class.

| Changing | Read |
|---|---|
| Casting paths, activating abilities from any zone, costs, stack object identity, face-down cards in views, logs and prompts, spell copies, what a stack entry retains | [architecture/casting-stack.md](architecture/casting-stack.md) |
| A new effect or handler, prompts and choice continuations, parked resolutions, the resolution scratchpad | [architecture/resolution.md](architecture/resolution.md) |
| An effect's verb and subject, the rules every handler keeps (face-down reads, batches, APNAP choices), the shared records, costs and steps to reuse | [architecture/effect-building-blocks.md](architecture/effect-building-blocks.md) |
| Replacement and prevention, damage, death replacements, losing the game, token creation | [architecture/replacement-damage.md](architecture/replacement-damage.md) |
| How permanents enter the battlefield | [architecture/entry.md](architecture/entry.md) |
| Triggered abilities, rules events, what a stack entry records about its trigger | [architecture/triggers.md](architecture/triggers.md): 103 KB, grep its ` |
| Turn, dungeon, suspend, face-down exile state; domain events | [architecture/game-state.md](architecture/game-state.md), [DOMAIN_EVENTS.md](DOMAIN_EVENTS.md) |
| Card metadata loading, the card and card-data modules | [architecture/oracle-data.md](architecture/oracle-data.md) |
| Static and continuous effects | [LAYER_SYSTEM.md](LAYER_SYSTEM.md) |
| Who an effect acts on: the subject variants and their resolver | [SUBJECTS_REFERENCE.md](SUBJECTS_REFERENCE.md) |
| Nested games | [SUBGAMES.md](SUBGAMES.md) |
| Planechase | [PLANECHASE.md](PLANECHASE.md) |

**Keeping these short.** An entry is a title and at most three lines: the rule, its owner, why.
How the code does it goes in the owner's Javadoc. When a change makes an entry wrong, replace the
entry; do not append a paragraph. No card lists, no history, no references to plans or their steps.

## Modules

```
application → webservice → {ai, engine, websocket} → {card, networking, card-data} → domain
              ai → engine
              websocket → networking
application → engine, websocket, ai (config @Imports)
```

- **`magical-vibes-domain`**: the domain model (`Card`, `Permanent`, `GameData`, `StackEntry`,
  `ManaPool`, `ManaCost`, the enums) and every `CardEffect` record (`model/effect/`).
- **`magical-vibes-networking`**: WebSocket message records (`message/`), view DTOs (`CardView`,
  `PermanentView`, `StackEntryView`) and their factories, and the `SessionManager` and
  `Connection` interfaces. The engine's `GameViewProjectionFactory` composes the factories into
  player-specific views.
- **`magical-vibes-card`**: an umbrella over `:core` (infrastructure), `:a` … `:z` (cards by first
  letter) and `:shared` (cards constructed by a card of another letter). Letter modules never
  depend on each other. Each card is a `Card` subclass annotated `@CardRegistration`.
- **`magical-vibes-card-test`**: card tests only, one module per letter. Engine, service, layer
  and architecture tests are in `magical-vibes-application`.
- **`magical-vibes-card-data`**: loads Oracle data. `CardRegistry` scans for printings and
  registers what the one `OracleLoader` returns.
- **`magical-vibes-engine`**: the game engine and its Spring wiring (`GameEngineConfig`).
  `GameService` is the protocol-agnostic game-action API; an ability of an object in any zone is activated
  as an `ActivationRequest` (`GameService.activate`) through the `AbilityActivationPipeline`. `GameSetupService` seats players. The
  shared test harness (`GameTestHarness`, `BaseCardTest`) is in `src/testFixtures`.
- **`magical-vibes-websocket`**: `WebSocketSessionManager`, `WebSocketHandler`.
  `WebSocketConnection` turns typed outbound messages into JSON as it writes them.
- **`magical-vibes-ai`**: computer opponents. `AiDecisionEngine` reads live `GameData` and
  `AiGameActions` calls `GameService`; an AI seat is never a transport consumer. The AI picks its
  hand-cast candidates from the engine's `GameActionAvailabilityService.legalHandCasts` (`legalHandCastIds`) and its land
  plays (`legalLandPlays`, sent by `AiGameActions.playLand`) from that and `visibleZoneCasts`, a land in another zone
  before an equal one in hand. Easy and Medium share one priority flow,
  `ScoredAiDecisionEngine` (land, best-scored sorcery-speed cast, best-scored instant, pass), and supply only
  `scoreCast` and `instantWindowOpen`. A live cast from a graveyard, exile or a library top the AI can see is an option
  of `AiDecisionEngine.castableZoneCasts` (the engine's `visibleZoneCasts`), weighed against the hand's casts in one pass
  by its spell's value less what its permission takes beside mana (`ZoneCastValuation`) and begun with `beginZoneCast`;
  the engine asks its steps, answered with the modes and targets a hand cast would plan. Hard times instants and flash cards
  of every zone alike (`tryCastInstantWithTimingEvaluation`).
  **The live AI has one way to cast**: `AiGameActions.beginCast` begins a `CastOption` step by step, and the AI answers
  what the engine asks (`AiDecisionEngine.answerCastSteps`), so up front it names only an alternative cost. A cast from a
  hand (its own, or another player's under Sen Triplets) or the command zone is planned by `buildSpellCastingPlan` /
  `buildCommanderCastingPlan` into a `SpellCastingPlan` (Hard's burn-to-face fills one in itself) and begun by
  `beginPlannedCast`. The AI computes no price: `ai.cost.CastCostChoice`, shared with the simulator, asks the engine
  whether a card can be cast and paid for (`CastLegality`, `CastingCostService.castPayable` for the modes, X and targets
  planned) and picks the cost named, the mana cost before the alternative costs the AI is willing to pay (not morph,
  evoke for mana, emerge, dash...); the largest X is `CastingCostService.greatestX`. One thing the engine's answers leave
  to the AI, how it pays: a pool holds the mana of every option of a source, and of the permanents convoke and improvise
  tap, and the engine lets the last life go for Phyrexian mana. So `CastCostChoice` refuses a cost, and lowers an X, that
  only one of these would pay (`AiCostPlanner.onlySeemsPayable` over `CastingCostService.leastPayment`), or whose
  other costs could only tap or give up the permanents its mana needs (`AiCostPlanner.takesNeededMana`). Policy of its own is an X of at
  least 1 and no larger than useful (`AiManaManager.calculateSmartX`);
  `CastAnnouncement` answers its modes, X, targets, division and creature type as planned, a cast whose planned target is
  no longer offered being given up. A cast Hard's search chose, from any zone, is answered first with the line the search
  settled on (`MCTSEngine.lastBestLine`: face, modes, costs, X, targets), as far as each step offers its answer; the plan
  answers the rest, and all of it when the cast is given up along the line. Its costs are answered by `answerCastCost`, its payment by
  `answerCastPayment`, any other step by the interaction strategies. `settleCast` alone decides whether a cast was made,
  is still being asked (also of an opponent) or was given up; one given up isn't begun again in the same step while the
  battlefield is the same (`wasGivenUp`), and neither is an activation the engine refused (`giveUpAbility`);
  Hard doesn't activate an ability twice from the same position in a step either, as its first activation then changed
  nothing (`ActivationMemory`, asked for the live decision only, not in the search). An action
  the engine refuses is followed by no event, so nothing asks the AI again: `handleInteractionPrompt` then gives the cast
  up or answers with the first of `LastResortAnswers` the engine accepts, with a warning that `FuzzLogWatcher` reports.
  That is no way to answer a prompt: a strategy whose answer was refused is wrong. The X of an activated ability is
  settled with its target and payment (`AiCostPayment.planAbility`) and announced with it. MCTS simulation
  is in `ai/simulation` and plays only on `GameSimulator.copyOf` copies: a copy leaves out the trigger pipeline of the engine
  that runs the live game, and `copyOf` binds the simulator's own (`applyAction` refuses a copy without one); it casts through the engine's cast session (`SimulationAction.BeginCast` from a hand or the
  command zone, `BeginZoneCast` from a graveyard, exile or a library top; land drops stay the live AI's, but for a land on
  top of its library in the way of the next cast), branching on the
  answers to a cast's face, modes, cost way, kicker, buyback, X and targets (`AnswerCastStep`, taken from each prompt's
  legal options) and answering its other steps by `CastStepPolicy`, which takes the objects a cost pays with from
  `ai.cost.AiCostPlanner` (one strategy over the engine's own candidates and bounds, `CostCandidates`, with a
  per-AI `CostValuation` hook); the live AI answers the same cost prompts through it too
  (`AiDecisionEngine.answerCastCost`). `AiCastPayment` pays a cast's payment step and
  Phyrexian mana for both the live AI and the simulator; `AiCostPayment` does it for activated abilities and what a
  question asks for as something resolves, `AiCombatTax` for attacks and blocks. One search, `ManaPaymentPlanner`, says
  whether a cost can be paid and with which mana abilities (`AiManaManager.canPay` and `pay` of a `ManaBill`,
  `tapSourcesPaying` for a cast), so those can't disagree: an AI never judges a pool and then taps. `pay` tells
  `ASKED` when a mana ability asked something of its own; leave the cost to be paid once that is answered. A virtual pool
  that is an upper bound (`ManaPool.isUpperBound`) only suggests a payment, the plan decides. Pool and plan both count the
  mana `PotentialManaService` says an ability makes (`manaOutputs`), with its restriction and riders, so build a payment's
  `ManaSpendContext` from the pool that is judged: it accepts only the restrictions that pool holds. Besides tapping sources the
  plan uses abilities that cost mana, a counter, life or their source, by price: an AI taps before it spends, and
  `PaymentWorth` alone says what each kind of payment may take. The AI judges a mana payment as the engine does: `AiManaManager` takes what
  it pays for (`ManaPaidFor`) and strategies build contexts with `AiGameActions.manaSpendContext`. Which
  permanents the AI may target is the engine's `ValidTargetService` (`AiTargetSelector` picks targets through it;
  every targeted estimate and Hard's blocker removal ask `SpellEvaluator.legalTargets`, which takes the effect whose
  target it is and judges an activated ability's as that ability of its permanent) — never hand-rolled keyword checks; a warded target's cost is `TriggerIndex.wardCosts`. A "choose one"
  ability whose mode is chosen as it is activated is one `AbilityPlay` per mode. An estimate runs in one
  `GameQueryService.withQueryScope`.
- **`@Lazy` between services**: `DirectLazyProxyResolver` (set up in `GameEngineConfig`) injects a class through a proxy
  that calls it directly, and an interface through Spring's reflective one. Inject the class where a service is
  asked often.
- **`magical-vibes-webservice`**: `GameMessageHandler` adapts wire messages to `GameService`
  calls and routes login, lobby, draft and deck messages. Owns the JPA entities and repositories.
- **`magical-vibes-application`**: the Spring Boot composition root (`MagicalVibesApplication`
  imports each module's config) and the runtime DB wiring. Engine and service unit tests live in
  its `src/test`.
- **`magical-vibes-frontend`**: Angular standalone components. `websocket.service.ts` holds the
  TypeScript interfaces and the WebSocket communication; `game.component.ts` is the game UI. Spells are
  cast through the engine's cast session: `cast-choice.service.ts` picks the way a card is cast and sends
  `BEGIN_CAST`, and each choice of the cast arrives as an ordinary interaction prompt (`game-choice.service.ts`)
  whose `cast` names the spell; the client never builds a cast itself. `targeting-choice.service.ts` activates
  abilities.
- **`magical-vibes-e2e`**: end-to-end scenarios only: the real client in two browsers (Playwright) against the real
  application, on a board set up with the engine's `BoardSetup` fixture. Run by its task `e2eTest`, not by `test`. See the
  recipe in [TEST_RECIPES.md](TEST_RECIPES.md).

## Invariants for every change

### Cards freeze once live
A `Card` is shared between the real game and AI simulation copies, so every mutator throws once it joins a game. Runtime state goes on the `Permanent`, the `StackEntry` or `GameData`; a modal cast mutates `Card.createRuntimeCopy()`.
Owner: `Card.freeze()`, `CardImmutabilityArchTest`.
A new `Card` field is also copied in `Card(Card source)` and counted in `CardFreezeTest`. Tests use `TestCards.mutableCard(permanent)`.

### Continuous effects are computed, never stored
Static and floating continuous effects are applied by the CR 613 layered pass and baked into `PermanentView`; nothing writes the result to the `Permanent`.
Owner: `LayerSystemService`, `GameQueryService.computeStaticBonus()`.
The board state is memoized behind a fingerprint: a new game-state input to the layered pass must be added to `LayerSystemService.computeBoardFingerprint`.

### A resolution's lasting change is a floating effect with a `Duration`
An effect a spell or ability makes that lasts ("until end of turn", "for as long as", none stated) is a floating effect with a `Duration`, ended by `DurationClock` on the rules events; a delayed triggered ability is a `TemporaryGlobalTriggeredAbility`. Never a `Permanent` or `GameData` field with a cleanup reset.
Owner: `GameData.addFloatingEffect`, `DurationClock`, `TemporaryGlobalTriggeredAbility`.
Why: a field skips timestamp order (CR 613.7) and needs its own expiry at every moment its duration can end.

### New game state is copied for simulations
`StateCopier` copies the whole game (AI simulations, the start-of-turn snapshot) and single permanents and stack entries (`new Permanent(source)`, `new StackEntry(source)`) from their fields, so a new field, record or collection is copied without writing anything. An object met twice is one object in the copy. Say with `@InCopies` only what the fields can't tell:
- a new class that isn't a record or an enum: `COPIED` if it changes (it then needs a constructor that takes its non-collection final fields, in order), `SHARED` if it never does;
- a field that a copy leaves out (a cache, a callback) or shares, with `why`;
- a `CardEffect` made during the game that holds a permanent, stack entry or entry request: `COPIED`. Other effects, predicates, conditions and amounts are shared and must hold no state.

`SimulationCopyCompletenessTest` fails on a type that says nothing, on an effect that hides state, and on a field the copy loses or shares.
Owner: `StateCopier`, `InCopies`, `SimulationCopyCompletenessTest`.
Why: AI simulations run on copies; shared mutable state leaks a simulated move into the real game.

### New game state starts anew with a restarted turn or game
`GameData.restoreTurnStartSnapshot` (a restarted turn) and `GameData.restartGame` (CR 728) reset every `GameData` field: to its value as the turn began, or to a new game's. A field that keeps its value through one of them says so with `@Survives` and `why`; never clear fields one by one. What a restarted game keeps is the players, who owns which card and which cards are commanders; the cards themselves are gathered with `PhysicalCards.collect` before the restart.
Owner: `Survives`, `KarnRestartGameEffectHandler`, `RestartedStateTest`.
Why: a list of fields to clear is forgotten by the next field, and the new game then inherits counters, designations or effects of the old one.

### A loop of mandatory actions is a draw
`MandatoryLoopService` counts how many stack objects in a row led to one another (`StackEntry.mandatoryDepth`) and draws the game at 500 (CR 104.4b), unless life, cards or permanents were used up meanwhile. Every `GameService` decision but passing priority starts the count again (`Guard.PASS`), so a new command that is a form of passing must carry that guard.
Owner: `MandatoryLoopService`.
Why: two passing players, or two AIs, never get out of such a loop.

### Everything random comes from the game's own source
Shuffles, coin flips, dice and picks at random are drawn from `GameData.random` (`shuffle`, `flipCoin`, `rollDie`, `pick`, `pickSome`), and what is picked from has a fixed order: players from `orderedPlayerIds`, never `playerIds`, a hash set. Never `ThreadLocalRandom`, `new Random()` or `Collections.shuffle`. An AI copy gets a source of its own, or it would foresee the real game. The seed is only ever in the server's log and configuration (`magicalvibes.game.seed`), never in a message.
Owner: `GameRandom`, `GameSeeds`, `Determinizer`, `GameRandomArchTest`.
Why: a game can be played again from its seed, and a test decides the next result (`GameTestHarness.forceCoinFlips`, `forceDieRolls`, `forcePlanarDie`, `forcePicks`, `seed`).

### Thread safety
`GameData` uses `ConcurrentHashMap`. Every `GameService` command runs through its private `act` (or `actInCombat`), inside the mutation coordinator's action, which holds the `GameData` monitor; the command's guards (status, priority, whose decision it is) are checked there, so a validation check never runs outside the monitor. Queries take a plain `synchronized(gameData)` block. `GameMutationBoundaryRatchetTest` enforces it.
Owner: `GameService`.

### Views are immutable; the domain model is not mutated for serialization
View records are built by the factory services. Derive one `CardView` from another with `view.toBuilder().component(x).build()`, never by re-listing the components in `new CardView(...)`.
Owner: `CardViewFactory`, `PermanentViewFactory`.
Why: a re-listed constructor call silently drops the next component added to the record.

### Player text names objects by reference, rendered at the edge
Text a player reads that can name a card, spell or permanent (prompts, option labels, errors, log lines, the board's effect sources) is `GameText` holding references from `FaceDownVisibility` (`ref`, `exiledRef`, `descriptionRef`), never a `String` built from `getName()`. It is rendered for its reader only where it leaves the engine, so a face-down object is named only to the players who may look at it (CR 708.5, 708.6).
Owner: `GameText`, `FaceDownVisibility`, `PlayerTextArchTest`. Details in [architecture/casting-stack.md](architecture/casting-stack.md).

### A legality rule returns its reason
A rule that says whether an action is legal is one `check…` method returning `Optional<GameText>`: why not, or empty when it is legal. A command throws it with `GameActionException.throwIfPresent`; a yes/no question (what is offered, the AI, a dry run) reads `isEmpty()`. Never answer a question by catching the exception. Programmer errors (a malformed effect, an unknown cost form) still throw, and stay visible.
Owner: `GameActionException`, `LegalityExceptionArchTest` (which names the few catches that aren't questions, with a reason).
Why: a catch that means "not legal" also hides every defect that throws.

### Saturating arithmetic
Power, toughness, damage and life are `int`. Where a value can grow without bound (doubling, multipliers, sums), use `SaturatingMath` so it clamps instead of wrapping.
Owner: `SaturatingMath` (domain `model/`).
A saturated value is no longer exact under later arithmetic; that deviation is accepted.

### No method is too long to be compiled
HotSpot never compiles a method of more than 8,000 bytes of bytecode, it stays interpreted for good. In a switch over a sealed type a case of more than a few lines calls a method of its own, named for the type.
Owner: `CompilableMethodsArchTest`, without exceptions; conditions and permanent predicates have an evaluator with its own switch for each of their families.
Why: one more case took the amounts and the card predicates over the limit unnoticed, and every AI search paid for it.

### Jackson 3
Import `tools.jackson.databind.ObjectMapper`, not `com.fasterxml`.

### Frontend signals
`game = signal<Game | null>(null)`, updated by spread and `game.set()`. WebSocket messages arrive through RxJS Subjects.

## Testing

Card tests are in `magical-vibes-card-test/{letter}/src/test/java/.../cards/{letter}/CardNameTest.java`
(project `:magical-vibes-card-test:{letter}`). They extend `BaseCardTest` and declare every card
class they construct with `@CardUsed`, which preloads those cards' Oracle sets and is the list of
names a "choose a card name" prompt offers beyond the cards in the game (`DeclaredCardNameCatalog`;
the application offers every implemented card). The harness
(`GameTestHarness`, `BaseCardTest`, `FakeConnection`, `TestGameRegistry`) is in
`magical-vibes-engine/src/testFixtures` and is shared with the AI tests. The testing rules are in
`AGENTS.md`.
