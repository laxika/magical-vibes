# Static Effect Handlers (`staticfx`)

Static/continuous effects (P/T bonuses, keyword grants, conditionals) are resolved by one self-contained handler class per effect type in `magical-vibes-engine/.../service/effect/staticfx/` (the tests live in `magical-vibes-application/src/test/.../service/effect/staticfx/`).

Handlers own the per-effect scope/filter/amount logic; **ordering and precedence across effects is decided by the CR 613 layered pass** (`LayerSystemService` — see `agent-docs/LAYER_SYSTEM.md`, the canonical reference). `GameQueryService.computeStaticBonus()` runs the whole-battlefield pass (layers 4–7d over `CharacteristicState`s, timestamp + dependency ordered), invoking each handler into a `StaticBonusAccumulator` — in layers 5, 6 and 7b the pass harvests the handler's raw output at the effect's own place in the order; after the pass a handler runs again for layers 7a and 7c only — and assembles the finished `StaticBonus` that views and queries consume. A new handler therefore only says WHAT its effect does to WHICH permanents; it must also be classified in `LayerClassifier` (step 3 below) so the pass knows WHEN to apply it.

A **name- or type-changing** effect has no handler here: `LayerSystemService.applyL4Effect` applies it (step 3 of the pass
for a name) and the static bonus reads the finished state. A multi-layer effect (an animation) keeps a handler for its
color, abilities and P/T only.

## Pattern

1. **Package is `staticfx`, not `static`.** `static` is a reserved word and cannot be a package segment.
2. **Naming convention.** The non-self handler is `<EffectName>Handler` (e.g. `StaticBoostEffectHandler`). The self handler inserts `Self` before the trailing `Effect`: `<...>SelfEffectHandler` (e.g. `StaticBoostSelfEffectHandler`). An effect with only a self handler still uses the `SelfEffectHandler` suffix.
3. **One `@Component` per handler**, implementing `StaticEffectHandlerBean`:
   - `Class<? extends CardEffect> handledEffect()` — the effect type it handles.
   - `boolean selfOnly()` — `true` for characteristic-defining / self handlers (registered into the registry's `selfHandlers` map), `false` (default) for broader-scope handlers.
   - `void apply(StaticEffectContext, CardEffect, StaticBonusAccumulator)` — handler body.
   - Constructor-inject `StaticEffectSupport` and/or `GameQueryService` as needed (`@RequiredArgsConstructor`).
4. **Self vs non-self.** An effect with both a self-only bonus and a broader-scope bonus becomes **two** beans (see Metalcraft below).
5. **Spring registration only.** Annotate each handler `@Component` (use an explicit bean name if the class name collides with a `normalfx` handler). `GameEngineConfig` collects all `StaticEffectHandlerBean` components in `afterSingletonsInstantiated()` and registers them into `StaticEffectHandlerRegistry`.

## Infrastructure

- `staticfx/StaticEffectHandlerBean.java` — interface (extends `StaticEffectHandler`).
- `staticfx/StaticEffectSupport.java` — `@Component`, shared helpers (constructor-injects `GameQueryService`).
- `StaticEffectContext.sourceControllerId()` — the source controller supplied by the layered
  battlefield slot or by an entering-permanent query. Source-based handlers consume this value
  directly instead of rediscovering control from battlefield membership, because an entering
  permanent is evaluated before it is inserted into that battlefield.
- `config/GameEngineConfig.java` — component-scans engine packages, exposes registry beans, and registers all `@Component` static handlers after singletons are created.
- `testutil/GameTestDoublesConfig` + `GameTestEngineContext` — card tests load the same `GameEngineConfig` graph via a cached Spring test context.
- `ai/simulation/HeadlessSimulationDoublesConfig` + `HeadlessSimulationContext` — MCTS loads the same engine graph headlessly (no WebSocket broadcasts).

## Dynamic-amount boosts (self and attached scopes)

`BoostEffect.self(DynamicAmount, DynamicAmount)` as a static ability (`addStaticEffect`) is handled by the single
generic `BoostSelfSelfEffectHandler` (selfOnly), which evaluates the amounts via
`AmountEvaluationService` — do NOT add per-derivation `BoostSelfPer*` handlers.

`SetPowerToughnessToAmountEffect(DynamicAmount power, DynamicAmount toughness)` is the
characteristic-defining (`*/*`) counterpart, handled by the single generic
`SetPowerToughnessToAmountSelfEffectHandler` (selfOnly). It evaluates both amounts via
`AmountEvaluationService` on the same `forStaticEffect` context and writes a **base-P/T
override** (CR 613 sublayer 7a): any layer-7b setter (Lignify, Diminish, ...) overrides it in
layer order regardless of timestamps, and a creature that lost all abilities loses its CDA
(Maro under a lose-all is 0/0). It is the one P/T-defining self handler: do NOT add per-derivation ones.

The attached-scope counterpart is `AttachedBoostEffect(DynamicAmount, DynamicAmount, PermanentSubject)`,
handled by the single generic `AttachedBoostEffectHandler` (NOT selfOnly). It gates on
`StaticEffectSupport.namesBeyondSource` with the scope's subject (typically `attached()`),
then evaluates the amounts with the **source** (the Aura/Equipment) as the amount source and its
controller as the amount controller — so `CountScope.CONTROLLER` resolves to the attachment's
controller ("you"/"you control", CR 109.5), not the enchanted/equipped creature's controller. Do
NOT add per-derivation `BoostCreaturePer*` handlers.

`ShrinkEnchantedCreatureEffect(DynamicAmount)` / `ShrinkEnchantedCreatureEffectHandler` is the one
deliberate exception to that "source is the attachment" rule: it gates on `Subjects.attachedCreature()` the
same way, but evaluates the amount with the **enchanted creature** as the amount source and its
controller as the amount controller, because the wordings that need it say "its controller" and
switch on whether *that creature* is attacking (Snowblind). It also floors the toughness reduction
at `toughness - 1`, measuring toughness-so-far as the creature's own effective toughness plus the
bonuses already in the `StaticBonusAccumulator` — never by re-querying `getEffectiveToughness`,
which would recurse into static bonus assembly for the same permanent.

Both evaluate under `AmountContext.forStaticEffect` (static recursion guard). New count sources
become new `model/amount/DynamicAmount` records with a case in `AmountEvaluationService.evaluate`.
Recursion safety in static contexts is two mechanisms working together: while the layered pass
is active, the subtype/color/keyword predicate leaves answer from each permanent's
`CharacteristicState` **as of the layers already applied** (layer N never reads layer ≥N state,
so there is nothing to recurse into — `LayerSystemService.activeStateFor`); the null
`FilterContext` passed in static contexts remains the guard for the leaves the pass does not
manage (power/toughness checks fall back to the permanent's intrinsic pre-switch values instead
of re-entering `computeStaticBonus`). Two permanents counting each other therefore cannot
recurse infinitely, but a static P/T-based filter reads layered-final P/T only OUTSIDE a pass.

## Conditional static effects

Conditional static effects (`ConditionalEffect(condition, wrapped)`) are handled by exactly two
generic handlers — do NOT add per-condition handlers:

- `ConditionalStaticSelfEffectHandler` — `handledEffect()=ConditionalEffect.class`, `selfOnly()=true`.
  Evaluates the condition via `ConditionEvaluationService`, then applies the wrapped effect to the
  source itself via `StaticEffectSupport.applySelfOnlyConditionalStaticEffect` (scope-aware:
  `Subjects.source()`/`Subjects.creaturesYouControl()`/`Subjects.allCreatures()` cover the source, `Subjects.otherCreaturesYouControl()` and
  `Subjects.otherCreatures()` mean "other creatures").
- `ConditionalStaticEffectHandler` — `handledEffect()=ConditionalEffect.class`, `selfOnly()=false`.
  Evaluates the condition, then delegates to the wrapped effect's own registered handler. It runs for every
  permanent assembled, so it judges the condition only when the wrapped effect has a static handler and, for an effect
  on `Subjects.source()` or the attached permanent, when the target is that permanent: a condition that reads the
  board assembles other permanents, and judging it for targets it can't matter to multiplies. A new wrapped effect
  type with such a subject belongs in its `canReachTarget`.

## `StaticEffectSupport` public helpers

- `boolean matchesStaticFilter(StaticEffectContext context, Permanent target, PermanentPredicate filter)`
  — delegates to `PredicateEvaluationService.matchesStaticFilter` (`StaticFilterEvaluator`), which owns the
  recursion-safe evaluation and throws on predicates that have no recursion-safe answer. A `null` filter matches
  everything. The target is separate from the context because a handler may filter permanents other
  than the one being assembled.
- `boolean matchesStaticLeaf(Permanent target, PermanentPredicate leaf)` — for a single predicate the
  handler constructs itself rather than one taken from the card's ability. Same recursion-safe
  evaluation, but it bypasses the CR 613.6 layer-4 verdict memo, which is keyed by filter instance
  and so would hand a locally built component-less record another ability's verdict.
- `boolean names(StaticEffectContext context, PermanentSubject subject, PermanentPredicate filter)` — whether a
  static ability's subject names the context's target (the subject resolver's static entry point asked about one
  permanent, `SubjectResolutionService.names`); a handler passes its effect's `subject()` and never compares
  constants. `namesBeyondSource` is the same for a non-self handler: a `source()` subject is the self handler's. Every
  handler reads the card's subject as it is: whether a set includes the source is the card's choice of subject
  (`allPermanents()` vs `otherPermanents()`, `permanentsYouControl()` vs `otherPermanentsYouControl()`), not a per-verb
  reading.
- `boolean isEffectivelyCreature(GameData gameData, Permanent permanent)` — from the layered state
- `void applySelfOnlyConditionalStaticEffect(StaticEffectContext context, CardEffect wrapped, StaticBonusAccumulator accumulator)`

## Adding a new static effect handler

1. Add the effect record in `magical-vibes-domain/.../model/effect/` if it does not exist.
2. Create the handler class(es) in `staticfx/` following the naming convention above.
3. Register the effect type in `LayerClassifier` (`service/effect/LayerClassifier.java`) with
   the CR 613 layer(s) it contributes to — `LayerClassifierTest` walks every registered handler
   and fails on unclassified effect types. See `agent-docs/LAYER_SYSTEM.md` §7 for the
   classification rules.
4. A handler that calls `addGrantedEffect` or `addNonAbilityEffect` needs `CardEffect.grantedStaticEffectTypes()` on its
   effect, naming the types it grants: `StaticAbilitiesInForce` doesn't look for a granted type nothing names
   (`GrantedStaticEffectTypesTest`).
5. Add card tests covering the static behavior.

Verification after adding a handler:

```
./gradlew :magical-vibes-engine:compileJava :magical-vibes-application:compileTestJava
./gradlew :magical-vibes-application:test --tests "com.github.laxika.magicalvibes.service.effect.staticfx.*"
```

Plus card tests for the relevant effect(s).

## Planar sources

Face-up planar static effects use the existing registry and layers. Use `StaticEffectContext.sourceId()`, `sourceCard()` and `sourceCounterCount()` when a handler can accept a command-zone source. `source()` remains a nullable permanent for permanent-specific operations. See [PLANECHASE.md](PLANECHASE.md).
