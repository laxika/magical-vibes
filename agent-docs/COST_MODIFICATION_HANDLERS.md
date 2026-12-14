# Cast-Cost Modification Handlers (`costmod`)

One-shot reductions use `ReduceCastCostForNextMatchingSpellEffect` (any card predicate), floated by its normal-effect handler until the next matching spell is cast. Its `XValue`, `EventValue` and `DeterminedOnce` amounts are fixed when the one-shot effect resolves ("as this ability resolves", Kaza, Roil Chaser); any other amount is evaluated at cast time (affinity, Saheeli, the Gifted). Its `faceDownOnly` form ignores face-up casts and remains pending until a matching face-down spell is cast. `GameData.recordSpellCast` consumes type-based reductions after a successful matching cast; matching-predicate floating reductions are consumed by `SpellEvents.cast` when the spell is cast.
The same record taxes another player's next spell: `.castBy(Subjects.targetPlayer()).costingMore()` ("the next noncreature spell target opponent casts costs {2} more to cast", Stalwart Realmwarden) floats it measured from that player (`Duration.UNTIL_MATCHING_SPELL_CAST.locked(null, player)`), `CastingCostService` hands its cost handler that player as the source controller (`FloatingContinuousEffect.durationPlayerId()`), and the handler adds the amount instead of subtracting it (a cost increase, CR 601.2f). That player's matching cast uses it up.

`ReduceColoredCastCostForMatchingSpellsEffectHandler` handles battlefield reductions that remove
only matching colored components from a spell's mana cost. Unmatched colored reduction does not
reduce generic mana; Ragemonger uses this for `{B}{R}`.

`ReduceOwnColoredCastCostEffectHandler` is the spell-self counterpart for dynamic colored
reductions. It removes matching colored symbols first, then generic mana if the colored component
is exhausted; Khalni Hydra uses it for one `{G}` per green creature controlled.

Cast-cost modifiers (cost reductions and increases — "this spell costs {2} less", "creatures
you cast cost {1} more", metalcraft/graveyard/opponent-count reductions, etc.) and optional
alternate-cost modifiers, and buyback-cost modifiers are resolved by
one self-contained handler class per effect type in
`magical-vibes-engine/.../service/cast/costmod/` (tests live in
`magical-vibes-application/src/test/.../service/cast/`).

`CastingCostService` is the single source of truth for effective cast cost. Both the UI cost
preview (`GameActionAvailabilityService.getPlayableCardIndices`) and the actual cast-time payment
(`SpellCastingService`) call the same `CastingCostService` methods, which dispatch through the
handler registry — so a cost modifier applies identically in the preview and at resolution.
Never re-add per-effect `instanceof` chains in `GameActionAvailabilityService` or `SpellCastingService`.

"Spells you cast from your graveyard cost {N} less" is `ReduceCastCostForMatchingSpellsEffect(CardTruePredicate, N,
SELF, Zone.GRAVEYARD)`, which reads the cast's source zone. Graveyard cast paths must pass that zone to both
playability previews and actual payment; ordinary hand casts are unaffected.

## Pattern

1. **Package is `costmod`, under `service/cast/`.**
2. **Naming convention.** `<EffectName>Handler` (e.g. `IncreaseSpellCostEffectHandler`).
3. **One `@Component` per handler**, implementing `CostModificationHandlerBean`:
   - `Class<? extends CardEffect> handledEffect()` — the effect type it handles.
   - `boolean onSpellItself()` — `true` when the effect is carried by the spell being cast
     ("this spell costs {1} less per creature in your graveyard"; registered into the registry's
     `spellSelfHandlers` map). `false` (default) when the effect lives on a battlefield permanent
     and taxes/discounts other spells (registered into `battlefieldHandlers`).
   - `int modifyCost(CostModificationContext, CardEffect, CostModificationSource)` — returns a
     **signed generic-mana delta**: positive means the spell costs more, negative means less,
     zero means this occurrence doesn't apply.
   - `appliesAfterOtherCostModifiers()` / `modifyCostAfterOtherModifiers(...)` — use this for a
     floor or other modifier whose result depends on the already-adjusted mana cost. The cast-cost
     service evaluates these handlers after ordinary increases and reductions.
   - `int modifyBuybackCost(CostModificationContext, CardEffect, CostModificationSource)` —
     returns a signed generic-mana delta for an optional buyback cost. It defaults to zero so
     ordinary spell-cost modifiers do not affect buyback.
   - `int modifyAlternateCost(CostModificationContext, CardEffect, CostModificationSource)` —
     returns a signed generic-mana delta only for an effect that names one kind of alternative cost
     (a dash cost, a granted blitz). It defaults to zero. Every alternative cost already reads
     `modifyCost` (CR 118.9d): `CastingCostService.alternativeManaCostChange` for one with mana,
     `handAlternativeCostWithoutManaIncrease` for one without, so an ordinary increase or reduction
     must not override this too, or it is counted twice.
   - `CostModificationContext.paidManaCost` is the mana of the cost the cast pays rather than its
     mana cost ("" for a free cast or a cost without mana; null for the mana cost), read by a
     modifier that depends on the cost the total starts from (a minimum total cost).
   - Constructor-inject `CostModificationSupport`, `GameQueryService`, and/or
     `PredicateEvaluationService` as needed.
4. **Scoping is the handler's responsibility.** Cast the `CardEffect` to its concrete type, then
   use `CostModificationSource` to decide whether it applies:
   - `source.controlledBy(context.castingPlayerId())` — is the source permanent controlled by
     the caster? (Use to skip opponent-only taxes when the caster controls the source, or to
     require self-control for own-cost reductions.)
   - `CostModificationSource.SPELL_ITSELF` (both fields null) is passed for `onSpellItself()`
     handlers, which read the effect off the spell's own static effects (`getStaticEffects()`).
5. **Spring registration only.** Annotate each handler `@Component`. `GameEngineConfig` collects
   all `CostModificationHandlerBean` components after singletons are created and registers them
   into `CostModificationHandlerRegistry` (routing by `onSpellItself()`).

## Spell-self cost reductions: use `ReduceOwnCastCostEffect` — never a per-variant record

"This spell costs {N} less to cast …" reductions are **all** modeled with the single effect
`ReduceOwnCastCostEffect(DynamicAmount amount)` (handled by `ReduceOwnCastCostEffectHandler`,
`onSpellItself() == true`). The handler evaluates the amount through `AmountEvaluationService`
with a cast-time `AmountContext.forCasting(castingPlayerId)` and returns it as a negative
generic-mana delta.

When the oracle wording names a colored mana symbol rather than generic mana, use
`ReduceOwnColoredCastCostEffect(ManaColor, DynamicAmount)`, or `ReduceOwnColoredCastCostEffect("{2}{U}")` for a
fixed reduction that names coloured and generic mana together. Its handler evaluates the amount at
cast time and returns the unit that many times as a colored reduction that spills into generic mana after matching
colored components are exhausted (CR 118.7c).

- **Flat reduction** ("costs {2} less"): `new ReduceOwnCastCostEffect(new Fixed(2))`.
- **"For each …" reduction**: pass a counting `DynamicAmount` — e.g. Ghoultree
  `new CardsInGraveyard(new CardTypePredicate(CREATURE), CountScope.CONTROLLER)`, Blasphemous Act
  `new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.ANY_PLAYER)`.
- **Conditional reduction** ("costs {N} less to cast **if** …"): wrap it in the generic
  `ConditionalEffect(condition, new ReduceOwnCastCostEffect(new Fixed(N)))`. The
  `ConditionalCostModificationHandler` (mirrors `ConditionalStaticEffectHandler`) evaluates the
  `Condition` via `ConditionEvaluationService` against `ConditionContext.forCasting(...)` and, when
  met, delegates to the wrapped effect's registered spell-self handler. Reuse existing conditions
  (`Metalcraft`, `ControlsPermanent`, `OpponentControlsMoreCreatures`, `CardsLeftGraveyardThisTurn`,
  …); add a new `Condition` (sealed permit + `ConditionEvaluationService.isMet`) only for a genuinely
  new game-state check — never a new cost effect.

  Battlefield permanents use the same `ConditionalEffect` wrapper around
  `ReduceCastCostForMatchingSpellsEffect`; `ConditionalBattlefieldCostModificationHandler` evaluates
  the condition against the source permanent and delegates to the wrapped battlefield handler.

**Forbidden:** adding a new `ReduceOwnCastCostIf<Condition>Effect` or
`ReduceOwnCastCostPer<Thing>Effect` record + bespoke handler. Those collapse onto the two shapes
above (amount axis → `DynamicAmount`, condition axis → `ConditionalEffect`). A battlefield-source
effect that filters *which other spells* are discounted is
`ReduceCastCostForMatchingSpellsEffect(CardPredicate, DynamicAmount, CostModificationScope[, Set<Zone>, boolean])` — not a
new record. Its optional source-zone set restricts which cast sources match; Patrician Geist uses
`Set.of(Zone.GRAVEYARD)` with `CardTruePredicate` and `SELF` scope. Heartless Summoning is that effect with a
`CardTypePredicate(CREATURE)` and `SELF` scope; the boolean enables the plot-from-hand-only restriction.
The predicate is judged with the source permanent (its id and card id), so a source-relative predicate reads that
permanent: `CardHasSourceChosenSubtypePredicate` (Herald's Horn, Urza's Incubator), `CardHasSourceChosenNamePredicate`
(Council of the Absolute), `CardSharesCardTypeWithImprintedCardPredicate(true)` (Semblance Anvil: every card exiled
with it). A spell cast face down is judged as a nameless 2/2 creature with no subtypes, and the reduction applies to
an alternative cost too (CR 118.9d).
`ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffect` (Cemetery Prowler) also keeps its own
handler because it counts distinct card types across all cards exiled with its source permanent.

**Exception — target-gated reductions.** Their changes depend on the chosen targets, which the generic
cost-modifier path (and `ConditionContext.forCasting`) does not carry, so they are read outside the handler registry,
as the total cost is determined after targets are chosen (CR 601.2f, 602.2b).

The spell's own "this spell costs {N} less / more to cast if it targets [X]" is one record,
`ModifyOwnCastCostForTargetingEffect(amount, TargetPredicate targets, coloredReduction)`: a signed generic change (and,
for a reduction, optional colored mana: Brush Off's "{1}{U} less"), applied once when any chosen target matches the
cross-kind `targets` (permanent, player, graveyard card or spell), judged with the spell as the source and its caster
as the source's controller ("a Dinosaur you control" is `PermanentControlledBySourceControllerPredicate`). It functions
on the stack (CR 113.6d). One reader, `CastingCostService.ownTargetingCostChange`, serves the reductions
(`computeTargetBasedCostReduction`), the increases (`getTargetBasedCostIncrease`, added by
`getTargetingSpellCostModifier`) and the colored part (`getOwnTargetingColoredReduction`, applied by
`applyColoredManaCostReductions` with the targets). The playability preview (`GameActionAvailabilityService
.canAffordWithTargetingReduction`) tries each legal target, each spell on the stack when the reduction counts a spell,
and the largest legal target set, with this spell's own reductions and the battlefield's together; an increase adds
the cheapest legal target's surcharge (`getMinimumTargetBasedCostIncrease`).

What a battlefield permanent gives other spells and abilities that target something is one record,
`ModifyCostForTargetingEffect(amount, scope, TargetPredicate targetFilter, eachTarget, CardPredicate spellFilter,
ActivatedAbilityKind abilityKind, PermanentPredicate abilitySourceFilter)`: a signed amount, once or for each distinct
counted target (Hinata's ruling), for the scope's spells matching `spellFilter` and/or activated abilities of
`abilityKind` (reductions only) of permanents matching `abilitySourceFilter`. `targetFilter` is a cross-kind
`TargetPredicate` judged with the modifier's permanent as the source (`TargetPredicateEvaluationService`): "this
creature" (`PermanentIsSourcePermanentPredicate`), "enchanted creature" (`PermanentIsHostOfSourceAuraPredicate`),
"enchanted player" (`PlayerEnchantedBySourcePredicate`), `null` for any target. One reader,
`CastingCostService.targetingCostChange`, serves casting (`getTargetingSpellCostModifier`, so the change applies to
alternative costs too: Killian's ruling), activation (`getTargetingAbilityCostReduction`, capped at the ability's
generic mana by `AbilityActivationService`) and the playability preview (`hasTargetingSpellCostReduction` +
`getTargetingSpellCostReduction`, tried by `GameActionAvailabilityService` over each legal target and the largest
legal target set).

## Buyback-cost reductions

Effects that reduce the optional buyback cost, rather than the spell's own mana cost, use a
dedicated battlefield handler and the `CastingCostService.getBuybackCostModifier` channel.
`ModifyKeywordCostEffect(KeywordCost.BUYBACK, -N, ALL)` reduces only the generic mana component of mana buyback costs and
applies to buyback costs paid by every player while its source is on the battlefield. It does not
change discard, life, or sacrifice buyback costs, and it does not reduce the spell's normal cast
cost.

Foretell special-action modifiers use the same battlefield handler registry. A handler may
override `modifyForetellCost` for the generic action cost and
`allowsForetellDuringAnyTurn` for a source-controller timing permission; ordinary spell-cost
modifiers do not affect foretell.

Room-door unlock-cost modifiers use the same battlefield handler registry. A handler may override
`modifyRoomUnlockCost` for the generic mana component of a Room door's unlock cost; ordinary
spell-cost modifiers do not affect Room-door unlocks. `CastingCostService.getRoomUnlockCost` is
the shared path for previews and payment.

Payment replacements that change how a mana cost may be paid, without changing its mana value,
use `CostModificationHandlerBean.applyManaCostPaymentAlternatives` (no handler implements it at present). K'rrik,
Son of Yawgmoth's `PayBlackManaWithLifeEffect` is read by `GameQueryService.canPayBlackManaWithLife` instead.
## Alternate-cost reductions

Effects that change only a named kind of alternate cost, rather than every cost a spell is cast
for, use the `CostModificationHandlerBean.modifyAlternateCost` channel and are included by
`CastingCostService.getAlternateHandCastCostModifier` (through `alternativeManaCostChange`) in both
alternate-cost playability and actual payment. `ModifyKeywordCostEffect.reduceYours(KeywordCost.DASH, N)` reduces only the generic mana component of dash costs
paid by the source permanent's controller; it does not affect ordinary casts, colored mana, or
another player's dash costs.

## Infrastructure

- `cast/CostModificationHandlerBean.java` — interface.
- `cast/CostModificationHandlerRegistry.java` — two maps keyed by effect class
  (`battlefieldHandlers`, `spellSelfHandlers`); `register(...)` routes by `onSpellItself()`.
- `cast/costmod/ReduceOwnCastCostEffectHandler.java` — spell-self handler for
  `ReduceOwnCastCostEffect(DynamicAmount)`; evaluates via `AmountEvaluationService`.
- `cast/costmod/ReduceOwnFlashbackCostEffectHandler.java` — spell-self handler for
  `ReduceOwnFlashbackCostEffect(DynamicAmount)`; reduces generic mana only when `context.flashbackCost()`
  (Visions of Dominance). Cast-from-graveyard by other means (Yawgmoth's Will) is not reduced.
- `cast/costmod/ReduceOwnColoredCastCostEffectHandler.java` — spell-self handler for
  `ReduceOwnColoredCastCostEffect(ManaCost unit, DynamicAmount)`; evaluates via
  `AmountEvaluationService` and returns the unit that many times as a colored reduction.
- `cast/costmod/IncreaseOwnCastCostUnlessRevealSubtypeEffectHandler.java` — spell-self handler for
  `IncreaseOwnCastCostUnlessRevealSubtypeEffect(int amount, CardSubtype)`; returns `+amount` unless the
  caster holds a card of the subtype (other than the spell itself) to reveal from hand (Lorwyn
  "reveal a creature-type card or pay {N}" cycle, e.g. Goldmeadow Stalwart).
- `cast/costmod/ReduceCastCostForMatchingSpellsEffectHandler.java` — battlefield handler for
  `ReduceCastCostForMatchingSpellsEffect(CardPredicate, DynamicAmount, CostModificationScope[, Set<Zone>, boolean, boolean])`; scopes by
  `SELF`/`OPPONENT`/`ALL` (`ALL` = symmetric, every player's matching spells — Arcane Melee), optionally
  restricts by source zone, hand plotting, or face-down casting, matches the spell against the predicate,
  and evaluates the amount with the **source permanent** in the `AmountContext` so `CountersOnSource`
  works ("costs {1} less for each +1/+1 counter on this creature" — Herald of War).
- `cast/costmod/ModifyCastCostForCardsDrawnThisTurnEffectHandler.java` — battlefield handler for
  `ModifyCastCostForCardsDrawnThisTurnEffect(int, boolean)`; matches the spell's card id against
  the per-turn draw-id tracker for the source controller or that controller's opponents, then
  returns the corresponding generic reduction or tax.
- `cast/costmod/ModifyKeywordCostEffectHandler.java` — battlefield handler for
  `ModifyKeywordCostEffect(KeywordCost, int, CostModificationScope)`; each kind contributes only through its own
  channel (`modifyBuybackCost`, `modifyAlternateCost` for a dash spell, `modifyCost` for a flashback cast,
  `modifyMorphCost`, `modifyRoomUnlockCost`), so it never changes an ordinary spell cost. Cycling and ninjutsu are
  read by `CastingCostService.getCyclingAbilityCostReduction` / `getNinjutsuAbilityCostReduction`.
- `cast/costmod/GrantBlitzToSpellsEffectHandler.java` — battlefield handler for
  `GrantBlitzToSpellsEffect`; contributes through `modifyAlternateCost` only for the synthesized
  blitz alternate cast, reducing its generic component by the effect's dynamic amount.
- `cast/costmod/ForetellCostReductionEffectHandler.java` — battlefield handler for
  `ForetellCostReductionEffect(int, boolean)`; contributes through the foretell action-cost and
  any-player-turn channels for the source controller.
- `cast/costmod/ReduceFirstForetellCostEachTurnEffectHandler.java` — battlefield handler for
  `ReduceFirstForetellCostEachTurnEffect(int)`; contributes through the foretell action-cost
  channel only until the source controller has foretold a card during the current turn.
- `cast/costmod/IncreaseSpellCostEffectHandler.java` — battlefield handler for
  `IncreaseSpellCostEffect(CardPredicate, int, CostModificationScope)`, the tax-side mirror of
  `ReduceCastCostForMatchingSpellsEffect`; scopes by the same `SELF`/`OPPONENT`/`ALL` and returns
  `+amount` when the spell matches the predicate. `ALL` = symmetric (Thalia, Chill, Gloom, Feroz's
  Ban, Thorn of Amethyst, Irini Sengir); `SELF` = only the source controller's spells (Derelor:
  black spells you cast cost {B} more, modeled as +1 generic); `OPPONENT` = only their opponents'
  (Aura of Silence). A static `PlayerSubject players` replaces the scope where it is set, judged by
  `SubjectResolutionService.namesPlayer` as the spell is cast: `enchantedPlayer()` (Curse of Silence, with
  `CardHasSourceChosenNamePredicate`), `except(eachPlayer(), activePlayer())` (Defense Grid). It also taxes an
  alternative cost (CR 118.9d). "Until your next turn" taxes float it with
  `GrantStaticEffectToPlayerEffect.untilYourNextTurn` (Elspeth Conquers Death, Tax Collector).
- `cast/costmod/MinimumSpellCostEffectHandler.java` — battlefield handler for
  `MinimumSpellCostEffect(int)`, evaluated after ordinary cost modifiers and active only while the
  source permanent is untapped (Trinisphere uses a minimum of three mana). It judges the cost the
  cast pays (`paidManaCost`: an alternative cost's mana, {0} for a free cast or a cost without mana),
  with the changes the caller prices itself (the chosen targets' taxes) counted before it
  (`CastingCostService.getTotalCostChange`'s `changeOutsideModifiers`).
- `cast/costmod/ConditionalCostModificationHandler.java` — spell-self handler for
  `ConditionalEffect`; evaluates the `Condition` via `ConditionEvaluationService` and delegates to
  the wrapped effect's registered spell-self handler (it injects the registry, like
  `ConditionalStaticEffectHandler` injects `StaticEffectHandlerRegistry`).
- `cast/costmod/ConditionalBattlefieldCostModificationHandler.java` — battlefield handler for
  `ConditionalEffect`; evaluates the condition against the source permanent and delegates to the
  wrapped battlefield cost handler.
- `cast/CostModificationContext.java` — carries the game, caster, spell, cast-mode flags, and source
  zone so modifiers can distinguish hand plots, graveyard casts, and face-down creature spells.
- `cast/CostModificationSource.java` — `record(Permanent sourcePermanent, UUID controllerId)`
  with `SPELL_ITSELF` constant and `controlledBy(UUID)`.
- `cast/CostModificationSupport.java` — `@Component`, shared queries (`sharesCardType`,
  `anyOpponentControlsAtLeastNMoreCreatures`, `countCreaturesControlled`,
  `countCreaturesOnAllBattlefields`, `countCreatureCardsInGraveyard`).
- `cast/CastingCostService.java` — `@Component`, the query facade. Builds a
  `CostModifierSnapshot` (a single pass over battlefield permanents' cost modifiers) and computes
  `getCastCostModifier`, `getBuybackCostModifier`, targeting taxes/reductions, alternative-cost
  affordability, and attack payment amounts.
- `cast/CastingPermissionService.java` — `@Component`, sibling service for casting *permissions*
  (timing/flash, graveyard/library/exile cast permission, spell limits, restrictions, forbidden
  names). Not cost math, but the other half of what used to live in `GameActionAvailabilityService`.
- `service/GameEngineConfig.java` — exposes the registry bean and registers all
  `@Component` cost handlers after singletons are created.
- Tests build the registry via `CostModificationTestRegistry.build(...)`
  (`magical-vibes-application/src/test/.../service/cast/`), mirroring `GameEngineConfig`.

## Adding a new cost-modifier card

Temporary reductions are represented by `ReduceCastCostForMatchingSpellsUntilEndOfTurnEffect`, whose normal-effect handler adds the existing `ReduceCastCostForMatchingSpellsEffect` as an until-end-of-turn floating effect. `CastingCostService` includes active floating cost modifiers in its snapshot so preview and payment use the same result.

One-shot reductions use `ReduceCastCostForNextMatchingSpellEffect`; its floating effect remains visible to both cost previews and payment, then `SpellEvents.cast` removes it after the controller casts a matching spell (or during end-of-turn cleanup if unused).

**First check whether it's a spell-self reduction** ("this spell costs {N} less to cast …"). If so,
use `ReduceOwnCastCostEffect(DynamicAmount)` for generic mana, or
`ReduceOwnColoredCastCostEffect(ManaColor, DynamicAmount)` when the wording names a colored symbol;
optionally wrapped in
`ConditionalEffect`, per the section above. Only the steps below apply to genuinely new *shapes*
(a new battlefield-source tax/discount, or a new `Condition` for the wrapper).

1. Add the effect record in `magical-vibes-domain/.../model/effect/` if it does not exist (or a new
   `Condition` in `model/condition/`, wired into `ConditionEvaluationService.isMet`).
2. Create the handler class in `costmod/` following the naming convention above; decide
   `onSpellItself()` and do the scoping inside `modifyCost`.
3. Register it in `CostModificationTestRegistry.build(...)` so unit tests exercise real dispatch.
4. Add tests in `CastingCostServiceTest` (cost math) and/or a card test (end-to-end).

Verification after adding a handler:

```
./gradlew :magical-vibes-engine:compileJava :magical-vibes-application:compileTestJava
./gradlew :magical-vibes-application:test --tests "com.github.laxika.magicalvibes.service.cast.*"
```

Plus card tests for the relevant effect(s).
