package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.LoseSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.SelfOutsideBattlefieldCreatureEffect;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypesToSelfEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AllLandsAreCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.AnimateNoncreatureArtifactsEffect;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesTypeEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.PayRansomEffect;
import com.github.laxika.magicalvibes.model.effect.ShareLoyaltyAbilitiesWithOtherPlaneswalkersEffect;
import com.github.laxika.magicalvibes.model.effect.HaveFullTextOfTopCreatureCardInGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAllCreatureTypesToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenSubtypeToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenBasicLandTypeToOwnLandsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardStaticEffect;
import com.github.laxika.magicalvibes.model.effect.WrappedStackStaticEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.ErrataCreatureTypeForMatchEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseAllCreatureTypesEffect;
import com.github.laxika.magicalvibes.model.effect.LoseAllLandTypesEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseDevotionEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.LosesStaticAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PrimevalCounterEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.NonbasicLandsBecomeTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveAllLandwalkAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveAllProtectionUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveProtectionFromColorUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SameAbilityPart;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.SetNameEffect;
import com.github.laxika.magicalvibes.model.effect.SetChosenNameAndCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkersWithLoyaltyBecomeCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.effect.SetCreatureTypesToImprintedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.SetCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.StaticEffectTypes;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.layer.Layer;
import com.github.laxika.magicalvibes.model.layer.ModifierLine;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.DependencyFootprint.BoardTable;
import com.github.laxika.magicalvibes.service.effect.staticfx.GrantTriggeredAbilityEffectHandler;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * The CR 613 layered computation engine (see {@code agent-docs/LAYER_SYSTEM.md}).
 *
 * <p>Current migration state: the whole-battlefield pass runs real CR 613 semantics for
 * <b>layer 4</b> (types), <b>layer 5</b> (colors), and <b>layer 6</b> (ability adding/removing) —
 * one {@link CharacteristicState} per permanent, effects collected from every source (static
 * abilities, floating effects) and applied across the whole board in CDA-first, then timestamp
 * order (CR 613.2b/613.7, battlefield-position fallback for equal timestamps). <b>Layer 3</b>
 * (text changes, CR 612) is applied at collection time: each source's {@code TextReplacement}s
 * rewrite the color and basic-land-type words of the effect instances that source contributes
 * (via {@link TextChangeTransformer}), and rewrite the source's own printed land types and
 * protection colors when its state is seeded — so layers 4-7, protection, and mana abilities
 * all see the rewritten text. Layer 5/6 static
 * effects are applied by invoking their legacy staticfx handlers into a throwaway accumulator and
 * harvesting the result into the states, so all scope/filter logic stays in one place; the
 * static-bonus assembly then suppresses those handlers' layered outputs (they are "managed") and
 * merges the finished states into the {@code StaticBonus}. <b>Sublayer 7b</b> (base P/T setting)
 * is resolved by {@link #applyLayer7b}: every setter — static, floating one-shot, animation,
 * permanent exchange — applies in one timestamp order and the per-component winner lands in
 * {@code LayeredBoardState.basePt7b}, which the assembly merges over the 7a/intrinsic base.
 * <b>Sublayer 7d</b> (P/T switching) is resolved by {@link #applyLayer7d}: the parity of the
 * active floating switch effects per permanent lands in {@code LayeredBoardState.switchedPt7d}
 * and {@code GameQueryService} swaps the finished 7a-7c values (CR 613.4d). Sublayers 7a/7c
 * still run through the legacy {@code StaticBonusAccumulator} in
 * {@link GameQueryService#computeStaticBonus}, with scope and filter checks reading the layered
 * states via {@link #activeStateFor} while a pass is active.
 *
 * <p>Unmanaged layer 5/6 sources (conditional wrappers) keep their legacy additive
 * behavior: their grants union in on top of the layered result, outside timestamp order.
 *
 * <p><b>Dependency (CR 613.8)</b> overrides timestamp order within layers 4, 5, and 6: before a
 * layer's non-CDA instances apply, {@link #orderByDependency} trial-applies each ordered pair
 * whose {@link DependencyFootprint}s overlap onto {@link RecordingCharacteristicState} copies and
 * compares the per-permanent operation fingerprints — effect A depends on effect B when applying B first changes whether A exists
 * (its source's abilities are gone, see {@link #staticSourceAbilitiesGone}), what A applies to,
 * or what A attempts to do. Dependent effects apply after what they depend on (topological
 * order, timestamp tie-break); the effects of a dependency loop apply in timestamp order, before the effects
 * waiting for the loop (CR 613.8b).
 * See agent-docs/LAYER_SYSTEM.md "Dependency" for the algorithm and its limits.
 */
@Component
public class LayerSystemService {

    private static final Set<CardSubtype> BASIC_LAND_SUBTYPES = EnumSet.of(
            CardSubtype.SWAMP, CardSubtype.ISLAND, CardSubtype.FOREST,
            CardSubtype.MOUNTAIN, CardSubtype.PLAINS);

    /** Land types represented in the {@code CardSubtype} enum. */
    private static final Set<CardSubtype> LAND_SUBTYPES = EnumSet.copyOf(CardSubtype.landTypes());

    /** Planeswalker types represented in the {@code CardSubtype} enum. */
    private static final Set<CardSubtype> PLANESWALKER_SUBTYPES = Set.copyOf(CardSubtype.planeswalkerTypes());

    /** Battle types represented in the {@code CardSubtype} enum (CR 205.3q). */
    private static final Set<CardSubtype> BATTLE_SUBTYPES = EnumSet.of(CardSubtype.SIEGE);

    /** Each class of subtypes by the card types it is correlated with (CR 205.3d). */
    private static final Map<Set<CardType>, Predicate<CardSubtype>> SUBTYPES_BY_CARD_TYPES = Map.of(
            Set.of(CardType.CREATURE, CardType.KINDRED), CardSubtype::isCreatureType,
            Set.of(CardType.ARTIFACT), CardSubtype.artifactTypes()::contains,
            Set.of(CardType.PLANESWALKER), PLANESWALKER_SUBTYPES::contains,
            Set.of(CardType.LAND), LAND_SUBTYPES::contains,
            Set.of(CardType.ENCHANTMENT), CardSubtype.enchantmentTypes()::contains,
            Set.of(CardType.BATTLE), BATTLE_SUBTYPES::contains);

    private static final ThreadLocal<Pass> ACTIVE_PASS = new ThreadLocal<>();

    /**
     * Evaluates scope filters of layer-4 effects against the in-progress states. Injected lazily:
     * the evaluation service depends on {@code GameQueryService}, which depends on this service.
     */
    @Autowired
    @Lazy
    private PredicateEvaluationService predicateEvaluationService;

    /**
     * The legacy staticfx handlers, reused by the layer 5/6 passes to compute one effect's
     * per-target contribution (scope matching, filters, chosen-color/parity lookups) into a
     * throwaway accumulator. Injected lazily: handlers depend on {@code GameQueryService}.
     */
    @Autowired
    @Lazy
    private StaticEffectHandlerRegistry staticEffectRegistry;

    /**
     * Used by the layer-7b pass to gate March of the Machines' MV-based base P/T off for
     * artifacts that animate themselves (conditional self-animations like Rusted Relic).
     * Injected lazily: {@code GameQueryService} depends on this service.
     */
    @Autowired
    @Lazy
    private GameQueryService gameQueryService;

    /** Evaluates dynamic amounts on floating continuous effects during the layered pass. */
    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    /**
     * Evaluates the conditions of the conditional wrappers admitted to the layer-4 pass (see
     * {@link #admitsConditionalWrapper}), against the states as of the instances applied so far.
     * Injected lazily: the evaluation service depends on {@code GameQueryService}, which depends
     * on this service.
     */
    @Autowired
    @Lazy
    private ConditionEvaluationService conditionEvaluationService;

    /**
     * Judges whether a static ability's subject names a permanent (the resolver's static membership check). Injected
     * lazily: the resolver depends on {@code GameQueryService}, which depends on this service.
     */
    @Autowired
    @Lazy
    private SubjectResolutionService subjectResolutionService;

    /** The creature and land reads of the static membership check while the pass applies its layers. */
    private final SubjectResolutionService.StaticReads typeLayerReads = new TypeLayerReads();

    /**
     * The type-changing decision one layer-4 effect made for one permanent, expressed as the
     * legacy accumulator operations to replay during static-bonus assembly. Membership was
     * decided against the characteristic states <em>as of the effect's own application</em>
     * (CR 613.7 ordering) — re-evaluating the effect's filter against the finished states would
     * let self-referencing filters negate their own output (e.g. Bludgeon Brawl's
     * "each non-Equipment artifact is an Equipment").
     */
    public record L4Contribution(List<CardSubtype> grantedSubtypes, boolean subtypeOverriding,
                                 boolean landSubtypeOverriding, CardType grantedCardType,
                                 CardSupertype grantedSupertype, boolean cardTypeOverriding,
                                 List<CardType> overriddenCardTypes) {

        public L4Contribution {
            grantedSubtypes = grantedSubtypes == null ? List.of() : List.copyOf(grantedSubtypes);
            overriddenCardTypes = overriddenCardTypes == null ? List.of() : List.copyOf(overriddenCardTypes);
        }

        public L4Contribution(List<CardSubtype> grantedSubtypes, boolean subtypeOverriding,
                              boolean landSubtypeOverriding, CardType grantedCardType,
                              CardSupertype grantedSupertype, boolean cardTypeOverriding) {
            this(grantedSubtypes, subtypeOverriding, landSubtypeOverriding, grantedCardType,
                    grantedSupertype, cardTypeOverriding, List.of());
        }

        /** Single-subtype contribution. */
        public L4Contribution(CardSubtype grantedSubtype, boolean subtypeOverriding,
                              boolean landSubtypeOverriding, CardType grantedCardType,
                              CardSupertype grantedSupertype, boolean cardTypeOverriding) {
            this(grantedSubtype == null ? List.of() : List.of(grantedSubtype), subtypeOverriding,
                    landSubtypeOverriding, grantedCardType, grantedSupertype, cardTypeOverriding);
        }

        /** Additive / subtype-only contribution (no card-type override). */
        public L4Contribution(CardSubtype grantedSubtype, boolean subtypeOverriding,
                              boolean landSubtypeOverriding, CardType grantedCardType,
                              CardSupertype grantedSupertype) {
            this(grantedSubtype, subtypeOverriding, landSubtypeOverriding, grantedCardType,
                    grantedSupertype, false);
        }

        /** Multi-subtype land-type setter (Lush Growth). */
        public L4Contribution(List<CardSubtype> grantedSubtypes, boolean subtypeOverriding,
                              boolean landSubtypeOverriding) {
            this(grantedSubtypes, subtypeOverriding, landSubtypeOverriding, null, null, false);
        }

        /** @param keepsSupertype whether no later effect took the granted supertype away again (CR 613.7) */
        void replay(StaticBonusAccumulator accumulator, boolean keepsSupertype) {
            for (CardSubtype grantedSubtype : grantedSubtypes) {
                accumulator.addGrantedSubtype(grantedSubtype);
            }
            if (subtypeOverriding) {
                accumulator.setSubtypeOverriding(true);
            }
            if (landSubtypeOverriding) {
                accumulator.setLandSubtypeOverriding(true);
            }
            if (grantedCardType != null) {
                accumulator.addGrantedCardType(grantedCardType);
            }
            if (grantedSupertype != null && keepsSupertype) {
                accumulator.addGrantedSupertype(grantedSupertype);
            }
            if (cardTypeOverriding) {
                accumulator.setCardTypeOverriding(true);
            }
            if (!overriddenCardTypes.isEmpty()) {
                accumulator.setGrantedCardTypes(overriddenCardTypes);
            }
        }
    }

    /**
     * The finished layered board computation: per-permanent characteristic states, the resolved
     * land-type override per permanent (drives the land's intrinsic mana ability per CR 305.7),
     * the permanents each multi-layer static animation ({@link AnimateNoncreatureArtifactsEffect},
     * {@link PlaneswalkersWithLoyaltyBecomeCreaturesEffect}) turned into creatures in layer 4, per effect
     * instance ({@code staticAnimations}: its layer 6 and 7b parts apply to that same set, CR 613.6), the recorded
     * per-target decisions of the purely-type-changing effects the pass took over from the
     * legacy handlers (identity-keyed by effect instance), the layer 5/6 effect instances whose
     * color/ability outputs the pass applied in timestamp order ({@code managedL56Effects} —
     * their legacy handlers run with layered outputs suppressed during assembly), the ids of
     * permanents whose layer 5/6 characteristics were modified ({@code l56Touched} — vetoes the
     * assembly's {@code StaticBonus.NONE} early-out), the timestamp-resolved sublayer-7b
     * base P/T per permanent ({@code basePt7b} — merged over the 7a/intrinsic base by the
     * assembly; also vetoes the early-out), and the permanents with an ODD number of active
     * sublayer-7d switch effects ({@code switchedPt7d} — the assembly's P/T swap flag; also
     * vetoes the early-out).
     */
    /**
     * The layer-7b (base P/T setting) result for one permanent: the last-applied value per
     * component after all 7b entries were applied in CR 613.7 timestamp order. A {@code null}
     * component was not set by any 7b entry (a power-only exchange leaves toughness to the
     * earlier layers / intrinsic base).
     */
    public record BasePt(Integer power, Integer toughness) {
    }

    public record LayeredBoardState(Map<UUID, CharacteristicState> states,
                                    Map<UUID, List<CardSubtype>> landTypeOverrides,
                                    Map<CardEffect, Set<UUID>> staticAnimations,
                                    Set<CardEffect> managedL4Effects,
                                    Map<CardEffect, Map<UUID, L4Contribution>> l4Contributions,
                                    Map<PermanentPredicate, Map<UUID, Boolean>> l4FilterVerdicts,
                                    Set<CardEffect> managedL56Effects,
                                    Set<UUID> l56Touched,
                                    Map<UUID, BasePt> basePt7b,
                                    Set<UUID> switchedPt7d,
                                    Map<UUID, List<ModifierLine>> provenance,
                                    Map<UUID, List<GrantedEffectAttribution>> grantedEffectProvenance,
                                    Map<UUID, Integer> devotionModifiers,
                                    Set<UUID> selfInflictedLoseAll) {

        /** Records one display-only attribution line for the given permanent — which source
         *  contributed which keyword/base-P/T/switch during this pass. Written at the layer
         *  6/7b/7d application sites (a pure function of the same fingerprinted inputs as the
         *  rest of the board, so caching the board caches the provenance with it); read only
         *  by {@code GameQueryService.explainStaticBonus} for the client's hover breakdown. */
        public void recordProvenance(UUID targetId, ModifierLine line) {
            if (line.isEmpty()) return;
            provenance.computeIfAbsent(targetId, id -> new ArrayList<>()).add(line);
        }

        /** Records which continuous-effect source granted one non-keyword ability. The effect
         *  stays engine-internal; view construction later formats only effects that survive in
         *  the final layered state. */
        public void recordGrantedEffect(UUID targetId, GameText source, CardEffect effect) {
            grantedEffectProvenance.computeIfAbsent(targetId, id -> new ArrayList<>())
                    .add(new GrantedEffectAttribution(source, effect));
        }

        /** Drops ability attribution removed by a layer-6 "loses all abilities" effect. */
        public void clearGrantedEffects(UUID targetId) {
            grantedEffectProvenance.remove(targetId);
        }

        /** The permanents the given multi-layer static animation instance turned into creatures in
         *  layer 4 (CR 613.6: its later-layer parts apply to exactly these). A {@link ConditionalEffect}
         *  around the animation and the animation it wraps name the same instance, so the static-bonus
         *  assembly, which hands the wrapped effect to its handler, finds the set too. */
        public Set<UUID> animatedBy(CardEffect effect) {
            return staticAnimations.getOrDefault(staticAnimationKey(effect), Set.of());
        }

        /** Records that the given multi-layer static animation instance animated the permanent in layer 4. */
        public void recordStaticAnimation(CardEffect effect, UUID permanentId) {
            staticAnimations.computeIfAbsent(staticAnimationKey(effect), key -> new HashSet<>()).add(permanentId);
        }

        private static CardEffect staticAnimationKey(CardEffect effect) {
            return effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
        }

        /** True if the layer-4 pass owns this effect's application — the legacy static handler
         *  must be skipped and {@link #replayL4Contribution} used instead. */
        public boolean isManagedL4(CardEffect effect) {
            return managedL4Effects.contains(effect);
        }

        /** True if the layer 5/6 pass applied this effect's color/ability contribution — the
         *  legacy handler must run with layered accumulator outputs suppressed. */
        public boolean isManagedL56(CardEffect effect) {
            return managedL56Effects.contains(effect);
        }

        public boolean hasL4Contribution(CardEffect effect, UUID targetId) {
            Map<UUID, L4Contribution> perTarget = l4Contributions.get(effect);
            return perTarget != null && perTarget.containsKey(targetId);
        }

        /** Replays the layer-4 pass's decision of the given effect for the given permanent
         *  (no-op when the effect did not apply to it). */
        public void replayL4Contribution(CardEffect effect, UUID targetId, StaticBonusAccumulator accumulator) {
            Map<UUID, L4Contribution> perTarget = l4Contributions.get(effect);
            if (perTarget == null) return;
            L4Contribution contribution = perTarget.get(targetId);
            if (contribution != null) {
                CharacteristicState state = states.get(targetId);
                contribution.replay(accumulator, state == null || contribution.grantedSupertype() == null
                        || state.hasSupertype(contribution.grantedSupertype()));
            }
        }
    }

    /**
     * One in-flight layered computation for a {@code GameData}. Registered on a ThreadLocal
     * <em>before</em> the board is computed so nested {@code computeStaticBonus} calls made by
     * handlers during the layer 5/6 passes reuse the in-flight board (reading the states as of
     * the layers applied so far) instead of starting a recursive pass. The bonus memo is only
     * consulted once the board is finished ({@code boardReady}) — mid-pass results reflect
     * partially applied layers and must not be cached.
     */
    public static final class Pass {
        private final GameData gameData;
        private final Pass parent;
        private Set<UUID> excludedProtectionSourceIds = Set.of();
        private PermanentSlot enteringSlot;
        private final HandView handView;
        private LayeredBoardState board;
        private boolean boardReady;
        private final Map<Permanent, GameQueryService.StaticBonus> bonusMemo = new IdentityHashMap<>();
        private final Map<UUID, GameQueryService.StaticBonus> preliminaryBonusMemo = new HashMap<>();
        private final Map<Permanent, ControlledStaticEffects> activeStaticEffectsMemo = new IdentityHashMap<>();
        private final Map<Object, Boolean> boardScanMemo = new HashMap<>();
        private GameQueryService.StaticSources staticSources;
        private StaticEffectTypes staticEffectTypes;
        private Map<Long, LayeredBoardState> nestedBoards;
        private ControllerIndex controllerIndex;
        private int controllerLookups;

        /** {@code handView} is what this pass assumes about hands itself; it keeps what an enclosing pass assumes. */
        private Pass(GameData gameData, Pass parent, HandView handView) {
            this.gameData = gameData;
            this.parent = parent;
            this.handView = handView != null ? handView : handViewOf(parent, gameData);
            if (parent != null && parent.gameData == gameData) {
                this.controllerIndex = parent.controllerIndex;
            }
        }

        public LayeredBoardState board() {
            return board;
        }

        /** The game state this pass is computing for — the {@code GameData} the ambient
         *  {@link #activePass()} hook's callers need in order to ask a layered query. */
        public GameData gameData() {
            return gameData;
        }

        public boolean isBoardReady() {
            return boardReady;
        }

        /** The permanent this pass previews on the battlefield before it enters, or {@code null}. */
        public Permanent enteringPermanent() {
            return enteringSlot == null ? null : enteringSlot.permanent();
        }

        /**
         * Finished bonuses keyed by the queried object, not its id: a last-known-information
         * snapshot ({@code GameData.leavingTogether}) shares its permanent's id but
         * assembles on its own, so one must never be handed the other's bonus.
         */
        public Map<Permanent, GameQueryService.StaticBonus> bonusMemo() {
            return bonusMemo;
        }

        /**
         * Memo for the P/T-only bonus {@code GameQueryService} builds when a static filter asks
         * for the layer-7 numbers of the permanent whose assembly is already running. Kept apart
         * from {@link #bonusMemo}: that answer is computed with the P/T leaves forced onto their
         * board-derived fallback, so it is authoritative for power and toughness only and must
         * never be handed out as the permanent's real {@code StaticBonus}.
         */
        public Map<UUID, GameQueryService.StaticBonus> preliminaryBonusMemo() {
            return preliminaryBonusMemo;
        }

        /**
         * The active static effects of {@code permanent} under {@code controllerId}, computed by {@code compute} the
         * first time this pass is asked and answered from the memo after: a scan that judges every permanent's static
         * abilities (an activation tax, a lock, a cost reduction) judges each one once per pass however many scans run
         * in it. Memoized only once the board is finished, like {@link #bonusMemo}, and on the same terms: the queries of
         * a pass change nothing the static abilities' conditions read. Keyed by the queried object, as a last-known
         * snapshot shares its permanent's id, and by the controller it is judged for.
         */
        public List<CardEffect> activeStaticEffects(Permanent permanent, UUID controllerId,
                                                    java.util.function.Supplier<List<CardEffect>> compute) {
            if (!boardReady) {
                return compute.get();
            }
            ControlledStaticEffects memo = activeStaticEffectsMemo.get(permanent);
            if (memo != null && Objects.equals(memo.controllerId(), controllerId)) {
                return memo.effects();
            }
            List<CardEffect> effects = List.copyOf(compute.get());
            activeStaticEffectsMemo.put(permanent, new ControlledStaticEffects(controllerId, effects));
            return effects;
        }

        /**
         * The answer to a yes/no question about the whole board ({@code key} names it: "does any permanent have this
         * static ability", "have graveyard cards lost their abilities"), computed by {@code compute} the first time this
         * pass is asked and answered from the memo after: a per-permanent or per-card loop that asks it each time walks
         * the board once per pass instead of once per item. Memoized only once the board is finished, like
         * {@link #bonusMemo}, and on the same terms: the queries of a pass change nothing the scan reads. A pass nested in
         * this one starts its own memo, as it may see a previewed state.
         */
        public boolean boardScan(Object key, java.util.function.BooleanSupplier compute) {
            if (!boardReady) {
                return compute.getAsBoolean();
            }
            Boolean memo = boardScanMemo.get(key);
            if (memo != null) {
                return memo;
            }
            boolean answer = compute.getAsBoolean();
            boardScanMemo.put(key, answer);
            return answer;
        }

        /**
         * The types of static effect the whole board can answer for, collected by {@code compute} the first time this
         * finished pass is asked: a question about a type no object has or grants needs no walk of the battlefields.
         * Memoized on {@link #boardScan}'s terms.
         */
        public StaticEffectTypes staticEffectTypes(java.util.function.Supplier<StaticEffectTypes> compute) {
            if (staticEffectTypes == null) {
                staticEffectTypes = compute.get();
            }
            return staticEffectTypes;
        }

        /**
         * The static-ability sources every static-bonus assembly of this pass reads, collected by {@code compute} the
         * first time an assembly asks and handed to every later one: what they are does not depend on the permanent
         * being assembled, so a pass that assembles for every permanent collects them once instead of walking the
         * battlefields and graveyards per permanent. Memoized only once the board is finished, like {@link #bonusMemo},
         * and on the same terms: the queries of a pass change nothing the collection reads. When {@code verify} is set
         * (test JVMs run with {@code -DverifyStaticSourceCache=true}) every hit collects again and throws if the two
         * differ, so a scope that changes the game state under a cached collection fails instead of reading stale sources.
         */
        public GameQueryService.StaticSources staticSources(
                java.util.function.Supplier<GameQueryService.StaticSources> compute, boolean verify) {
            if (!boardReady) {
                return compute.get();
            }
            if (staticSources == null) {
                staticSources = compute.get();
            } else if (verify) {
                GameQueryService.StaticSources fresh = compute.get();
                if (!fresh.equals(staticSources)) {
                    throw new IllegalStateException("The static-ability sources changed inside one layered pass:"
                            + " a query scope changed the game state an assembly reads (cached "
                            + staticSources.entries().size() + " sources, now " + fresh.entries().size() + ")");
                }
            }
            return staticSources;
        }

        /**
         * A finished board a pass nested in this one computed for the game state {@code fingerprint} names, for the next
         * nested pass that sees the same state: a fresh pass over a previewed state (a spell leaving its hand while its
         * cost is judged) starts nested in a scope that may preview many such states, and those that agree on every input
         * the board reads share one board instead of each computing it. Lives as long as this pass, whose scope changes
         * nothing, so only previews of that one state are ever compared.
         */
        LayeredBoardState nestedBoard(long fingerprint) {
            return nestedBoards == null ? null : nestedBoards.get(fingerprint);
        }

        void rememberNestedBoard(long fingerprint, LayeredBoardState nested) {
            if (nestedBoards == null) {
                nestedBoards = new HashMap<>();
            }
            nestedBoards.put(fingerprint, nested);
        }

        /**
         * The controller of the battlefield permanent {@code permanentId}, the player whose battlefield holds it, from an
         * index of every battlefield built once a pass has asked {@link #CONTROLLER_INDEX_THRESHOLD} times (building it
         * costs about as much as that many searches, so a pass that asks a few questions keeps searching) and shared with
         * the passes nested in it. Each answer is checked against the battlefield it names, so a permanent that
         * moved or entered after the index was built is never given a stale controller: {@code null} tells the caller to
         * search the battlefields itself, as it does for an id that isn't on the battlefield.
         */
        public UUID controllerOf(UUID permanentId) {
            if (controllerIndex == null) {
                if (++controllerLookups < CONTROLLER_INDEX_THRESHOLD) {
                    return null;
                }
                controllerIndex = ControllerIndex.of(gameData);
            }
            return controllerIndex.controllerOf(gameData, permanentId);
        }
    }

    /** {@code playerId}'s hand as a pass sees it, over what {@code outer} says of the other hands; see {@link #handOf}. */
    private record HandView(UUID playerId, List<Card> cards, HandView outer) {
    }

    /** What the nearest of {@code pass} and the passes around it that is for {@code gameData} assumes about hands. */
    private static HandView handViewOf(Pass pass, GameData gameData) {
        while (pass != null && pass.gameData != gameData) {
            pass = pass.parent;
        }
        return pass == null ? null : pass.handView;
    }

    /**
     * The cards in {@code playerId}'s hand, for whatever judges a value, condition or filter: the live hand, or the hand
     * the question being answered on this thread assumes ({@link #beginPassWithHand}: a spell whose cost is determined
     * has left the hand it is cast from). A reader that goes to {@link GameData#playerHands} instead counts a card that
     * is no longer there ({@code HandReadArchTest}). Not to be changed.
     */
    public static List<Card> handOf(GameData gameData, UUID playerId) {
        for (HandView view = handViewOf(ACTIVE_PASS.get(), gameData); view != null; view = view.outer) {
            if (view.playerId.equals(playerId)) {
                return view.cards;
            }
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        return hand == null ? List.of() : hand;
    }

    /** How many controller questions a pass answers by searching before it builds its {@link ControllerIndex}. */
    private static final int CONTROLLER_INDEX_THRESHOLD = 16;

    private record ControlledStaticEffects(UUID controllerId, List<CardEffect> effects) {
    }

    /** Where each battlefield permanent was when the index was built: its controller and its position there. */
    private record ControllerIndex(Map<UUID, Slot> slots) {

        private record Slot(UUID playerId, int index) {
        }

        static ControllerIndex of(GameData gameData) {
            Map<UUID, Slot> slots = new HashMap<>();
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                if (battlefield == null) continue;
                for (int i = 0; i < battlefield.size(); i++) {
                    slots.putIfAbsent(battlefield.get(i).getId(), new Slot(playerId, i));
                }
            }
            return new ControllerIndex(slots);
        }

        UUID controllerOf(GameData gameData, UUID permanentId) {
            Slot slot = slots.get(permanentId);
            if (slot == null) return null;
            List<Permanent> battlefield = gameData.playerBattlefields.get(slot.playerId());
            if (battlefield == null || slot.index() >= battlefield.size()
                    || !battlefield.get(slot.index()).getId().equals(permanentId)) {
                return null;
            }
            return slot.playerId();
        }
    }

    /**
     * Ambient hook: the layered pass running on this thread, or {@code null} outside a pass.
     * The {@code GameData}-taking overload is the one rules code should use; this form exists
     * for the recursion-safe filter leaves, which are reached through handler call chains that
     * no longer carry the game state (see {@link #activeStateFor}, same rationale).
     */
    public static Pass activePass() {
        return ACTIVE_PASS.get();
    }

    /**
     * True while any pass on this thread is still building its board. Half of the ambient
     * recursion-safety signal read by {@link GameQueryService#isStaticEvaluationActive()}: until
     * the board is finished there are no layer-7 numbers and only partially applied layer-4/5/6
     * states, so a layered query asked from inside the build would answer from a board that does
     * not exist yet — or start a second pass to build one.
     *
     * <p>The whole parent chain is walked, not just the innermost pass: a nested pass opened
     * mid-build finishes its own board while the outer build is still in flight.
     */
    public static boolean buildingBoard() {
        for (Pass pass = ACTIVE_PASS.get(); pass != null; pass = pass.parent) {
            if (!pass.boardReady) return true;
        }
        return false;
    }

    /** Returns the active pass for the given game state on this thread, or {@code null}. */
    public Pass activePass(GameData gameData) {
        Pass pass = ACTIVE_PASS.get();
        return pass != null && pass.gameData == gameData ? pass : null;
    }

    /**
     * The memoized finished board for one {@code GameData}, stored in the opaque
     * {@code GameData.layeredBoardCache} slot and valid while the structural fingerprint of
     * every input the pass reads still matches (see {@link #computeBoardFingerprint} and
     * agent-docs/LAYER_SYSTEM.md "Board cache"). Immutable entry, published by a volatile
     * write; a finished {@link LayeredBoardState} is never mutated again, so it is safe to
     * share across queries and threads. AI simulation copies get a fresh {@code GameData}
     * whose slot starts {@code null} — real game and simulation never share a board.
     */
    private record BoardCache(long fingerprint, LayeredBoardState board, List<ConditionVerdict> verdicts) {
    }

    /** What the finished board said about the condition of a conditional static ability of {@code sourceId}. */
    private record ConditionVerdict(UUID sourceId, CardEffect effect, boolean met) {
    }

    /** {@code -DverifyConditionBoardStability=true} (set for the test JVMs) judges the condition of every conditional
     *  static ability the pass applies again on each reuse of a board, and throws when one changed: it read something
     *  {@link #computeBoardFingerprint} doesn't hash. */
    private static final boolean CONDITIONS_VERIFIED = Boolean.getBoolean("verifyConditionBoardStability");

    /** Escape hatch: {@code -DdisableLayerBoardCache=true} turns the cross-query board cache
     *  off (every external query recomputes the board — the pre-cache behavior). Also used by
     *  {@code LayerPassBenchmarkTest} to measure before/after from one build. */
    private static final boolean CACHE_DISABLED = Boolean.getBoolean("disableLayerBoardCache");

    /** Escape hatch: {@code -DdisableLayerDependencyPruning=true} trial-applies every pair of a
     *  layer's instances in {@link #orderByDependency}, not only those whose footprints overlap. */
    private static final boolean DEPENDENCY_PRUNING_DISABLED = Boolean.getBoolean("disableLayerDependencyPruning");

    /** {@code -DverifyLayerDependencyPruning=true} (set for the test JVMs) also trial-applies pruned pairs, as
     *  {@link DependencyPairSample} picks them, and throws when one is a dependency. */
    private static final boolean DEPENDENCY_PRUNING_VERIFIED = Boolean.getBoolean("verifyLayerDependencyPruning");

    /**
     * Registers a pass for the given game state on this thread and provides its layered board:
     * reused from the {@code GameData}-level cache when the board fingerprint is unchanged
     * since the last computation, or from a board an earlier pass nested in the same enclosing
     * pass computed for that fingerprint ({@link Pass#nestedBoard}), recomputed (and cached)
     * otherwise.
     */
    public Pass beginPass(GameData gameData) {
        return beginPass(gameData, Set.of());
    }

    /** Computes attachment legality without the protection the exempt permanents {@code sourcePermanentIds} grant. */
    public Pass beginPassWithoutProtectionFrom(GameData gameData, Set<UUID> sourcePermanentIds) {
        return beginPass(gameData, sourcePermanentIds);
    }

    private Pass beginPass(GameData gameData, Set<UUID> excludedProtectionSourceIds) {
        return beginPass(gameData, excludedProtectionSourceIds, null, null);
    }

    /**
     * Evaluates continuous effects on a permanent entering under {@code controllerId} without placing it on the
     * battlefield (CR 614.12): what applies to it applies in the pass's board, its own static abilities among it, and a
     * lookup by its id finds it ({@link #findEntering}). It isn't there yet for what those effects count, so no scan of
     * the battlefields has it.
     */
    public Pass beginPassWithEnteringPermanent(GameData gameData, UUID controllerId, Permanent permanent) {
        return beginPass(gameData, Set.of(), new PermanentSlot(controllerId, permanent, Integer.MAX_VALUE), null);
    }

    /** What {@code mapper} makes of the permanent {@code permanentId} the running pass judges as it enters, or null. */
    public <T> T findEntering(GameData gameData, UUID permanentId, BiFunction<UUID, Permanent, T> mapper) {
        Pass pass = activePass(gameData);
        PermanentSlot entering = pass == null ? null : pass.enteringSlot;
        return entering == null || !entering.permanent().getId().equals(permanentId) ? null
                : mapper.apply(entering.controllerId(), entering.permanent());
    }

    /**
     * A permanent judged as it enters has no timestamp yet; it would get one as it entered, so it is the newest
     * (CR 613.7d).
     */
    private static long timestampOf(Permanent permanent) {
        long timestamp = permanent.getTimestamp();
        return timestamp == 0 ? Long.MAX_VALUE : timestamp;
    }

    /**
     * Evaluates continuous effects as though {@code playerId}'s hand held {@code cards}, without touching the hand:
     * everything asked in the pass, and in passes nested in it, reads that hand through {@link #handOf}.
     */
    public Pass beginPassWithHand(GameData gameData, UUID playerId, List<Card> cards) {
        return beginPass(gameData, Set.of(), null,
                new HandView(playerId, cards, handViewOf(ACTIVE_PASS.get(), gameData)));
    }

    private Pass beginPass(GameData gameData, Set<UUID> excludedProtectionSourceIds, PermanentSlot enteringSlot,
                           HandView handView) {
        Pass pass = new Pass(gameData, ACTIVE_PASS.get(), handView);
        pass.excludedProtectionSourceIds = excludedProtectionSourceIds;
        pass.enteringSlot = enteringSlot;
        ACTIVE_PASS.set(pass);
        boolean computed = false;
        try {
            synchronizeFullTextCopies(gameData);
            if (enteringSlot != null) {
                // Its own card may still be in the graveyard it enters from, and won't be once it has entered.
                Permanent entering = enteringSlot.permanent();
                synchronizeFullTextCopy(entering, topCreatureCard(gameData, enteringSlot.controllerId(),
                        entering.getOriginalCard()));
            }
            if (CACHE_DISABLED || !excludedProtectionSourceIds.isEmpty() || enteringSlot != null) {
                computeBoardState(gameData, pass);
            } else {
                long fingerprint = computeBoardFingerprint(gameData);
                Pass enclosing = pass.parent != null && pass.parent.gameData == gameData ? pass.parent : null;
                LayeredBoardState nested;
                if (gameData.layeredBoardCache instanceof BoardCache cached
                        && cached.fingerprint() == fingerprint) {
                    pass.board = cached.board();
                    if (CONDITIONS_VERIFIED && pass.parent == null) {
                        verifyConditions(gameData, cached.verdicts());
                    }
                } else if (enclosing != null && (nested = enclosing.nestedBoard(fingerprint)) != null) {
                    pass.board = nested;
                    cacheBoard(pass, fingerprint);
                } else {
                    computeBoardState(gameData, pass);
                    cacheBoard(pass, fingerprint);
                    if (enclosing != null) {
                        enclosing.rememberNestedBoard(fingerprint, pass.board);
                    }
                }
            }
            pass.boardReady = true;
            computed = true;
        } finally {
            if (!computed) {
                endPass(pass);
            }
        }
        return pass;
    }

    /**
     * Keeps {@code pass}'s board for later queries, unless the pass assumes a hand the game doesn't have: that board
     * would only push out the one the next query needs.
     */
    private void cacheBoard(Pass pass, long fingerprint) {
        if (pass.handView == null) {
            pass.gameData.layeredBoardCache = new BoardCache(fingerprint, pass.board,
                    CONDITIONS_VERIFIED && pass.parent == null ? judgeConditions(pass.gameData) : null);
        }
    }

    private void verifyConditions(GameData gameData, List<ConditionVerdict> cached) {
        if (cached == null) {
            return;
        }
        List<ConditionVerdict> now = judgeConditions(gameData);
        if (!now.equals(cached)) {
            throw new IllegalStateException("A condition changed without the board fingerprint: was " + cached
                    + ", is " + now);
        }
    }

    /** Judges, against the active pass's finished board, every condition the pass applies an ability by. */
    private List<ConditionVerdict> judgeConditions(GameData gameData) {
        List<ConditionVerdict> verdicts = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (!isConditionalWrapper(effect) || !appliedByPass(effect)) {
                    continue;
                }
                if (effect instanceof ConditionalEffect conditional) {
                    verdicts.add(new ConditionVerdict(permanent.getId(), effect, conditionEvaluationService.isMet(gameData,
                            conditional.condition(), ConditionContext.forStaticEffect(permanent, controllerId))));
                } else if (effect instanceof EnchantedPermanentConditionalEffect enchanted && permanent.isAttached()
                        && ConditionBoardStability.readsOnlyFingerprintedState(enchanted.filter())) {
                    Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                    verdicts.add(new ConditionVerdict(permanent.getId(), effect, host != null
                            && predicateEvaluationService.matchesStaticFilter(host, enchanted.filter(),
                            FilterContext.of(gameData).withSourceControllerId(controllerId)
                                    .withSourcePermanentSnapshot(permanent))));
                }
            }
        });
        return verdicts;
    }

    /** Whether the pass applies the conditional static ability in one of its layers. */
    private static boolean appliedByPass(CardEffect effect) {
        LayerClassifier.LayerClassification classification = classifyOrNull(effect);
        return classification != null
                && classification.layers().stream().anyMatch(layer -> admitsConditionalWrapper(effect, layer));
    }

    /** Whether {@code card}, in a graveyard, is a creature card, printed as one or by its own ability (Grist). */
    private static boolean isCreatureCardByItself(Card card) {
        return card.hasType(CardType.CREATURE) || card.getStaticEffects().stream()
                .anyMatch(SelfOutsideBattlefieldCreatureEffect.class::isInstance);
    }

    /**
     * The card a battlefield permanent has as a layered pass would read it. Every pass first
     * brings full-text copies in line with their controller's graveyard (see
     * {@link #synchronizeFullTextCopies}); this does the same for {@code permanent} when it is
     * one, so a scan can test printed effects before — and usually instead of — a layered
     * ability-loss query without reading a stale card.
     */
    public static Card currentCard(GameData gameData, Permanent permanent) {
        if (permanent.getFullTextCopyBaseCard() != null || hasFullTextCopyEffect(permanent.getCard())) {
            synchronizeFullTextCopies(gameData);
        }
        return permanent.getCard();
    }

    /**
     * Keeps the mutable runtime identity used by the ordinary engine paths in sync with the
     * controller's current top creature card. The original card remains on the permanent so the
     * effect and the retained discard ability can be restored when the graveyard condition stops
     * holding.
     */
    private static void synchronizeFullTextCopies(GameData gameData) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            Card topCreature = topCreatureCard(gameData, playerId, null);
            for (Permanent permanent : battlefield) {
                synchronizeFullTextCopy(permanent, topCreature);
            }
        }
    }

    /** The top card of {@code playerId}'s graveyard, {@code ignored} left out, or null when it isn't a creature card. */
    private static Card topCreatureCard(GameData gameData, UUID playerId, Card ignored) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return null;
        }
        for (int i = graveyard.size() - 1; i >= 0; i--) {
            Card card = graveyard.get(i);
            if (ignored == null || !card.getId().equals(ignored.getId())) {
                return isCreatureCardByItself(card) ? card : null;
            }
        }
        return null;
    }

    private static void synchronizeFullTextCopy(Permanent permanent, Card topCreature) {
        Card baseCard = permanent.getFullTextCopyBaseCard();
        if (baseCard == null) {
            baseCard = permanent.getCard();
            if (!hasFullTextCopyEffect(baseCard)) {
                return;
            }
            permanent.setFullTextCopyBaseCard(baseCard);
        }
        if (permanent.getFullTextCopySourceCard() == topCreature) {
            return;
        }
        if (topCreature == null) {
            permanent.setCard(baseCard);
            permanent.setFullTextCopySourceCard(null);
        } else {
            permanent.setCard(buildFullTextCopy(baseCard, topCreature));
            permanent.setFullTextCopySourceCard(topCreature);
        }
    }

    private static boolean hasFullTextCopyEffect(Card card) {
        List<CardEffect> staticEffects = card.getStaticEffects();
        if (staticEffects.isEmpty()) {
            return false;
        }
        for (CardEffect effect : staticEffects) {
            if (effect instanceof HaveFullTextOfTopCreatureCardInGraveyardEffect) {
                return true;
            }
        }
        return false;
    }

    private static Card buildFullTextCopy(Card original, Card topCreature) {
        Card copy = topCreature.createRuntimeCopy();
        if (original.getOwnerId() != null) {
            copy.setOwnerId(original.getOwnerId());
        }
        copy.addCastingCostsAndSpellEffectsFrom(original,
                effect -> !copy.getCastingCostsAndSpellEffects().contains(effect));
        copy.addStaticAbilitiesFrom(original, effect -> !copy.getStaticEffects().contains(effect));
        for (TriggeredAbility ability : original.getTriggeredAbilities()) {
            if (!copy.getTriggeredAbilities().contains(ability)) {
                copy.addTriggeredAbility(ability);
            }
        }
        for (var ability : original.getActivatedAbilities(Zone.BATTLEFIELD)) {
            boolean alreadyPresent = copy.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                    .anyMatch(existing -> java.util.Objects.equals(existing.getManaCost(), ability.getManaCost())
                            && java.util.Objects.equals(existing.getDescription(), ability.getDescription())
                            && existing.getEffects().equals(ability.getEffects()));
            if (!alreadyPresent) {
                copy.addActivatedAbility(ability);
            }
        }
        String cardText = copy.getCardText();
        if (cardText == null || !cardText.contains("{2}: Discard a card.")) {
            copy.setCardText((cardText == null || cardText.isBlank() ? "" : cardText + "\n")
                    + "{2}: Discard a card.");
        }
        return copy;
    }

    public void endPass(Pass pass) {
        if (ACTIVE_PASS.get() == pass) {
            if (pass.parent != null) {
                ACTIVE_PASS.set(pass.parent);
            } else {
                ACTIVE_PASS.remove();
            }
        }
    }

    // ===== board cache fingerprint =====

    /**
     * Structural fingerprint of every game-state input {@link #computeBoardState} reads. The
     * cache is valid exactly while this value is unchanged — there is deliberately NO mutation
     * counter to bump at write sites: the engine has many direct {@code Permanent} field
     * writers with no funnel (see LAYER_SYSTEM.md step 12), and tests mutate battlefields and
     * permanents directly, so the honest invalidation contract is "re-derive from the inputs
     * themselves on every query". Covered inputs (extend this method whenever the pass starts
     * reading something new — the invalidation contract lives here):
     *
     * <ul>
     * <li>battlefield composition and order per player (L2 control is physical membership;
     *     position is the equal-timestamp fallback), each permanent's identity, timestamp and
     *     every mutable field the pass seeds from or applies with — tap state
     *     ({@code OWN_TAPPED_CREATURES}, tapped-scope filters), attachment, chosen values,
     *     counters (P/T predicate leaves, counter filters), the perpetual P/T modifier,
     *     animation state, until-end-of-turn granted and removed keywords, the
     *     transient land-type override, lose-all flags, text replacements and persistent
     *     granted activated abilities;</li>
     * <li>commander designations, which are read by commander-filtered static effects;</li>
     * <li>the permanent's current {@code Card} identity (L1 copy swaps) plus, for an unfrozen
     *     card, its printed stats/types/keywords and relevant ability-slot counts as insurance for
     *     tests that mutate an unfrozen card in place ({@code TestCards.mutableCard}) — a frozen
     *     card cannot change, so its identity covers it;</li>
     * <li>the floating continuous effects (immutable records — identity suffices);</li>
     * <li>the perpetual changes to cards (P/T, keywords, card types, subtypes, a replaced creature type), read as
     *     part of the cards' own characteristics;</li>
     * <li>recorded ownership of permanents that changed control, read by ownership filters;</li>
     * <li>graveyard and exile contents, with each exile's source, linked ability and face-down state (CDA inputs:
     *     the Cairn Wanderer family scans graveyards, {@code GainActivatedAbilitiesOfExiledCards} scans exile) and
     *     hand sizes, as the pass sees them ({@link #handOf})
     *     (cheap insurance — no L4-L6 input reads hands today);</li>
     * <li>player life totals and turns taken, which dynamic base P/T setters may read while
     *     producing layer-7b entries;</li>
     * <li>what the conditions of conditional static abilities ask ({@link ConditionBoardStability}): each player's
     *     poison counters, speed, city's blessing, enduring story, completed dungeons, library size and emblems (which never change), which
     *     permanents have dealt damage, and whether each permanent is monstrous, renowned or solved, was cast or
     *     devoured a creature;</li>
     * <li>{@code timestampCounter} as stamp-event insurance.</li>
     * </ul>
     *
     * <p>NOT covered (assembly-only inputs — the per-target {@code StaticBonus} is rebuilt on
     * every query and only the finished board is cached): an emblem's 7c boosts, the conditions of the
     * conditional wrappers the pass did not collect, amount evaluation beyond the fields above.
     * The wrappers the pass DOES collect are exactly those
     * whose conditions read only what is hashed here — that is what
     * {@link ConditionBoardStability} decides, so widening it means widening this method too.
     *
     * <p>Known gap: mutating the one unfrozen runtime copy card in place after a query was
     * cached (Cryptoplasm/Evil Twin exception baking happens inside the same resolution as the
     * copy swap, so no query can intervene today).
     */
    private static long computeBoardFingerprint(GameData gameData) {
        long h = 0x9E3779B97F4A7C15L;
        for (StackEntry spell : stackStaticSources(gameData)) {
            h = mix(h, System.identityHashCode(spell));
            h = mix(h, spell.getControllerId() == null ? 0 : spell.getControllerId().hashCode());
            h = mix(h, spell.getStackTimestamp());
        }
        h = mix(h, gameData.timestampCounter);
        h = mix(h, gameData.stolenCreatures.hashCode());
        h = mix(h, gameData.stolenCreatures.size());
        h = mix(h, gameData.ringStates.hashCode());
        h = mix(h, gameData.ringStates.size());
        h = mix(h, gameData.cardIntensities.hashCode());
        h = mix(h, gameData.cardIntensities.size());
        h = mix(h, gameData.playersWhoLostGameThisMatch.hashCode());
        h = mix(h, gameData.playersWhoLostGameThisMatch.size());
        h = mix(h, gameData.matchCreatureTypeErrata.hashCode());
        h = mix(h, gameData.currentStep == null ? -1 : gameData.currentStep.ordinal());
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> commanders = gameData.playerCommanders.get(playerId);
            h = mix(h, playerId.hashCode());
            h = mix(h, commanders == null ? 0 : commanders.size());
            if (commanders != null) {
                for (Card commander : commanders) {
                    h = mix(h, commander.getId().hashCode());
                }
            }
        }
        if (gameData.planechase != null) {
            h = mix(h, java.util.Objects.hashCode(gameData.planechase.controllerId));
            for (var planar : gameData.planechase.faceUp) {
                h = mix(h, planar.getId().hashCode());
                h = mix(h, planar.getCounters().hashCode());
                h = mix(h, planar.getChosenModeByPlayer().hashCode());
            }
        }
        h = mix(h, gameData.activePlayerId == null ? 0 : gameData.activePlayerId.hashCode());
        // Static abilities read the turn history ("as long as a creature entered under your control this turn").
        h = mix(h, gameData.turnHistoryFingerprint());
        // The board's provenance names a face-down source to the player controlling its controller too (CR 724.4).
        h = mix(h, java.util.Objects.hashCode(gameData.mindControllerPlayerId()));
        h = mix(h, java.util.Objects.hashCode(gameData.mindControlledPlayerId()));
        for (UUID playerId : gameData.orderedPlayerIds) {
            h = mix(h, playerId.hashCode());
            List<Card> commanders = gameData.playerCommanders.get(playerId);
            h = mix(h, commanders == null ? -1 : commanders.size());
            if (commanders != null) {
                for (Card commander : commanders) {
                    h = mix(h, commander.getId().hashCode());
                }
            }
            h = mix(h, gameData.playerLifeTotals.getOrDefault(playerId, 0));
            h = mix(h, gameData.turnsTakenByPlayer.getOrDefault(playerId, 0));
            h = mix(h, gameData.playerPoisonCounters.getOrDefault(playerId, 0));
            h = mix(h, gameData.playerSpeeds.getOrDefault(playerId, 0));
            h = mix(h, (gameData.playersWithCityBlessing.contains(playerId) ? 1 : 0)
                    | (gameData.playersWithEnduringStory.contains(playerId) ? 2 : 0)
                    | (gameData.playersWhoCompletedDungeon.contains(playerId) ? 4 : 0));
            h = mix(h, gameData.commanderCastsFromCommandZoneThisGame.getOrDefault(playerId, 0));
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                h = mix(h, battlefield.size());
                for (Permanent permanent : battlefield) {
                    h = hashPermanent(h, permanent);
                }
            }
            List<Card> commandZone = gameData.playerCommandZones.get(playerId);
            h = mix(h, commandZone == null ? -1 : commandZone.size());
            if (commandZone != null) {
                for (Card card : commandZone) {
                    h = mix(h, System.identityHashCode(card));
                    h = mix(h, card.getColorIdentity().hashCode());
                    h = mix(h, gameData.faceDownCommandZoneCards.contains(card.getId()) ? 1 : 0);
                }
            }
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null) {
                h = mix(h, graveyard.size());
                for (Card card : graveyard) {
                    h = mix(h, System.identityHashCode(card));
                    h = mix(h, gameData.graveyardTimestamp(card.getId()));
                }
            }
            h = mix(h, handOf(gameData, playerId).size());
            // Top-of-library identity: a managed static (Skill Borrower) grants the top card's
            // activated abilities, so a change of top card must invalidate the memoized board.
            // Conditional static abilities read the top card and how many cards there are.
            List<Card> deck = gameData.playerDecks.get(playerId);
            h = mix(h, deck == null ? 0 : deck.size());
            h = mix(h, deck == null || deck.isEmpty() ? 0 : System.identityHashCode(deck.getFirst()));
        }
        // Conditional static abilities ask whether a player has an emblem, and which permanents have dealt damage: a
        // permanent is only ever added to those, so their sizes tell them apart.
        synchronized (gameData.emblems) {
            for (Emblem emblem : gameData.emblems) {
                h = mix(h, System.identityHashCode(emblem));
            }
        }
        h = mix(h, gameData.permanentsThatHaveDealtDamage.size());
        h = mix(h, gameData.permanentsThatHaveDealtCombatDamage.size());
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                h = mix(h, System.identityHashCode(floating));
                h = mix(h, floating.timestamp());
            }
        }
        h = mix(h, gameData.perpetualCardPowerToughnessModifiers.hashCode());
        h = mix(h, gameData.perpetualCardBasePowerToughness.hashCode());
        h = mix(h, gameData.perpetualCardPowerToughnessModifiers.size());
        h = mix(h, gameData.perpetualCardKeywords.hashCode());
        h = mix(h, gameData.perpetualCardKeywords.size());
        h = mix(h, gameData.perpetualCardRemovedKeywords.hashCode());
        h = mix(h, gameData.perpetualCardRemovedKeywords.size());
        h = mix(h, gameData.perpetualCardExtraKeywordInstances.hashCode());
        h = mix(h, gameData.perpetualCardTypes.hashCode());
        h = mix(h, gameData.perpetualCardSubtypes.hashCode());
        h = mix(h, gameData.perpetualCardSupertypes.hashCode());
        h = mix(h, gameData.perpetualCardColors.hashCode());
        h = mix(h, gameData.commanderColorChoices.hashCode());
        h = mix(h, gameData.perpetualCardManaCosts.hashCode());
        h = mix(h, gameData.perpetualManaCostIncreases.hashCode());
        h = mix(h, gameData.perpetualCreatureTypeReplacedCardIds.hashCode());
        h = mix(h, gameData.perpetualAbilityGrants.hashCode());
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry entry : gameData.exiledCards) {
                h = mix(h, System.identityHashCode(entry.card()));
                h = mix(h, entry.ownerId() == null ? 0 : entry.ownerId().hashCode());
                h = mix(h, entry.sourcePermanentId() == null ? 0 : entry.sourcePermanentId().hashCode());
                h = mix(h, entry.abilityLink() == null ? 0 : entry.abilityLink().hashCode());
                h = mix(h, entry.copyScopeId() == null ? 0 : entry.copyScopeId().hashCode());
                h = mix(h, entry.faceDown() ? 1 : 0);
            }
        }
        // A count of graveyard cards leaves these out while the triggers of the permanents that died with them are
        // matched (CR 603.10a), so a board computed meanwhile isn't the board after it.
        if (!gameData.graveyardLookBackExcludedCardIds.isEmpty()) {
            h = mix(h, gameData.graveyardLookBackExcludedCardIds.hashCode());
        }
        h = mix(h, gameData.exiledCardCounters.hashCode());
        h = mix(h, gameData.exiledCardCounters.size());
        long imprintedSum = 0;
        for (Map.Entry<UUID, Card> entry : gameData.imprintedCards.entrySet()) {
            imprintedSum += mix64(entry.getKey().hashCode());
            imprintedSum += mix64(System.identityHashCode(entry.getValue()));
        }
        h = mix(h, imprintedSum);
        h = mix(h, gameData.imprintedCards.size());
        return h;
    }

    private static long hashPermanent(long h, Permanent p) {
        h = mix(h, System.identityHashCode(p));
        h = mix(h, p.getId().hashCode());
        h = mix(h, p.getTimestamp());
        h = mix(h, p.getSuspectedTimestamp());
        h = hashCard(h, p.getCard());
        h = mix(h, System.identityHashCode(p.getOriginalCard()));
        h = mix(h, p.getOriginalCard().getColorIdentity().hashCode());

        long flags = 0;
        flags = flags << 1 | (p.isTapped() ? 1 : 0);
        flags = flags << 1 | (p.isSuspected() ? 1 : 0);
        flags = flags << 1 | (p.isCommander() ? 1 : 0);
        flags = flags << 1 | (p.isTransformed() ? 1 : 0);
        flags = flags << 1 | (p.isFlipped() ? 1 : 0);
        flags = flags << 1 | (p.isFaceDown() ? 1 : 0);
        flags = flags << 1 | (p.isCloaked() ? 1 : 0);
        flags = flags << 1 | (p.isFaceDownWard() ? 1 : 0);
        flags = flags << 1 | (p.isRoomDoorUnlocked(0) ? 1 : 0);
        flags = flags << 1 | (p.isRoomDoorUnlocked(1) ? 1 : 0);
        flags = flags << 1 | (p.isBlockedWithoutBlockers() ? 1 : 0);
        // Combat assignments feed static scopes ("creatures blocking or blocked by this creature
        // have lifelink" — Alms Beast), so declaring attackers or blockers must invalidate the
        // memoized board.
        flags = flags << 1 | (p.isAlternateCost() ? 1 : 0);
        flags = flags << 1 | (p.isDashCostPaid() ? 1 : 0);
        flags = flags << 1 | (p.isBlitzCostPaid() ? 1 : 0);
        flags = flags << 1 | (p.isAttacking() ? 1 : 0);
        flags = flags << 1 | (p.isBlocking() ? 1 : 0);
        // What conditional static abilities ask about their source.
        flags = flags << 1 | (p.isMonstrous() ? 1 : 0);
        flags = flags << 1 | (p.isRenowned() ? 1 : 0);
        flags = flags << 1 | (p.isSolved() ? 1 : 0);
        flags = flags << 1 | (p.isCast() ? 1 : 0);
        flags = flags << 1 | (p.getDevouredCreatures().isEmpty() ? 0 : 1);
        h = mix(h, flags);
        h = mix(h, p.getAttackTarget() == null ? 0 : p.getAttackTarget().hashCode());
        h = mix(h, p.getAttacksThisGame());
        for (UUID blockingTargetId : p.getBlockingTargetIds()) {
            h = mix(h, blockingTargetId.hashCode());
        }

        h = mix(h, p.getAttachedTo() == null ? 0 : p.getAttachedTo().hashCode());
        h = mix(h, p.getHostedByRealmIds().hashCode());
        h = mix(h, p.getHostedByRealmIds().size());
        h = mix(h, p.getPairedWithId() == null ? 0 : p.getPairedWithId().hashCode());
        // Every scope's choices: the chosen color feeds layer 3 (Swirl the Mists rewrites every color word to it) and
        // layers 5/6 (chosen-color protection, Shifting Sky), the chosen player, mode and each player's mode feed
        // conditional and player-scoped statics (Nyxathid, a Siege), and a copy effect ending reads an earlier scope's
        // again.
        h = mix(h, p.scopedChoicesHash());
        h = mix(h, p.getClassLevel());
        h = mix(h, p.linkedChoicesHash());

        // The counter maps are EnumMaps over every CounterType: iterating or hashing one walks the
        // whole key range even when empty, so empty maps (the usual case) are skipped up front.
        if (!p.getCounters().isEmpty()) {
            for (Map.Entry<CounterType, Integer> counter : p.getCounters().entrySet()) {
                h = mix(h, counter.getKey().ordinal());
                h = mix(h, counter.getValue());
            }
        }
        h = mix(h, p.getLastCounterRemovalVersions().isEmpty() ? 0 : p.getLastCounterRemovalVersions().hashCode());
        if (!p.getCounterTimestamps().isEmpty()) {
            for (Map.Entry<CounterType, Long> timestamp : p.getCounterTimestamps().entrySet()) {
                h = mix(h, timestamp.getKey().ordinal());
                h = mix(h, timestamp.getValue());
            }
        }
        h = mix(h, p.getPersistentPowerModifier());
        h = mix(h, p.getFaceDownPower());
        h = mix(h, p.getFaceDownToughness());
        h = hashEnums(h, p.getFaceDownCardTypes());
        h = hashEnums(h, p.getFaceDownSubtypes());
        return h;
    }

    /**
     * The card identity (L1 copy swaps change the instance) plus, for an unfrozen card only, the
     * printed values the pass seeds from: a frozen card's mutators all throw, so its identity
     * already covers its contents, while an unfrozen one (a clone's runtime copy card, a test's
     * {@code TestCards.mutableCard}) can change in place behind the same identity.
     */
    private static long hashCard(long h, Card card) {
        h = mix(h, System.identityHashCode(card));
        if (card.isFrozen()) {
            return h;
        }
        h = mix(h, card.getManaCost() == null ? 0 : card.getManaCost().hashCode());
        h = mix(h, card.getPower() == null ? -1 : card.getPower());
        h = mix(h, card.getToughness() == null ? -1 : card.getToughness());
        h = mix(h, enumOrdinal(card.getType()));
        h = mix(h, enumOrdinal(card.getColor()));
        h = mix(h, card.getManaValue());
        h = hashEnums(h, card.getSubtypes());
        h = hashEnums(h, card.getKeywords());
        h = hashEnums(h, card.getAdditionalTypes());
        h = hashEnums(h, card.getSupertypes());
        // Every ability, the static ones (the layer-6 chosen-colour protection seed among them)
        // included. Abilities are immutable and a change replaces one, so its identity covers its
        // contents.
        h = mix(h, card.getAbilities().size());
        for (Ability ability : card.getAbilities()) {
            h = mix(h, System.identityHashCode(ability));
        }
        h = mix(h, card.getActivatedAbilities(Zone.BATTLEFIELD).size());
        h = mix(h, card.getActivatedAbilities(Zone.GRAVEYARD).size());
        h = mix(h, card.getActivatedAbilities(Zone.HAND).size());
        h = mix(h, card.getActivatedAbilities(Zone.STACK).size());
        return h;
    }

    /** Order-independent enum-collection hash: HashSet iteration order must not affect it. */
    private static long hashEnums(long h, Iterable<? extends Enum<?>> values) {
        if (values instanceof Collection<?> collection && collection.isEmpty()) {
            return mix(h, -1);
        }
        long sum = 0;
        int count = 0;
        for (Enum<?> value : values) {
            sum += mix64(value.ordinal() + 1);
            count++;
        }
        h = mix(h, sum);
        return mix(h, count);
    }

    private static int enumOrdinal(Enum<?> value) {
        return value == null ? -1 : value.ordinal();
    }

    /** One 64-bit accumulation step: order-dependent, splitmix64-mixed. */
    private static long mix(long h, long value) {
        h ^= mix64(value);
        return h * 0x9E3779B97F4A7C15L + 0x2545F4914F6CDD1DL;
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /**
     * Ambient hook for predicate evaluation: the layered state of the given permanent while a
     * pass is active on this thread, or {@code null} outside a pass. Subtype/color/keyword leaf
     * predicates route through this so later-layer filters see the characteristics decided in
     * earlier layers (during the pass itself, the state as of the layers applied so far).
     */
    public static CharacteristicState activeStateFor(UUID permanentId) {
        Pass pass = ACTIVE_PASS.get();
        return pass == null || pass.board == null ? null : pass.board.states().get(permanentId);
    }

    /**
     * The basic land type(s) this permanent's land types were set to by the latest-timestamp
     * land-type-setting effect (Sea's Claim, Blood Moon, Lush Growth, Tideshaper Mystic, ...),
     * or {@code null} if no such effect applies. Determines the land's mana ability per CR 305.7.
     */
    public List<CardSubtype> landTypeOverrideFor(GameData gameData, UUID permanentId) {
        Pass active = activePass(gameData);
        if (active != null && active.board != null) {
            return active.board.landTypeOverrides().get(permanentId);
        }
        Pass pass = beginPass(gameData);
        try {
            return pass.board.landTypeOverrides().get(permanentId);
        } finally {
            endPass(pass);
        }
    }

    /** Returns the accumulated devotion modifier for the given controller. */
    public int devotionModifierFor(GameData gameData, UUID controllerId) {
        if (gameData == null || controllerId == null) {
            return 0;
        }
        Pass active = activePass(gameData);
        if (active != null && active.board != null) {
            return active.board.devotionModifiers().getOrDefault(controllerId, 0);
        }
        Pass pass = beginPass(gameData);
        try {
            return pass.board.devotionModifiers().getOrDefault(controllerId, 0);
        } finally {
            endPass(pass);
        }
    }

    /**
     * The instant and sorcery spells on the stack whose abilities function there (CR 113.6): those
     * carrying a {@link WrappedStackStaticEffect}, in stack order. A copy of such a spell is
     * included: it copies the original's abilities (CR 707.2), and its grants name the copy itself
     * as their source ({@link Permanent#forSpellOnStack}).
     */
    public static List<StackEntry> stackStaticSources(GameData gameData) {
        List<StackEntry> sources = new ArrayList<>();
        synchronized (gameData.stack) {
            for (StackEntry entry : gameData.stack) {
                if ((entry.getEntryType() == StackEntryType.INSTANT_SPELL
                        || entry.getEntryType() == StackEntryType.SORCERY_SPELL)
                        && entry.getCard() != null
                        && entry.getCard().getStaticEffects().stream()
                        .anyMatch(WrappedStackStaticEffect.class::isInstance)) {
                    sources.add(entry);
                }
            }
        }
        return sources;
    }

    // ===== board computation =====

    private record PermanentSlot(UUID controllerId, Permanent permanent, int position) {
    }

    /**
     * One continuous-effect instance from one source, carrying the CR 613.7 timestamp it applies
     * with. {@code floating} is non-null for effects created by resolved spells/abilities
     * ({@code GameData.floatingEffects}); otherwise the effect comes from {@code source}'s
     * STATIC slot. {@code effect} is the layer-3 view of the ability — the source's text
     * replacements already applied by {@link TextChangeTransformer} — while {@code original}
     * is the untransformed instance from the card's slot, which keys the identity-based
     * managed/contribution maps the static-bonus assembly looks effects up by. A plane, phenomenon
     * or emblem has no permanent: {@code planarSource} or {@code emblem} is set instead.
     */
    private record EffectInstance(PermanentSlot source, CardEffect effect, CardEffect original,
                                  FloatingContinuousEffect floating,
                                  boolean characteristicDefining, long timestamp, int position,
                                  com.github.laxika.magicalvibes.model.planar.PlanarObject planarSource, Emblem emblem) {
        EffectInstance(PermanentSlot source, CardEffect effect, CardEffect original,
                       FloatingContinuousEffect floating, boolean characteristicDefining, long timestamp, int position) {
            this(source, effect, original, floating, characteristicDefining, timestamp, position, null, null);
        }
    }

    /**
     * Runs the whole-battlefield layer 4-6 passes: seeds one {@link CharacteristicState} per
     * permanent from its current (post-copy) card plus the permanent's persisted grants, then
     * applies each layer's effects in CDA-first, timestamp, position order across the whole
     * board before moving to the next layer. Setting effects clear the relevant characteristic
     * class before adding (later-timestamp setters win).
     */
    private void computeBoardState(GameData gameData, Pass pass) {
        List<PermanentSlot> slots = orderedPermanents(gameData);
        Map<UUID, CharacteristicState> states = new HashMap<>();
        Map<UUID, PermanentSlot> slotsById = new HashMap<>();
        LayeredBoardState board = new LayeredBoardState(states, new HashMap<>(), new IdentityHashMap<>(),
                Collections.newSetFromMap(new IdentityHashMap<>()), new IdentityHashMap<>(),
                new IdentityHashMap<>(), Collections.newSetFromMap(new IdentityHashMap<>()),
                new HashSet<>(), new HashMap<>(), new HashSet<>(), new HashMap<>(), new HashMap<>(),
                new HashMap<>(), new HashSet<>());
        // Publish the in-flight board immediately: nested queries made by handlers during the
        // layer 5/6 passes read the states as of the layers applied so far.
        pass.board = board;

        List<TextReplacement> globalWordChange = TextChangeTransformer.globalColorWordReplacements(gameData);
        for (PermanentSlot slot : slots) {
            Permanent permanent = slot.permanent();
            CharacteristicState state = new CharacteristicState(permanent.getCard(), permanent);
            // Changeling is a characteristic-defining ability: its types come before everything that replaces them
            // (CR 613.3), a perpetual creature type included.
            boolean printedChangeling = state.hasKeyword(Keyword.CHANGELING);
            if (printedChangeling) {
                CardSubtype.creatureTypes().forEach(state::addSubtype);
            }
            seedPerpetualCardTypes(gameData, permanent, state);
            if (permanent.isFaceDown() && (permanent.isCloaked() || permanent.isFaceDownWard())) {
                state.addKeyword(Keyword.WARD);
            }
            // Legacy one-shot color/keyword state is seeded before ANY layer runs so filter
            // leaves answering from the states never see less than the intrinsic values
            // (colors and keywords are untouched by layer 4).
            seedLegacyColorAndAbilityState(gameData, permanent, state, globalWordChange);
            if (seedPerpetualAbilities(gameData, permanent, state)) {
                board.l56Touched().add(permanent.getId());
            }
            // A one-shot changeling grant (e.g. Wings of Velis Vel) is not applied to the state
            // until layer 6, so its floating keyword grant is read here, unless a newer floating
            // removal of changeling takes it away again (CR 613.7).
            boolean grantedChangeling = !gameData.losesAllAbilitiesByEffect(permanent.getId())
                    && hasFloatingKeywordGrant(gameData, permanent.getId(), Keyword.CHANGELING);
            if (!printedChangeling && state.hasKeyword(Keyword.CHANGELING) || grantedChangeling) {
                CardSubtype.creatureTypes().forEach(state::addSubtype);
            }
            // Layer 3 on the object's own type line: a text change replacing a basic land
            // type word (Mind Bend targeting a Forest) rewrites the printed subtype itself,
            // and with it the land's intrinsic mana ability (CR 612, 305.6).
            applyTextChangesToPrintedSubtypes(gameData, permanent, state);
            states.put(permanent.getId(), state);
            slotsById.put(permanent.getId(), slot);
        }

        applyLayer3(gameData, slots, slotsById, board);
        applyDevotionModifiers(gameData, slots, slotsById, board);
        applyLayer4(gameData, slots, slotsById, board);

        // Layers 5 (colors) and 6 (abilities): the classified instances in CDA-first,
        // timestamp order.
        applyLayer5(gameData, slots, slotsById, board);
        applyLayer6(gameData, slots, slotsById, board);
        removeAbilitiesGrantedByLaterAbilityLoss(gameData, board);

        // Sublayer 7b (base P/T setting): every setter — static aura, one-shot floating,
        // animation, permanent exchange — ordered by one timestamp sequence.
        applyLayer7b(gameData, slots, slotsById, board);

        // Sublayer 7d (P/T switching): each active switch is its own step on the finished
        // 7a-7c values, so only the per-permanent parity matters.
        applyLayer7d(gameData, slots, slotsById, board);
    }

    /**
     * An unconditional printed "this is [color]" in the object's own STATIC slot (Transguild Courier's
     * "is all colors") is a characteristic-defining ability (CR 604.3a), applied ahead of other layer 5
     * effects regardless of timestamp (CR 613.3). A {@link ConditionalEffect}-wrapped grant (Wayward
     * Angel's threshold) is not one, because it sets the color only if a condition is met.
     */
    private static boolean isPrintedSelfColorDefinition(CardEffect effect) {
        return effect instanceof GrantColorEffect color && color.subject() instanceof PermanentSubject.Source
                && !color.ofChosenColor();
    }

    private static LayerClassifier.LayerClassification classifyOrNull(CardEffect effect) {
        // Most triggered and activated effects do not participate in continuous-effect layers.
        if (LayerClassifier.possibleLayers(effect.getClass()).isEmpty()) {
            return null;
        }
        try {
            return LayerClassifier.classify(effect, false);
        } catch (IllegalArgumentException unclassified) {
            // Effects without a layer classification (and wrappers around them) stay
            // legacy-only for now.
            return null;
        }
    }

    private List<PermanentSlot> orderedPermanents(GameData gameData) {
        List<PermanentSlot> slots = new ArrayList<>();
        int position = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                slots.add(new PermanentSlot(playerId, permanent, position++));
            }
        }
        Pass pass = ACTIVE_PASS.get();
        if (pass != null && pass.enteringSlot != null
                && slots.stream().noneMatch(slot -> slot.permanent().getId().equals(pass.enteringSlot.permanent().getId()))) {
            slots.add(pass.enteringSlot);
        }
        return slots;
    }

    private boolean isAttachmentProtectionGrant(CardEffect effect) {
        return effect instanceof ProtectionFromColorsEffect
                || effect instanceof GrantEffectEffect grant
                && grant.effect() instanceof com.github.laxika.magicalvibes.model.effect.ProtectionFromCardTypesEffect;
    }

    /** Whether the active attachment check excludes this source's protection ability. */
    public boolean isExcludedProtectionGrant(GameData gameData, UUID sourceId, CardEffect effect) {
        Pass pass = activePass(gameData);
        return pass != null && pass.excludedProtectionSourceIds.contains(sourceId)
                && isAttachmentProtectionGrant(effect);
    }

    /**
     * Collects every effect instance classified into the given layer from all STATIC slots and
     * floating effects, ordered per CR 613.2b/613.7: characteristic-defining instances first,
     * then timestamp order; battlefield position breaks ties (test setups may still add
     * permanents with timestamp 0). Within one object's equal-timestamp effects, ability
     * removals apply before grants: an aura's "loses all other abilities" must not eat the
     * keyword the same aura grants (Deep Freeze's defender — the printed text says "other").
     */
    private List<EffectInstance> collectInstances(GameData gameData, List<PermanentSlot> slots,
                                                  Map<UUID, PermanentSlot> slotsById, Layer layer) {
        List<EffectInstance> instances = new ArrayList<>();
        List<TextReplacement> globalWordChange = TextChangeTransformer.globalColorWordReplacements(gameData);
        for (PermanentSlot slot : slots) {
            if (slot.permanent().isFaceDown()) {
                continue;
            }
            for (CardEffect effect : slot.permanent().getCard().getStaticEffects()) {
                Pass active = activePass(gameData);
                if (active != null && active.excludedProtectionSourceIds.contains(slot.permanent().getId())
                        && isAttachmentProtectionGrant(effect)) {
                    continue;
                }
                if (effect instanceof GraveyardStaticEffect || effect instanceof WrappedStackStaticEffect) {
                    continue;
                }
                if (isConditionalWrapper(effect) && !admitsConditionalWrapper(effect, layer)) {
                    if (CONDITIONS_VERIFIED && layer == Layer.L4_TYPE && isSelfAnimation(withoutCondition(effect))) {
                        throw new IllegalStateException("Only the pass can make a permanent a creature: make the condition of "
                                + slot.permanent().getCard().getName() + " one that ConditionBoardStability knows");
                    }
                    continue;
                }
                LayerClassifier.LayerClassification classification = classifyOrNull(effect);
                if (classification == null || !classification.layers().contains(layer)) {
                    continue;
                }
                // Layer 3 (CR 613.2c): the pass applies the WORDS of the ability as rewritten
                // by the source's text changes; the transform preserves the effect's class, so
                // the classification of the original stands.
                CardEffect rewritten = TextChangeTransformer.transform(
                        effect, gameData.textReplacements(slot.permanent().getId()), globalWordChange);
                long effectTimestamp = effect instanceof GrantColorEffect chosen && chosen.ofChosenColor()
                        && chosen.subject() instanceof PermanentSubject.Source
                        ? Math.max(timestampOf(slot.permanent()), slot.permanent().getChosenColorTimestamp())
                        : timestampOf(slot.permanent());
                instances.add(new EffectInstance(slot, rewritten, effect, null,
                        classification.characteristicDefining() || isPrintedSelfColorDefinition(effect),
                        effectTimestamp, slot.position()));
            }
        }
        int graveyardPosition = slots.size();
        if (anyGraveyardStaticSource(gameData) && !gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)) {
            for (UUID controllerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
            if (graveyard == null) {
                continue;
            }
            for (Card card : graveyard) {
                List<CardEffect> staticEffects = card.getStaticEffects();
                if (staticEffects.stream().noneMatch(GraveyardStaticEffect.class::isInstance)) {
                    continue;
                }
                Permanent sourcePermanent = new Permanent(card);
                PermanentSlot source = new PermanentSlot(controllerId, sourcePermanent, graveyardPosition++);
                for (CardEffect effect : staticEffects) {
                    if (!(effect instanceof GraveyardStaticEffect)
                            || (isConditionalWrapper(effect) && !admitsConditionalWrapper(effect, layer))) {
                        continue;
                    }
                    LayerClassifier.LayerClassification classification = classifyOrNull(effect);
                    if (classification == null || !classification.layers().contains(layer)) {
                        continue;
                    }
                    CardEffect rewritten = TextChangeTransformer.transform(
                            effect, gameData.textReplacements(sourcePermanent.getId()), globalWordChange);
                    instances.add(new EffectInstance(source, rewritten, effect, null,
                            classification.characteristicDefining(), gameData.graveyardTimestamp(card.getId()),
                            source.position()));
                }
            }
            }
        }
        int stackPosition = graveyardPosition;
        for (StackEntry spell : stackStaticSources(gameData)) {
            // CR 113.6: an instant or sorcery's abilities function while it is on the stack.
            PermanentSlot source = new PermanentSlot(spell.getControllerId(), Permanent.forSpellOnStack(spell),
                    stackPosition++);
            for (CardEffect effect : spell.getCard().getStaticEffects()) {
                if (!(effect instanceof WrappedStackStaticEffect)) {
                    continue;
                }
                LayerClassifier.LayerClassification classification = classifyOrNull(effect);
                if (classification == null || !classification.layers().contains(layer)) {
                    continue;
                }
                instances.add(new EffectInstance(source, effect, effect, null,
                        classification.characteristicDefining(), spell.getStackTimestamp(), source.position()));
            }
        }
        int schemePosition = stackPosition;
        for (UUID ownerId : gameData.orderedPlayerIds) {
            for (Card scheme : gameData.faceUpSchemes(ownerId)) {
                // CR 314.4: a face-up scheme's static abilities affect the game from the command zone.
                PermanentSlot source = new PermanentSlot(ownerId, new Permanent(scheme), schemePosition++);
                for (CardEffect effect : scheme.getStaticEffects()) {
                    if (isConditionalWrapper(effect) && !admitsConditionalWrapper(effect, layer)) {
                        continue;
                    }
                    LayerClassifier.LayerClassification classification = classifyOrNull(effect);
                    if (classification == null || !classification.layers().contains(layer)) {
                        continue;
                    }
                    instances.add(new EffectInstance(source, effect, effect, null,
                            classification.characteristicDefining(), 0, source.position()));
                }
            }
        }
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    var classification = classifyOrNull(effect);
                    if (classification != null && classification.layers().contains(layer)) {
                        instances.add(new EffectInstance(null, effect, effect, null, false,
                                planar.getTimestamp(), Integer.MAX_VALUE, planar, null));
                    }
                }
            }
        }
        if (layer == Layer.L6_ABILITIES) {
            // CR 114.4: an emblem's abilities function in the command zone; CR 613.7a: with the emblem's timestamp. Its
            // base power and toughness are read by the layer 7b step itself, and none changes anything else before 7c.
            synchronized (gameData.emblems) {
                for (Emblem emblem : gameData.emblems) {
                    for (CardEffect effect : emblem.staticEffects()) {
                        LayerClassifier.LayerClassification classification = isConditionalWrapper(effect)
                                ? null : classifyOrNull(effect);
                        if (classification != null && classification.layers().contains(layer)) {
                            instances.add(new EffectInstance(null, effect, effect, null, false, emblem.timestamp(),
                                    Integer.MAX_VALUE, null, emblem));
                        }
                    }
                }
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (isConditionalWrapper(floating.effect())
                        && !admitsConditionalWrapper(floating.effect(), layer)) {
                    continue;
                }
                LayerClassifier.LayerClassification classification = classifyOrNull(floating.effect());
                if (classification == null || !classification.layers().contains(layer)) {
                    continue;
                }
                PermanentSlot source = floating.sourcePermanentId() != null
                        ? slotsById.get(floating.sourcePermanentId()) : null;
                instances.add(new EffectInstance(source, floating.effect(), floating.effect(), floating,
                        classification.characteristicDefining(),
                        floating.timestamp(), Integer.MAX_VALUE));
            }
        }
        if (layer == Layer.L6_ABILITIES) {
            for (PermanentSlot slot : slots) {
                Permanent permanent = slot.permanent();
                if (permanent.isSuspected()) {
                    // CR 701.60c: the abilities it has while suspected, given when it became suspected (CR 613.7b).
                    for (CardEffect grant : List.of(
                            new GrantKeywordEffect(Keyword.MENACE, Subjects.target(), Duration.PERMANENT),
                            new GrantEffectEffect(new CantBlockEffect(), Subjects.target()))) {
                        FloatingContinuousEffect suspected = new FloatingContinuousEffect(
                                UUID.randomUUID(), "suspected", null, slot.controllerId(), grant, permanent.getId(),
                                null, null, Duration.PERMANENT, permanent.getSuspectedTimestamp());
                        instances.add(new EffectInstance(null, grant, grant, suspected, false,
                                suspected.timestamp(), slot.position()));
                    }
                }
                if (permanent.getCounters().isEmpty()) {
                    continue;
                }
                if (permanent.getCounterCount(CounterType.PRIMEVAL) > 0) {
                    PrimevalCounterEffect primeval = new PrimevalCounterEffect();
                    FloatingContinuousEffect counterEffect = new FloatingContinuousEffect(
                            UUID.randomUUID(), "primeval counter", null, slot.controllerId(),
                            primeval, permanent.getId(), null, null, Duration.PERMANENT,
                            permanent.getCounterTimestamp(CounterType.PRIMEVAL));
                    instances.add(new EffectInstance(null, primeval, primeval, counterEffect, false,
                            counterEffect.timestamp(), slot.position()));
                }
                for (CounterType counterType : permanent.getCounters().keySet()) {
                    Keyword keyword = counterType.grantedKeyword();
                    if (keyword == null || permanent.getCounterCount(counterType) <= 0) {
                        continue;
                    }
                    GrantKeywordEffect grant = new GrantKeywordEffect(
                            keyword, Subjects.target(), Duration.PERMANENT);
                    FloatingContinuousEffect counterEffect = new FloatingContinuousEffect(
                            UUID.randomUUID(), keyword.name().toLowerCase() + " counter", null,
                            slot.controllerId(), grant, permanent.getId(), null, null,
                            Duration.PERMANENT, permanent.getCounterTimestamp(counterType));
                    instances.add(new EffectInstance(null, grant, grant, counterEffect, false,
                            counterEffect.timestamp(), slot.position()));
                }
                for (CounterType counterType : permanent.getCounters().keySet()) {
                    CardColor hexproofColor = counterType.hexproofFromColor();
                    if (hexproofColor == null || permanent.getCounterCount(counterType) <= 0) {
                        continue;
                    }
                    GrantEffectEffect grant = new GrantEffectEffect(
                            TargetingRestrictionEffect.hexproofFromColors(Set.of(hexproofColor)), Subjects.target());
                    FloatingContinuousEffect counterEffect = new FloatingContinuousEffect(
                            UUID.randomUUID(), "hexproof from " + hexproofColor.name().toLowerCase() + " counter",
                            null, slot.controllerId(), grant, permanent.getId(), null, null,
                            Duration.PERMANENT, permanent.getCounterTimestamp(counterType));
                    instances.add(new EffectInstance(null, grant, grant, counterEffect, false,
                            counterEffect.timestamp(), slot.position()));
                }
            }
        }
        instances.sort(Comparator.comparing((EffectInstance i) -> !i.characteristicDefining())
                .thenComparingLong(EffectInstance::timestamp)
                .thenComparingInt(EffectInstance::position)
                .thenComparingInt(i -> abilityRemovalRank(i.effect())));
        return instances;
    }

    private static boolean anyGraveyardStaticSource(GameData gameData) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                for (CardEffect effect : card.getStaticEffects()) {
                    if (effect instanceof GraveyardStaticEffect) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A conditional static ability, which the pass applies only when {@link #admitsConditionalWrapper} lets it. */
    private static boolean isConditionalWrapper(CardEffect effect) {
        return effect instanceof ConditionalEffect
                || effect instanceof EnchantedPermanentConditionalEffect;
    }

    /**
     * Whether a conditional wrapper takes part in the board computation for the layer being collected: when its
     * condition reads nothing beyond what {@link #computeBoardFingerprint} hashes ({@link ConditionBoardStability}), so
     * that a memoized board never holds an outdated verdict. Its effect then applies in timestamp and dependency order
     * with every other effect of that layer (CR 613.7, 613.8), its condition judged against the board as of the effects
     * applied so far. Any other conditional static ability is applied by the static-bonus assembly, after the pass, its
     * condition judged on every query.
     *
     * <p>The filter of an {@code EnchantedPermanentConditionalEffect} is its condition. In layer 4 it is admitted when
     * its branches are purely type-changing (Aerial Modification's "as long as enchanted permanent is a Vehicle, it's a
     * creature"), since the assembly replays a layer 4 effect of the pass instead of running it. In layer 6 one that may
     * take all abilities is admitted whatever its filter reads: an ability granted before it would survive it otherwise.
     */
    private static boolean admitsConditionalWrapper(CardEffect effect, Layer layer) {
        if (effect instanceof EnchantedPermanentConditionalEffect enchanted) {
            return switch (layer) {
                case L4_TYPE -> changesOnlyTypes(enchanted);
                case L5_COLOR, L7B_SET_PT -> ConditionBoardStability.readsOnlyFingerprintedState(enchanted.filter());
                case L6_ABILITIES -> losesEveryAbility(enchanted.ifMatch()) || losesEveryAbility(enchanted.ifNotMatch())
                        || ConditionBoardStability.readsOnlyFingerprintedState(enchanted.filter());
                default -> false;
            };
        }
        if (!(effect instanceof ConditionalEffect conditional)) {
            return false;
        }
        return switch (layer) {
            // The layer 3 step of the pass applies a conditional name and nothing else conditional.
            case L3_TEXT -> conditional.wrapped() instanceof SetNameEffect
                    && ConditionBoardStability.readsOnlyFingerprintedState(conditional.condition());
            case L4_TYPE, L5_COLOR, L6_ABILITIES, L7B_SET_PT ->
                    ConditionBoardStability.readsOnlyFingerprintedState(conditional.condition());
            default -> false;
        };
    }

    private static boolean losesEveryAbility(CardEffect effect) {
        return effect instanceof LosesAllAbilitiesEffect loss && loss.losesEveryAbility();
    }

    /**
     * Whether what {@code effect} does in layers 5 to 7 still applies once its source has lost its abilities: it belongs
     * to an ability that started to apply in layer 3 or 4 (CR 613.6).
     */
    public static boolean appliesDespiteAbilityLoss(CardEffect effect) {
        return sameAbilityEarlierPart(effect) != null;
    }

    /**
     * Whether every branch of the wrapper applies in layer 4 and in no other layer. The pass then applies the whole
     * ability, which the static-bonus assembly replays instead of evaluating the wrapper again.
     */
    private static boolean changesOnlyTypes(EnchantedPermanentConditionalEffect conditional) {
        LayerClassifier.LayerClassification classification = classifyOrNull(conditional);
        return classification != null && classification.layers().equals(Set.of(Layer.L4_TYPE));
    }

    /**
     * The layer 3 or 4 effect that the given static effect (or the effect a {@link ConditionalEffect}
     * wraps) is the layer 6 or 7b companion of, or {@code null} when the effect is not grouped with one.
     */
    private static CardEffect sameAbilityEarlierPart(CardEffect effect) {
        CardEffect inner = withoutCondition(effect);
        if (effect instanceof ConditionalEffect && isSelfAnimation(inner)
                || isSetAnimation(inner)
                || inner instanceof AnimateNoncreatureArtifactsEffect
                || inner instanceof AllLandsAreCreaturesEffect
                || inner instanceof EnchantedPermanentBecomesCreatureEffect) {
            // "As long as it's your turn, Gideon is a 4/4 creature", "each other non-Aura enchantment is a creature
            // ... base power and base toughness each equal to its mana value" (with or without "as long as you
            // control five or more enchantments"), an Aura's "enchanted land is a 2/2 creature": one ability whose
            // layer 4 part (the type change) and layer 7b part (the base P/T) are the same effect. So is the layer 6
            // part of an animation, its keywords.
            return effect;
        }
        return inner instanceof SameAbilityPart part ? part.sameAbilityEarlierPart() : null;
    }

    private static CardEffect withoutCondition(CardEffect effect) {
        return effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
    }

    private static boolean isSelfAnimation(CardEffect effect) {
        return effect instanceof AnimatePermanentsEffect animate
                && animate.subject() instanceof PermanentSubject.Source;
    }

    /**
     * Whether {@code effect} is the continuous animation of a set of permanents ("each non-Equipment artifact you control
     * is a 4/4 Elemental creature"). Its layer 4 part records what it animated, and its keywords and base power and
     * toughness then apply to exactly those permanents (CR 613.6).
     */
    private static boolean isSetAnimation(CardEffect effect) {
        return effect instanceof AnimatePermanentsEffect animate
                && animate.subject() instanceof PermanentSubject.ControlledBy;
    }

    /** Equal-timestamp tie-break within one source: lose-all, then keyword removals, then grants. */
    private static int abilityRemovalRank(CardEffect effect) {
        if (effect instanceof LosesAllAbilitiesEffect
                || effect instanceof PrimevalCounterEffect) return 0;
        if (effect instanceof RemoveKeywordEffect || effect instanceof RemoveAllLandwalkAbilitiesEffect) return 1;
        return 2;
    }

    // ===== within-layer application: CDA first, then dependency-ordered (CR 613.2b/613.8) =====

    /** Applies one collected instance of a layer against the given (real or trial) board. */
    @FunctionalInterface
    private interface InstanceApplier {
        void apply(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                   Map<UUID, PermanentSlot> slotsById, LayeredBoardState board);
    }

    /**
     * Applies a layer's collected instances: the characteristic-defining prefix first (CR
     * 613.2b — {@link #collectInstances} sorts CDAs to the front), then the remaining
     * instances in CR 613.8 dependency order (falling back to the collection's timestamp
     * order for independent effects and dependency loops). The dependency computation runs
     * against the states as of the CDA applications, matching when the non-CDA instances
     * would apply.
     */
    private void applyInstances(GameData gameData, List<EffectInstance> instances,
                                List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
                                LayeredBoardState board, InstanceApplier applier) {
        int split = 0;
        while (split < instances.size() && instances.get(split).characteristicDefining()) {
            applier.apply(gameData, instances.get(split), slots, slotsById, board);
            split++;
        }
        List<EffectInstance> rest = instances.subList(split, instances.size());
        for (EffectInstance instance : orderByDependency(gameData, rest, slots, slotsById, board, applier)) {
            applier.apply(gameData, instance, slots, slotsById, board);
        }
    }

    /**
     * CR 613.8a "whether the effect exists": a STATIC-slot instance stops applying once its
     * source's abilities are gone as of the layers (and same-layer instances) applied so far —
     * a land-type-setting effect removed the source's printed abilities in layer 4 (CR 305.7),
     * or, for layer 6 and later only, a "loses all abilities" hit the source ({@code
     * includeLoseAll}; the removal happens in layer 6 and is not retroactive on layers 1-5, so
     * layer 4/5 instances of a lose-all'd source still apply — a changeling under a lose-all
     * keeps its types). Floating effects are the one-shot results of already-resolved
     * spells/abilities and exist independently of their source.
     */
    private static boolean staticSourceAbilitiesGone(EffectInstance instance, LayeredBoardState board,
                                                     boolean includeLoseAll) {
        if (instance.floating() != null || instance.source() == null) {
            return false;
        }
        CharacteristicState state = board.states().get(instance.source().permanent().getId());
        if (state == null) {
            return false;
        }
        if (state.getGrantedStaticEffects().stream().anyMatch(effect -> effect == instance.original())) {
            return false;
        }
        boolean ownEffectRemovedItself = board.selfInflictedLoseAll().contains(instance.source().permanent().getId());
        return state.isPrintedAbilitiesRemoved() || (includeLoseAll
                && ((state.isLosesAllAbilities() && !ownEffectRemovedItself)
                || state.isLosesAllNonManaAbilities()));
    }

    /**
     * CR 613.8: orders a layer's non-CDA instances so every effect applies after the effects it
     * depends on. The relation is computed by trial application against copies of the current
     * states: instance A's fingerprint is the map of per-permanent operations it produces (see
     * {@link RecordingCharacteristicState}); A depends on B when the fingerprint changes once B
     * is applied first — covering existence (A's source's ability is gone and A produces
     * nothing), the affected set (A's scope matches different permanents), and what A attempts
     * to do. The relation is computed once against the layer-entry states (the CR strictly
     * re-evaluates dependencies after each application; the difference is theoretical) and
     * topologically sorted; independent effects and ties keep timestamp order, and the members
     * of a dependency loop apply together in timestamp order, before any effect that waits for
     * the loop (CR 613.8b, {@link #firstClosedLoop}). Skipped entirely for 0 or 1
     * instances — the overwhelmingly common case.
     *
     * <p>Each instance's own trial also records its {@link DependencyFootprint}, and a pair is
     * only trial-applied when B wrote something A read, so k instances that touch different
     * things (Equipment granting keywords to the creature they are attached to) cost k trials
     * instead of k². {@code -DdisableLayerDependencyPruning=true} trial-applies every pair;
     * {@code -DverifyLayerDependencyPruning=true} (on in the test JVMs) also trial-applies the
     * skipped pairs, a bounded sample of them on a layer with many instances
     * ({@link DependencyPairSample}), and throws when one is a dependency.</p>
     */
    private List<EffectInstance> orderByDependency(GameData gameData, List<EffectInstance> instances,
                                                   List<PermanentSlot> slots,
                                                   Map<UUID, PermanentSlot> slotsById,
                                                   LayeredBoardState board, InstanceApplier applier) {
        if (instances.size() <= 1) {
            return instances;
        }
        Pass pass = ACTIVE_PASS.get();
        if (pass == null || pass.board != board) {
            // Trials must swap the active pass's board; without one (never the case in
            // production — computeBoardState always runs under beginPass) keep timestamp order.
            return instances;
        }
        Map<EffectInstance, Trial> baseTrials = new IdentityHashMap<>();
        for (EffectInstance instance : instances) {
            baseTrials.put(instance, trial(gameData, pass, List.of(instance), List.of(), slots, slotsById, board, applier));
        }
        Map<EffectInstance, Set<EffectInstance>> dependsOn = dependencyRelation(gameData, pass, instances,
                baseTrials, slots, slotsById, board, applier);
        if (dependsOn.isEmpty()) {
            return instances;
        }
        // Kahn's algorithm preferring the collection's (timestamp, position) order; when no
        // remaining instance is dependency-free a loop exists — CR 613.8b ignores the
        // dependencies within it and applies the loop in timestamp order.
        List<EffectInstance> remaining = new ArrayList<>(instances);
        Set<EffectInstance> remainingSet = Collections.newSetFromMap(new IdentityHashMap<>());
        remainingSet.addAll(remaining);
        List<EffectInstance> ordered = new ArrayList<>(instances.size());
        while (!remaining.isEmpty()) {
            List<EffectInstance> picks = null;
            for (EffectInstance candidate : remaining) {
                Set<EffectInstance> deps = dependsOn.get(candidate);
                if (deps == null || deps.stream().noneMatch(remainingSet::contains)) {
                    picks = List.of(candidate);
                    break;
                }
            }
            if (picks == null) {
                picks = firstClosedLoop(remaining, remainingSet, dependsOn);
            }
            for (EffectInstance chosen : picks) {
                ordered.add(chosen);
                remaining.removeIf(instance -> instance == chosen);
                remainingSet.remove(chosen);
            }
        }
        return ordered;
    }

    /**
     * The dependency loop to apply next when every remaining instance waits for another (CR 613.8b): the loop whose
     * members wait only for one another, not for an instance outside it, in the {@code remaining} (timestamp,
     * position) order. Of several such loops, the one with the earliest member. An instance that waits for a loop
     * without being part of it (each loop member's result changes what it does, but not the other way round) is
     * never picked here: it applies after the loop, as a dependent effect.
     *
     * <p>Reached from an instance, the instances it waits for, directly or through others, are a loop with nothing
     * outside it to wait for exactly when each of them waits for that instance in turn. Some instance passes,
     * because the remaining ones all wait for something.</p>
     */
    private static List<EffectInstance> firstClosedLoop(List<EffectInstance> remaining,
                                                        Set<EffectInstance> remainingSet,
                                                        Map<EffectInstance, Set<EffectInstance>> dependsOn) {
        for (EffectInstance candidate : remaining) {
            Set<EffectInstance> waitedFor = waitedFor(candidate, remainingSet, dependsOn);
            if (waitedFor.stream().allMatch(member -> member == candidate
                    || waitedFor(member, remainingSet, dependsOn).contains(candidate))) {
                return remaining.stream().filter(waitedFor::contains).toList();
            }
        }
        throw new IllegalStateException("Every remaining instance waits for another, yet no loop was found");
    }

    /** {@code instance} and every remaining instance it waits for, directly or through others. */
    private static Set<EffectInstance> waitedFor(EffectInstance instance, Set<EffectInstance> remainingSet,
                                                 Map<EffectInstance, Set<EffectInstance>> dependsOn) {
        Set<EffectInstance> reached = Collections.newSetFromMap(new IdentityHashMap<>());
        java.util.ArrayDeque<EffectInstance> frontier = new java.util.ArrayDeque<>();
        reached.add(instance);
        frontier.add(instance);
        while (!frontier.isEmpty()) {
            for (EffectInstance dependency : dependsOn.getOrDefault(frontier.poll(), Set.of())) {
                if (remainingSet.contains(dependency) && reached.add(dependency)) {
                    frontier.add(dependency);
                }
            }
        }
        return reached;
    }

    /**
     * Which instances each instance depends on: A depends on B when trial-applying B first
     * changes A's fingerprint. A pair is skipped when B's own trial recorded no operations, and,
     * unless pruning is disabled, when B's trial wrote nothing A's trial read.
     */
    private Map<EffectInstance, Set<EffectInstance>> dependencyRelation(
            GameData gameData, Pass pass, List<EffectInstance> instances, Map<EffectInstance, Trial> baseTrials,
            List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
            LayeredBoardState board, InstanceApplier applier) {
        Map<EffectInstance, Set<EffectInstance>> dependsOn = new IdentityHashMap<>();
        DependencyPairSample verified = DependencyPairSample.of(instances.size());
        for (int i = 0; i < instances.size(); i++) {
            EffectInstance a = instances.get(i);
            Trial aTrial = baseTrials.get(a);
            for (int j = 0; j < instances.size(); j++) {
                if (i == j) continue;
                EffectInstance b = instances.get(j);
                Trial bTrial = baseTrials.get(b);
                // An instance that produced no operations cannot change what another does.
                if (bTrial.fingerprint().isEmpty()) continue;
                boolean pruned = !DEPENDENCY_PRUNING_DISABLED
                        && !bTrial.footprint().mayChangeWhatIsReadBy(aTrial.footprint());
                if (pruned && !(DEPENDENCY_PRUNING_VERIFIED && verified.contains(i, j))) continue;
                Map<UUID, List<String>> withB =
                        trial(gameData, pass, List.of(a), List.of(b), slots, slotsById, board, applier).fingerprint();
                if (withB.equals(aTrial.fingerprint())) continue;
                if (pruned) {
                    throw new IllegalStateException("CR 613.8 dependency pruning missed a dependency: "
                            + describe(gameData, a) + " depends on " + describe(gameData, b));
                }
                dependsOn.computeIfAbsent(a, key -> Collections.newSetFromMap(new IdentityHashMap<>())).add(b);
            }
        }
        for (List<EffectInstance> parts : partsBySource(instances)) {
            addDependenciesOnParts(gameData, pass, instances, parts, baseTrials, dependsOn, slots, slotsById, board,
                    applier);
        }
        return dependsOn;
    }

    /** The instances of each permanent whose static abilities have several in the layer. */
    private static List<List<EffectInstance>> partsBySource(List<EffectInstance> instances) {
        Map<Permanent, List<EffectInstance>> bySource = new IdentityHashMap<>();
        List<List<EffectInstance>> several = new ArrayList<>();
        for (EffectInstance instance : instances) {
            if (instance.floating() == null && instance.source() != null) {
                List<EffectInstance> parts = bySource.computeIfAbsent(instance.source().permanent(),
                        key -> new ArrayList<>());
                parts.add(instance);
                if (parts.size() == 2) {
                    several.add(parts);
                }
            }
        }
        return several;
    }

    /**
     * Adds the dependencies on what the {@code parts} of one permanent's abilities do together: "enchanted permanent is
     * a Forest land" is two instances, and only both of them take the abilities of a nonland permanent (CR 305.7), so
     * an effect of that permanent depends on the pair and on neither alone (CR 613.8a). It then waits for all of them.
     *
     * <p>Tried only where the parts can add up to more than each alone: one of them reads what another writes, or the
     * other instance reads what several of them write.
     */
    private void addDependenciesOnParts(GameData gameData, Pass pass, List<EffectInstance> instances,
                                        List<EffectInstance> parts, Map<EffectInstance, Trial> baseTrials,
                                        Map<EffectInstance, Set<EffectInstance>> dependsOn,
                                        List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
                                        LayeredBoardState board, InstanceApplier applier) {
        boolean interacting = parts.stream().anyMatch(part -> parts.stream().anyMatch(other -> other != part
                && baseTrials.get(other).footprint().mayChangeWhatIsReadBy(baseTrials.get(part).footprint())));
        DependencyFootprint together = interacting
                ? trial(gameData, pass, parts, List.of(), slots, slotsById, board, applier).footprint() : null;
        for (EffectInstance instance : instances) {
            if (parts.stream().anyMatch(part -> part == instance)
                    || dependsOn.getOrDefault(instance, Set.of()).containsAll(parts)) {
                continue;
            }
            Trial alone = baseTrials.get(instance);
            boolean affected = interacting ? together.mayChangeWhatIsReadBy(alone.footprint())
                    : parts.stream().filter(part -> baseTrials.get(part).footprint()
                            .mayChangeWhatIsReadBy(alone.footprint())).count() > 1;
            if (!affected) {
                continue;
            }
            List<EffectInstance> known = parts.stream()
                    .filter(dependsOn.getOrDefault(instance, Set.of())::contains).toList();
            Trial before = known.isEmpty() ? alone
                    : trial(gameData, pass, List.of(instance), known, slots, slotsById, board, applier);
            if (!trial(gameData, pass, List.of(instance), parts, slots, slotsById, board, applier)
                    .fingerprint().equals(before.fingerprint())) {
                dependsOn.computeIfAbsent(instance, key -> Collections.newSetFromMap(new IdentityHashMap<>()))
                        .addAll(parts);
            }
        }
    }

    private static String describe(GameData gameData, EffectInstance instance) {
        return provenanceSourceName(gameData, instance) + ":" + instance.effect().getClass().getSimpleName()
                + "@" + instance.timestamp();
    }

    /**
     * One dependency trial's result: the operations the trial-applied instance recorded per
     * permanent, and, for an instance's own trial (no {@code first}), what it read and wrote.
     */
    private record Trial(Map<UUID, List<String>> fingerprint, DependencyFootprint footprint) {
    }

    /**
     * Trial-applies {@code first} and then {@code tried} onto recording
     * copies of the board's states and side tables. A state is copied when the trial first reads
     * it ({@link TrialStates}). The trial board copies the layer-4 filter verdicts (CR 613.6 —
     * later-layer parts keep the layer-4-determined sets during trials too), the land-type
     * overrides, the layer-4 contributions (what keeps a layer-6 part applying after its ability is
     * removed) and the other side tables, while the managed-effect bookkeeping starts empty; all of it is discarded afterwards. The active pass's board is
     * swapped for the duration so handlers and nested queries read the trial states.
     *
     * <p>A trial with nothing {@code first} records its {@link DependencyFootprint}: the states record
     * their reads and writes, the side tables record the keys read through
     * {@link ReadTrackingSet} and {@link ReadTrackingMap}, and the keys written are found by
     * comparing each side table with its starting content at the end. The
     * provenance tables are display output nothing reads during the pass, so they are not
     * tracked.</p>
     */
    private Trial trial(GameData gameData, Pass pass, List<EffectInstance> tried, List<EffectInstance> first,
                        List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
                        LayeredBoardState board, InstanceApplier applier) {
        DependencyFootprint footprint = first.isEmpty() ? new DependencyFootprint() : null;
        TrialStates trialStates = new TrialStates(board.states(), footprint);
        Map<PermanentPredicate, Map<UUID, Boolean>> trialVerdicts = new IdentityHashMap<>();
        board.l4FilterVerdicts().forEach((filter, verdicts) -> trialVerdicts.put(filter, new HashMap<>(verdicts)));
        LayeredBoardState trialTables = new LayeredBoardState(trialStates,
                new HashMap<>(board.landTypeOverrides()), copyStaticAnimations(board.staticAnimations()),
                Collections.newSetFromMap(new IdentityHashMap<>()), copyL4Contributions(board.l4Contributions()),
                trialVerdicts, Collections.newSetFromMap(new IdentityHashMap<>()),
                new HashSet<>(board.l56Touched()), new HashMap<>(board.basePt7b()),
                new HashSet<>(board.switchedPt7d()), new HashMap<>(), new HashMap<>(),
                new HashMap<>(board.devotionModifiers()), new HashSet<>(board.selfInflictedLoseAll()));
        LayeredBoardState trialBoard = footprint == null ? trialTables : readTracking(trialTables, footprint);
        LayeredBoardState saved = pass.board;
        pass.board = trialBoard;
        try {
            for (EffectInstance instance : first) {
                applier.apply(gameData, instance, slots, slotsById, trialBoard);
            }
            trialStates.startRecording();
            for (EffectInstance instance : tried) {
                applier.apply(gameData, instance, slots, slotsById, trialBoard);
            }
        } finally {
            pass.board = saved;
        }
        if (footprint != null) {
            recordSideTableWrites(footprint, board, trialTables);
        }
        return new Trial(trialStates.fingerprint(), footprint);
    }

    /** The trial board with each tracked side table recording the keys read into {@code footprint}. */
    private static LayeredBoardState readTracking(LayeredBoardState tables, DependencyFootprint footprint) {
        return new LayeredBoardState(tables.states(),
                new ReadTrackingMap<>(tables.landTypeOverrides(), BoardTable.LAND_TYPE_OVERRIDES, footprint),
                new ReadTrackingMap<>(tables.staticAnimations(), BoardTable.STATIC_ANIMATIONS, footprint),
                new ReadTrackingSet<>(tables.managedL4Effects(), BoardTable.MANAGED_L4_EFFECTS, footprint),
                new ReadTrackingMap<>(tables.l4Contributions(), BoardTable.L4_CONTRIBUTIONS, footprint),
                new ReadTrackingMap<>(tables.l4FilterVerdicts(), BoardTable.L4_FILTER_VERDICTS, footprint),
                new ReadTrackingSet<>(tables.managedL56Effects(), BoardTable.MANAGED_L56_EFFECTS, footprint),
                new ReadTrackingSet<>(tables.l56Touched(), BoardTable.L56_TOUCHED, footprint),
                new ReadTrackingMap<>(tables.basePt7b(), BoardTable.BASE_PT_7B, footprint),
                new ReadTrackingSet<>(tables.switchedPt7d(), BoardTable.SWITCHED_PT_7D, footprint),
                tables.provenance(), tables.grantedEffectProvenance(),
                new ReadTrackingMap<>(tables.devotionModifiers(), BoardTable.DEVOTION_MODIFIERS, footprint),
                new ReadTrackingSet<>(tables.selfInflictedLoseAll(), BoardTable.SELF_INFLICTED_LOSE_ALL,
                        footprint));
    }

    /**
     * Records as written every side-table key whose entry differs between the layer-entry
     * {@code board} and the {@code trial} tables after the instance applied. The managed-effect
     * tables start empty in a trial, so every entry there was written by it.
     */
    private static void recordSideTableWrites(DependencyFootprint footprint, LayeredBoardState board,
                                              LayeredBoardState trial) {
        recordWrites(footprint, BoardTable.LAND_TYPE_OVERRIDES, board.landTypeOverrides(), trial.landTypeOverrides());
        recordWrites(footprint, BoardTable.STATIC_ANIMATIONS, board.staticAnimations(), trial.staticAnimations());
        recordWrites(footprint, BoardTable.MANAGED_L4_EFFECTS, Collections.emptySet(), trial.managedL4Effects());
        recordWrites(footprint, BoardTable.L4_CONTRIBUTIONS, board.l4Contributions(), trial.l4Contributions());
        recordWrites(footprint, BoardTable.L4_FILTER_VERDICTS, board.l4FilterVerdicts(), trial.l4FilterVerdicts());
        recordWrites(footprint, BoardTable.MANAGED_L56_EFFECTS, Collections.emptySet(), trial.managedL56Effects());
        recordWrites(footprint, BoardTable.L56_TOUCHED, board.l56Touched(), trial.l56Touched());
        recordWrites(footprint, BoardTable.BASE_PT_7B, board.basePt7b(), trial.basePt7b());
        recordWrites(footprint, BoardTable.SWITCHED_PT_7D, board.switchedPt7d(), trial.switchedPt7d());
        recordWrites(footprint, BoardTable.DEVOTION_MODIFIERS, board.devotionModifiers(), trial.devotionModifiers());
        recordWrites(footprint, BoardTable.SELF_INFLICTED_LOSE_ALL, board.selfInflictedLoseAll(),
                trial.selfInflictedLoseAll());
    }

    /** A trial's own copy of the per-instance animation sets, so its writes never reach the board's. */
    private static Map<CardEffect, Set<UUID>> copyStaticAnimations(Map<CardEffect, Set<UUID>> animations) {
        Map<CardEffect, Set<UUID>> copy = new IdentityHashMap<>();
        animations.forEach((effect, ids) -> copy.put(effect, new HashSet<>(ids)));
        return copy;
    }

    private static Map<CardEffect, Map<UUID, L4Contribution>> copyL4Contributions(
            Map<CardEffect, Map<UUID, L4Contribution>> contributions) {
        Map<CardEffect, Map<UUID, L4Contribution>> copy = new IdentityHashMap<>();
        contributions.forEach((effect, perTarget) -> copy.put(effect, new HashMap<>(perTarget)));
        return copy;
    }

    private static <E> void recordWrites(DependencyFootprint footprint, BoardTable table, Set<E> before,
                                         Set<E> after) {
        for (E element : after) {
            if (!before.contains(element)) {
                footprint.write(table, element);
            }
        }
        for (E element : before) {
            if (!after.contains(element)) {
                footprint.write(table, element);
            }
        }
    }

    private static <K, V> void recordWrites(DependencyFootprint footprint, BoardTable table, Map<K, V> before,
                                            Map<K, V> after) {
        after.forEach((key, value) -> {
            if (!before.containsKey(key) || !Objects.equals(before.get(key), value)) {
                footprint.write(table, key);
            }
        });
        for (K key : before.keySet()) {
            if (!after.containsKey(key)) {
                footprint.write(table, key);
            }
        }
    }

    // ===== layer 4 =====

    private void applyLayer3(GameData gameData, List<PermanentSlot> slots,
                             Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        applyInstances(gameData, collectInstances(gameData, slots, slotsById, Layer.L3_TEXT),
                slots, slotsById, board, this::applyL3Instance);
    }

    private void applyDevotionModifiers(GameData gameData, List<PermanentSlot> slots,
                                        Map<UUID, PermanentSlot> slotsById,
                                        LayeredBoardState board) {
        if (slots.stream().noneMatch(slot -> slot.permanent().getCard().getStaticEffects().stream()
                .anyMatch(IncreaseDevotionEffect.class::isInstance))) {
            return;
        }
        for (EffectInstance instance : collectInstances(gameData, slots, slotsById, Layer.L6_ABILITIES)) {
            PermanentSlot source = instance.source();
            if (source == null || instance.floating() != null || source.controllerId() == null) {
                continue;
            }
            StaticEffectHandler handler = staticEffectRegistry.getSelfHandler(instance.effect());
            if (handler == null) {
                continue;
            }
            StaticBonusAccumulator harvested = new StaticBonusAccumulator();
            handler.apply(new StaticEffectContext(source.permanent(), source.permanent(),
                    source.controllerId(), true, gameData), instance.effect(), harvested);
            if (harvested.getDevotionBonus() != 0) {
                board.devotionModifiers().merge(source.controllerId(), harvested.getDevotionBonus(), Integer::sum);
            }
        }
    }

    private void applyL3Instance(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                 Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        if (instance.effect() instanceof ConditionalEffect conditional
                && conditional.wrapped() instanceof SetNameEffect setName) {
            manage(board, instance);
            PermanentSlot source = instance.source();
            if (source == null || !conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStaticEffect(source.permanent(), source.controllerId()))) {
                return;
            }
            for (PermanentSlot target : scopeTargets(gameData, instance, setName.subject(), null,
                    slots, slotsById, board)) {
                board.states().get(target.permanent().getId()).setName(setName.name());
                record(board, instance, target, new L4Contribution(List.of(), false, false));
            }
        } else if (instance.effect() instanceof SetNameEffect setName) {
            for (PermanentSlot target : scopeTargets(gameData, instance, setName.subject(), null,
                    slots, slotsById, board)) {
                board.states().get(target.permanent().getId()).setName(setName.name());
            }
        } else if (instance.effect() instanceof SetChosenNameAndCreatureTypeEffect set) {
            if (instance.source() == null || instance.source().permanent().getChosenName() == null) return;
            for (PermanentSlot target : scopeTargets(gameData, instance, set.subject(), null,
                    slots, slotsById, board)) {
                board.states().get(target.permanent().getId()).setName(
                        instance.source().permanent().getChosenName());
            }
        }
    }

    private void applyLayer4(GameData gameData, List<PermanentSlot> slots,
                             Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        applyInstances(gameData, collectInstances(gameData, slots, slotsById, Layer.L4_TYPE),
                slots, slotsById, board, this::applyL4Instance);
        applyMatchCreatureTypeErrata(gameData, board);
        removeSubtypesWithoutCardTypes(slots, board);
    }

    /**
     * Replaces creature types for the rest of the match once an errata source has been revealed,
     * independent of whether that source is still on the battlefield (Ruff, Underdog Champ).
     */
    private void applyMatchCreatureTypeErrata(GameData gameData, LayeredBoardState board) {
        if (gameData.matchCreatureTypeErrata.isEmpty()) {
            return;
        }
        for (CharacteristicState state : board.states().values()) {
            gameData.matchCreatureTypeErrata.forEach((from, to) -> {
                if (state.hasSubtype(from)) {
                    state.removeSubtypesIf(from::equals);
                    state.addSubtype(to);
                }
            });
        }
    }

    private void applyL4Instance(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                 Map<UUID, PermanentSlot> slotsById,
                                 LayeredBoardState board) {
        // CR 613.8a(1)/CR 305.7: the source's printed abilities were removed by an
        // earlier-applied layer-4 land-type setter — this instance no longer exists.
        // (A layer-6 lose-all does NOT suppress layer-4 contributions; see the helper.)
        if (staticSourceAbilitiesGone(instance, board, false)) {
            manage(board, instance);
            return;
        }
        applyL4Effect(gameData, instance, instance.effect(), slots, slotsById, board);
    }

    /**
     * Applies one layer-4 effect on behalf of an instance. Split out of
     * {@link #applyL4Instance} so an admitted {@link ConditionalEffect} whose condition held can
     * hand its wrapped effect straight back in, keeping the instance's source, timestamp and
     * CR 613.6 bookkeeping.
     */
    private void applyL4Effect(GameData gameData, EffectInstance instance, CardEffect effect,
                               List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
                               LayeredBoardState board) {
        Map<UUID, CharacteristicState> states = board.states();
        Map<UUID, List<CardSubtype>> landTypeOverrides = board.landTypeOverrides();
        switch (effect) {
            case ErrataCreatureTypeForMatchEffect errata -> {
                manage(board, instance);
                gameData.matchCreatureTypeErrata.put(errata.from(), errata.to());
            }
            case GrantSubtypeEffect grant -> {
                manage(board, instance);
                CardSubtype subtype = grant.subtypeFor(instance.source() == null ? null : instance.source().permanent());
                if (subtype == null) return;
                for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(), grant.filter(), slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (!grant.overriding()) {
                        state.addSubtype(subtype);
                    } else if (BASIC_LAND_SUBTYPES.contains(subtype)) {
                        setLandType(state, target.permanent().getId(), subtype, landTypeOverrides);
                    } else if (CardSubtype.artifactTypes().contains(subtype)) {
                        state.removeSubtypesIf(CardSubtype.artifactTypes()::contains);
                        state.addSubtype(subtype);
                    } else {
                        setCreatureType(state, subtype);
                    }
                    boolean landSubtypeOverride = grant.overriding()
                            && BASIC_LAND_SUBTYPES.contains(subtype);
                    record(board, instance, target, new L4Contribution(
                            subtype, grant.overriding() && !landSubtypeOverride,
                            landSubtypeOverride, null, null));
                }
            }
            case GrantSubtypesToSelfEffect grant -> {
                manage(board, instance);
                PermanentSlot source = instance.source();
                if (source == null) return;
                CharacteristicState state = states.get(source.permanent().getId());
                grant.grantedSubtypes().forEach(state::addSubtype);
                record(board, instance, source,
                        new L4Contribution(grant.grantedSubtypes(), false, false));
            }
            case GrantAllCreatureTypesToOwnCreaturesEffect grant -> {
                manage(board, instance);
                List<CardSubtype> allCreatureTypes = new ArrayList<>();
                for (CardSubtype subtype : CardSubtype.values()) {
                    if (subtype.isCreatureType()) {
                        allCreatureTypes.add(subtype);
                    }
                }
                for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(), grant.filter(),
                        slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    allCreatureTypes.forEach(state::addSubtype);
                    record(board, instance, target, new L4Contribution(allCreatureTypes, false, false));
                }
            }
            case SetCreatureTypesToImprintedCreatureEffect setTypes -> {
                manage(board, instance);
                PermanentSlot source = instance.source();
                if (source == null) return;
                Card imprinted = gameData.getImprintedCard(source.permanent().getCard());
                if (imprinted == null
                        || gameData.findExiledCard(imprinted.getId()) == null
                        || !gameQueryService.cardHasType(imprinted, CardType.CREATURE, gameData)) {
                    return;
                }
                CharacteristicState state = states.get(source.permanent().getId());
                if (state == null) return;
                List<CardSubtype> subtypes = new ArrayList<>();
                imprinted.getSubtypes().stream()
                        .filter(CardSubtype::isCreatureType)
                        .forEach(subtypes::add);
                setTypes.retainedSubtypes().stream()
                        .filter(CardSubtype::isCreatureType)
                        .forEach(subtypes::add);
                setCreatureTypes(state, subtypes);
                record(board, instance, source, new L4Contribution(subtypes, true, false));
            }
            case GrantCardTypeEffect grant -> {
                manage(board, instance);
                for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(), grant.filter(), slots, slotsById, board)) {
                    states.get(target.permanent().getId()).addCardType(grant.cardType());
                    record(board, instance, target, new L4Contribution(
                        null, false, false, grant.cardType(), null));
                }
            }
            case SetCardTypesEffect set -> {
                manage(board, instance);
                if (set.subject() instanceof PermanentSubject.Source
                        && Duration.WHILE_ATTACHED.equals(set.duration())
                        && (instance.source() == null || !instance.source().permanent().isAttached())) {
                    return;
                }
                for (PermanentSlot target : scopeTargets(gameData, instance, set.subject(), null, slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    state.overrideCardTypes(set.cardTypes());
                    removeSubtypesOfLostCardTypes(state);
                    record(board, instance, target, new L4Contribution(
                            List.of(), false, false, null, null, true,
                            List.copyOf(set.cardTypes())));
                }
            }
            case RemoveCardTypeFromAttachedPermanentEffect remove -> {
                manage(board, instance);
                if (Duration.WHILE_ATTACHED.equals(remove.duration())
                        && (instance.source() == null || !instance.source().permanent().isAttached())) {
                    return;
                }
                for (PermanentSlot target : scopeTargets(gameData, instance, remove.subject(), null,
                        slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    state.removeCardType(remove.cardType());
                    removeSubtypesOfLostCardTypes(state);
                    List<CardType> retainedTypes = List.copyOf(state.getCardTypes());
                    state.overrideCardTypes(retainedTypes);
                    record(board, instance, target, new L4Contribution(
                            List.of(), false, false, null, null, true,
                            retainedTypes));
                }
            }
            case PlaneswalkersWithLoyaltyBecomeCreaturesEffect ignored -> {
                manage(board, instance);
                for (PermanentSlot target : slots) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (isSource(instance, target)
                            || state == null
                            || !state.hasCardType(CardType.PLANESWALKER)
                            || target.permanent().getCounterCount(CounterType.LOYALTY) <= 0) {
                        continue;
                    }
                    state.overrideCardTypes(Set.of(CardType.CREATURE));
                    removeSubtypesOfLostCardTypes(state);
                    board.recordStaticAnimation(instance.original(), target.permanent().getId());
                    record(board, instance, target, new L4Contribution(
                            List.of(), false, false, null, null, true,
                            List.of(CardType.CREATURE)));
                }
            }
            case GrantSupertypeEffect grant -> {
                manage(board, instance);
                for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(), grant.filter(), slots, slotsById, board)) {
                    states.get(target.permanent().getId()).addSupertype(grant.supertype());
                    record(board, instance, target, new L4Contribution(
                            null, false, false, null, grant.supertype()));
                }
            }
            case LoseSupertypeEffect lose -> {
                for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                    states.get(target.permanent().getId()).removeSupertype(lose.supertype());
                }
            }
            case GrantChosenSubtypeToOwnCreaturesEffect grant -> {
                manage(board, instance);
                if (instance.source() == null) return;
                CardSubtype chosen = instance.source().permanent().getChosenSubtype();
                if (chosen == null) return;
                for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(), grant.filter(), slots, slotsById, board)) {
                    if (grant.overriding()) {
                        setCreatureType(states.get(target.permanent().getId()), chosen);
                    } else {
                        states.get(target.permanent().getId()).addSubtype(chosen);
                    }
                    record(board, instance, target, new L4Contribution(
                            chosen, grant.overriding(), false, null, null));
                }
            }
            case SetChosenNameAndCreatureTypeEffect set -> {
                manage(board, instance);
                if (instance.source() == null) return;
                CardSubtype chosen = instance.source().permanent().getChosenSubtype();
                if (chosen == null) return;
                for (PermanentSlot target : scopeTargets(gameData, instance, set.subject(), null,
                        slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    setCreatureType(state, chosen);
                    record(board, instance, target, new L4Contribution(chosen, true, false, null, null));
                }
            }
            case GrantChosenBasicLandTypeToOwnLandsEffect ignored -> {
                manage(board, instance);
                if (instance.source() == null) return;
                CardSubtype chosen = instance.source().permanent().getChosenSubtype();
                if (chosen == null) return;
                for (PermanentSlot target : scopeTargets(gameData, instance, LANDS_YOU_CONTROL, null,
                        slots, slotsById, board)) {
                    states.get(target.permanent().getId()).addSubtype(chosen);
                    record(board, instance, target, new L4Contribution(
                            chosen, false, false, null, null));
                }
            }
            case EnchantedPermanentBecomesTypeEffect becomes -> {
                manage(board, instance);
                for (PermanentSlot target : scopeTargets(gameData, instance, ATTACHED, null, slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (becomes.isBasicLandSubtype()) {
                        setLandTypes(state, target.permanent().getId(), becomes.subtypes(), landTypeOverrides);
                    } else {
                        setCreatureTypes(state, becomes.subtypes());
                    }
                    record(board, instance, target, new L4Contribution(
                            becomes.subtypes(), true, becomes.isBasicLandSubtype()));
                }
            }
            case EnchantedPermanentBecomesCreatureEffect becomes -> {
                // NOT managed: the colour and base P/T are contributed by the effect's static
                // handler in the accumulator pass, so its handler must keep running during
                // assembly. Here we only add the creature type + subtypes to the state so the
                // enchanted permanent reads as a creature for other layer-4+ effects (lords).
                for (PermanentSlot target : scopeTargets(gameData, instance, ATTACHED, null, slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (becomes.powerToughnessEqualsManaValue()
                            && state.hasCardType(CardType.CREATURE)) {
                        continue;
                    }
                    state.addCardType(CardType.CREATURE);
                    for (CardSubtype subtype : becomes.subtypes()) {
                        state.addSubtype(subtype);
                    }
                    record(board, instance, target, new L4Contribution(
                            becomes.subtypes(), false, false, CardType.CREATURE, null, false));
                }
            }
            case NonbasicLandsBecomeTypeEffect becomes -> {
                manage(board, instance);
                for (PermanentSlot target : slots) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (state.hasCardType(CardType.LAND)
                            && !state.getSupertypes().contains(CardSupertype.BASIC)) {
                        setLandType(state, target.permanent().getId(), becomes.subtype(), landTypeOverrides);
                        record(board, instance, target, new L4Contribution(
                                becomes.subtype(), true, true, null, null));
                    }
                }
            }
            case LoseAllLandTypesEffect lose when lose.supertype() != null -> {
                manage(board, instance);
                for (PermanentSlot target : scopeTargets(gameData, instance, lose.subject(), lose.filter(),
                        slots, slotsById, board)) {
                    states.get(target.permanent().getId()).removeSupertype(lose.supertype());
                }
            }
            case LoseAllLandTypesEffect lose when lose.subtypes() != null -> {
                for (PermanentSlot target : scopeTargets(gameData, instance, lose.subject(), lose.filter(),
                        slots, slotsById, board)) {
                    states.get(target.permanent().getId()).removeSubtypesIf(lose.subtypes()::contains);
                }
            }
            case LoseAllLandTypesEffect lose -> {
                manage(board, instance);
                for (PermanentSlot target : scopeTargets(gameData, instance, lose.subject(), lose.filter(),
                        slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (!state.hasCardType(CardType.LAND)) continue;
                    state.removeSubtypesIf(LAND_SUBTYPES::contains);
                    landTypeOverrides.put(target.permanent().getId(), List.of());
                    record(board, instance, target, new L4Contribution(List.of(), true, true));
                }
            }
            case AnimateNoncreatureArtifactsEffect animation -> {
                // NOT managed: the effect also contributes to 7b (and 6), so its handler keeps running during
                // assembly (setting the animated flag). The permanents it animates here are kept per instance:
                // its layer 6 and 7b parts apply to exactly them (CR 613.6), whatever they are by then. The
                // filter is judged against the states as of the layer-4 effects applied so far (CR 613.1d), so
                // "noncreature" skips what an earlier effect already made a creature.
                for (PermanentSlot target : staticAnimationTargets(gameData, instance, animation, slots, slotsById,
                        board)) {
                    Permanent permanent = target.permanent();
                    states.get(permanent.getId()).addCardType(CardType.CREATURE);
                    board.recordStaticAnimation(instance.original(), permanent.getId());
                    record(board, instance, target, new L4Contribution(
                            null, false, false, CardType.CREATURE, null));
                }
            }
            case AllLandsAreCreaturesEffect animateLands -> {
                // The lands it names now are the ones its colour and base P/T apply to (CR 613.6), those that
                // were creatures already included. The assembly has nothing to add.
                for (PermanentSlot target : slots) {
                    if (isSource(instance, target)) continue;
                    Permanent permanent = target.permanent();
                    CharacteristicState state = states.get(permanent.getId());
                    if (state.hasCardType(CardType.LAND)
                            && subjectResolutionService.names(gameData, instance.source().permanent(),
                                    instance.source().controllerId(), target.controllerId(), permanent,
                                    animateLands.subject(), typeLayerReads)
                            && (animateLands.requiredSubtype() == null
                                    || state.hasSubtype(animateLands.requiredSubtype()))) {
                        state.addCardType(CardType.CREATURE);
                        board.recordStaticAnimation(instance.original(), permanent.getId());
                    }
                }
            }
            case LoseAllCreatureTypesEffect lose -> {
                if (instance.floating() != null) {
                    for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                        CharacteristicState state = states.get(target.permanent().getId());
                        state.removeSubtypesIf(CardSubtype::isCreatureType);
                    }
                } else {
                    applyStaticInstanceViaHandlers(gameData, instance, slots, board, true,
                            (target, harvested) -> {
                                if (!harvested.isSubtypeOverriding()) {
                                    return;
                                }
                                CharacteristicState state = states.get(target.permanent().getId());
                                state.removeSubtypesIf(CardSubtype::isCreatureType);
                                record(board, instance, target, new L4Contribution(List.of(), true, false));
                            });
                }
            }
            case RemoveCardTypeFromTargetPermanentEffect remove -> {
                for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    state.removeCardType(remove.cardType());
                    removeSubtypesOfLostCardTypes(state);
                }
            }
            case GrantKeywordEffect grant -> {
                // Only changeling grants are classified into layer 4: "gains all creature
                // types" defines the object's creature types (CR 702.73a), so the keyword is
                // made visible to later-layer subtype filters here — an Elf lord with an
                // EARLIER timestamp still boosts the target (no CR 613.8 dependency needed).
                // The keyword itself is (re-)applied and removable in layer 6.
                if (grant.keywords().contains(Keyword.CHANGELING)) {
                    for (PermanentSlot target : scopeTargets(gameData, instance, grant.subject(),
                            grant.filter(), slots, slotsById, board)) {
                        states.get(target.permanent().getId()).addKeyword(Keyword.CHANGELING);
                        for (CardSubtype subtype : CardSubtype.values()) {
                            if (subtype.isCreatureType()) {
                                states.get(target.permanent().getId()).addSubtype(subtype);
                            }
                        }
                    }
                }
            }
            case ConditionalEffect conditional -> {
                // Reached only for the wrappers admitted by admitsConditionalWrapper. The
                // condition is evaluated against the states as of the layer-4 instances applied
                // so far, so Silverskin Armor's "equipped creature is an artifact" (CR 613.1d)
                // already counts toward Rusted Relic's metalcraft once CR 613.8 dependency
                // ordering has put the Armor first. Every other wrapper stays uncollected and
                // keeps being evaluated per query by the static-bonus assembly.
                PermanentSlot conditionSource = instance.source();
                if (conditionSource == null) return;
                if (conditionEvaluationService.isMet(gameData, conditional.condition(),
                        ConditionContext.forStaticEffect(conditionSource.permanent(),
                                conditionSource.controllerId()))) {
                    applyL4Effect(gameData, instance, conditional.wrapped(), slots, slotsById, board);
                }
            }
            case EnchantedPermanentConditionalEffect conditional -> {
                // Admitted only when both branches change nothing but types. The enchanted permanent is
                // judged as of the layer-4 instances applied so far, as for a ConditionalEffect.
                manage(board, instance);
                PermanentSlot source = instance.source();
                PermanentSlot enchanted = source == null || !source.permanent().isAttached()
                        ? null : slotsById.get(source.permanent().getAttachedTo());
                if (enchanted == null) return;
                CardEffect active = matchesL4Filter(enchanted, conditional.filter(), board, gameData,
                        source.permanent(), source.controllerId())
                        ? conditional.ifMatch() : conditional.ifNotMatch();
                if (active != null) {
                    applyL4Effect(gameData, instance, active, slots, slotsById, board);
                }
            }
            case AnimatePermanentsEffect animate -> {
                if (animate.subject() instanceof PermanentSubject.ControlledBy) {
                    for (PermanentSlot target : scopeTargets(gameData, instance, animate.subject(),
                            animate.filter(), slots, slotsById, board)) {
                        CharacteristicState state = states.get(target.permanent().getId());
                        if (state == null) continue;
                        state.addCardType(CardType.CREATURE);
                        animate.grantedCardTypes().forEach(state::addCardType);
                        animate.grantedSubtypes().forEach(state::addSubtype);
                        if (animate.grantedKeywords().contains(Keyword.CHANGELING)) {
                            state.addKeyword(Keyword.CHANGELING);
                            for (CardSubtype subtype : CardSubtype.values()) {
                                if (subtype.isCreatureType()) state.addSubtype(subtype);
                            }
                        }
                        record(board, instance, target, new L4Contribution(List.of(), false, false));
                    }
                    return;
                }
                // NOT managed: the base P/T, colour, subtypes and keywords are contributed by the
                // legacy self-handler during assembly (StaticEffectSupport
                // .applySelfOnlyConditionalStaticEffect), which must keep running. Layer 4 records
                // only the type change, so the rest of the pass sees the animated permanent as a
                // creature — a later layer-6 grant to "creatures you control", another layer-4
                // effect's scope filter, and March of the Machines' noncreature test.
                List<PermanentSlot> targets;
                if (animate.subject() instanceof PermanentSubject.Source) {
                    PermanentSlot animated = instance.source();
                    if (animated == null) return;
                    targets = List.of(animated);
                } else if (instance.floating() != null) {
                    targets = floatingTargets(gameData, instance, slots, slotsById, board);
                } else {
                    return;
                }
                for (PermanentSlot target : targets) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (state == null) continue;
                    if (animate.cardTypeOverriding()) {
                        // "He's a 3/4 Ninja creature" sets the card types instead of adding to them
                        // (CR 205.1a), so a planeswalker stops being one (Kaito, Bane of Nightmares).
                        Set<CardType> types = EnumSet.of(CardType.CREATURE);
                        types.addAll(animate.grantedCardTypes());
                        state.overrideCardTypes(types);
                        removeSubtypesOfLostCardTypes(state);
                    }
                    state.addCardType(CardType.CREATURE);
                    for (CardType grantedType : animate.grantedCardTypes()) {
                        state.addCardType(grantedType);
                    }
                    if (animate.replacesCreatureTypes()
                            && animate.grantedSubtypes().stream().anyMatch(CardSubtype::isCreatureType)) {
                        state.removeSubtypesIf(CardSubtype::isCreatureType);
                    }
                    for (CardSubtype subtype : animate.grantedSubtypes()) {
                        state.addSubtype(subtype);
                    }
                    if (animate.grantedKeywords().contains(Keyword.CHANGELING)) {
                        CardSubtype.creatureTypes().forEach(state::addSubtype);
                    }
                    if (isSelfAnimation(animate)) {
                        record(board, instance, target, new L4Contribution(List.of(), false, false));
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Marks a pure-L4 effect as owned by the pass so its recorded contributions can be replayed
     *  during assembly. Keyed by
     *  the ORIGINAL (pre-text-change) instance — the assembly iterates the card's slots. */
    private static void manage(LayeredBoardState board, EffectInstance instance) {
        board.managedL4Effects().add(instance.original());
    }

    private static void record(LayeredBoardState board, EffectInstance instance, PermanentSlot target,
                               L4Contribution contribution) {
        board.l4Contributions()
                .computeIfAbsent(instance.original(), key -> new HashMap<>())
                .put(target.permanent().getId(), contribution);
    }

    /** "Becomes a [land type]": clears the other land types, replaces the intrinsic mana
     *  ability, and removes the land's printed abilities — all as part of the layer-4 type
     *  change itself (CR 305.7), which is what makes an Urborg-style ability-granting land
     *  dependent on Blood Moon (CR 613.8). Later-timestamp setters overwrite the recorded
     *  override. */
    private void setLandType(CharacteristicState state, UUID permanentId, CardSubtype subtype,
                             Map<UUID, List<CardSubtype>> landTypeOverrides) {
        setLandTypes(state, permanentId, List.of(subtype), landTypeOverrides);
    }

    /** "Becomes [land types]" (one or more basic land types), CR 305.7. */
    private void setLandTypes(CharacteristicState state, UUID permanentId, List<CardSubtype> subtypes,
                              Map<UUID, List<CardSubtype>> landTypeOverrides) {
        state.removeSubtypesIf(LAND_SUBTYPES::contains);
        for (CardSubtype subtype : subtypes) {
            state.addSubtype(subtype);
        }
        if (state.hasCardType(CardType.LAND)) {
            // CR 305.7 only strips lands; setting a basic land type on a non-land (nothing in
            // the pool does this today) would not remove its abilities.
            state.removePrintedAbilities();
        }
        landTypeOverrides.put(permanentId, List.copyOf(subtypes));
    }

    /** "Is a [creature type]" (overriding): clears the other creature types, then adds. */
    private void setCreatureType(CharacteristicState state, CardSubtype subtype) {
        setCreatureTypes(state, List.of(subtype));
    }

    /**
     * Replaces every creature subtype with the given ones ("enchanted creature is a Demon Spirit").
     */
    private void setCreatureTypes(CharacteristicState state, List<CardSubtype> subtypes) {
        state.removeSubtypesIf(CardSubtype::isCreatureType);
        subtypes.forEach(state::addSubtype);
    }

    private static final PermanentSubject ATTACHED = Subjects.attached();
    private static final PermanentSubject LANDS_YOU_CONTROL = StaticEffectSupport.LANDS_YOU_CONTROL;

    private static boolean isSource(EffectInstance instance, PermanentSlot target) {
        return instance.source() != null && instance.source().permanent() == target.permanent();
    }

    /**
     * The permanents an {@link AnimateNoncreatureArtifactsEffect} animates as layer 4 applies it: those its subject
     * names that match its filter, both judged against the states as of the layer-4 effects applied so far. A floating
     * copy (Titania's Song's effect continuing after it left) has no source left to judge the subject from, and names
     * every permanent its filter matches.
     */
    private List<PermanentSlot> staticAnimationTargets(GameData gameData, EffectInstance instance,
                                                       AnimateNoncreatureArtifactsEffect animation,
                                                       List<PermanentSlot> slots, Map<UUID, PermanentSlot> slotsById,
                                                       LayeredBoardState board) {
        FloatingContinuousEffect floating = instance.floating();
        if (floating == null) {
            return scopeTargets(gameData, instance, animation.subject(), animation.filter(), slots, slotsById, board);
        }
        List<PermanentSlot> targets = new ArrayList<>();
        for (PermanentSlot slot : slots) {
            if (matchesL4Filter(slot, animation.filter(), board, gameData, null, floating.controllerId(),
                    floating.sourcePermanentId())) {
                targets.add(slot);
            }
        }
        return targets;
    }

    /**
     * The permanents a static ability's {@code subject} names that match the effect's own {@code filter}, as layer 3 or
     * 4 applies it (a floating effect's are the permanents it is on). Membership is the resolver's static check, its
     * creature and land reads answered from the states as of the instances applied so far; the filter's verdict is
     * memoized per filter instance (CR 613.6), never per subject. {@code source()} and {@code attached()} judge their
     * one candidate.
     */
    private List<PermanentSlot> scopeTargets(GameData gameData, EffectInstance instance, PermanentSubject subject,
                                             PermanentPredicate filter, List<PermanentSlot> slots,
                                             Map<UUID, PermanentSlot> slotsById,
                                             LayeredBoardState board) {
        if (instance.floating() != null) {
            return floatingTargets(gameData, instance, slots, slotsById, board);
        }
        PermanentSlot source = instance.source();
        Permanent sourcePermanent = source == null ? null : source.permanent();
        UUID sourceControllerId = source == null ? null : source.controllerId();
        List<PermanentSlot> targets = new ArrayList<>();
        switch (subject) {
            case PermanentSubject.Source ignored -> addIfNamed(gameData, source, sourcePermanent, sourceControllerId,
                    subject, filter, board, targets);
            case PermanentSubject.Attached ignored -> addIfNamed(gameData,
                    sourcePermanent == null || !sourcePermanent.isAttached()
                            ? null : slotsById.get(sourcePermanent.getAttachedTo()),
                    sourcePermanent, sourceControllerId, subject, filter, board, targets);
            default -> {
                for (PermanentSlot slot : slots) {
                    addIfNamed(gameData, slot, sourcePermanent, sourceControllerId, subject, filter, board, targets);
                }
            }
        }
        return targets;
    }

    private void addIfNamed(GameData gameData, PermanentSlot slot, Permanent sourcePermanent, UUID sourceControllerId,
                            PermanentSubject subject, PermanentPredicate filter, LayeredBoardState board,
                            List<PermanentSlot> targets) {
        if (slot != null
                && subjectResolutionService.names(gameData, sourcePermanent, sourceControllerId, slot.controllerId(),
                slot.permanent(), subject, typeLayerReads)
                && matchesL4Filter(slot, filter, board, gameData, sourcePermanent, sourceControllerId)) {
            targets.add(slot);
        }
    }

    /**
     * The static membership check's reads during the layered pass: creature and land from the states of the board this
     * thread's pass is building (a dependency trial's board while one runs), so a pass never re-enters itself.
     */
    private static final class TypeLayerReads implements SubjectResolutionService.StaticReads {

        @Override
        public boolean isCreature(GameData gameData, Permanent permanent) {
            CharacteristicState state = buildingState(permanent);
            return state != null ? state.hasCardType(CardType.CREATURE) : permanent.getCard().hasType(CardType.CREATURE);
        }

        @Override
        public boolean matchesLeaf(GameData gameData, Permanent permanent, PermanentPredicate leaf) {
            if (!(leaf instanceof PermanentIsLandPredicate)) {
                throw new UnsupportedOperationException("No layered-pass read for " + leaf);
            }
            CharacteristicState state = buildingState(permanent);
            return state != null && state.hasCardType(CardType.LAND);
        }

        @Override
        public boolean matchesFilter(StaticEffectContext context, Permanent permanent, PermanentPredicate filter) {
            throw new UnsupportedOperationException("The layered pass judges an effect's filter itself");
        }

        private static CharacteristicState buildingState(Permanent permanent) {
            return ACTIVE_PASS.get().board.states().get(permanent.getId());
        }
    }

    private List<PermanentSlot> floatingTargets(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                                Map<UUID, PermanentSlot> slotsById,
                                                LayeredBoardState board) {
        FloatingContinuousEffect floating = instance.floating();
        if (floating == null) {
            return List.of();
        }
        if (floating.affectedPermanentId() != null) {
            PermanentSlot slot = slotsById.get(floating.affectedPermanentId());
            if (slot != null && !matchesL4Filter(slot, floating.scope(), board, gameData,
                    instance.source() == null ? null : instance.source().permanent(), floating.controllerId(),
                    floating.sourcePermanentId())) {
                return List.of();
            }
            return slot == null ? List.of() : List.of(slot);
        }
        if (floating.scope() != null) {
            List<PermanentSlot> targets = new ArrayList<>();
            PermanentSlot source = floating.sourcePermanentId() == null
                    ? null : slotsById.get(floating.sourcePermanentId());
            for (PermanentSlot slot : slots) {
                if (matchesL4Filter(slot, floating.scope(), board, gameData,
                        source == null ? null : source.permanent(),
                        source == null ? floating.controllerId() : source.controllerId(),
                        floating.sourcePermanentId())) {
                    targets.add(slot);
                }
            }
            return targets;
        }
        return List.of();
    }

    private boolean matchesL4Filter(PermanentSlot slot, PermanentPredicate filter,
                                    LayeredBoardState board, GameData gameData,
                                    Permanent sourcePermanent, UUID sourceControllerId) {
        return matchesL4Filter(slot, filter, board, gameData, sourcePermanent,
                sourceControllerId, sourcePermanent == null ? null : sourcePermanent.getId());
    }

    private boolean matchesL4Filter(PermanentSlot slot, PermanentPredicate filter,
                                    LayeredBoardState board, GameData gameData,
                                    Permanent sourcePermanent, UUID sourceControllerId,
                                    UUID sourcePermanentId) {
        if (filter == null) return true;
        FilterContext context = sourcePermanent == null && sourceControllerId == null
                && sourcePermanentId == null ? null
                : (gameData == null ? FilterContext.empty() : FilterContext.of(gameData))
                .withSourceControllerId(sourceControllerId)
                .withSourcePermanentSnapshot(sourcePermanent)
                .withSourcePermanentId(sourcePermanentId);
        boolean matches = predicateEvaluationService.matchesPermanentPredicate(
                board.states().get(slot.permanent().getId()), slot.permanent(), filter,
                context);
        board.l4FilterVerdicts()
                .computeIfAbsent(filter, key -> new HashMap<>())
                .put(slot.permanent().getId(), matches);
        return matches;
    }

    /**
     * The layer-4 verdict of the given filter instance for the given permanent, or {@code null}
     * when no pass is active or the filter was not evaluated for that permanent in layer 4.
     * Consulted by the legacy static-effect filter funnel so effect parts sharing a layer-4
     * part's filter apply to the layer-4-determined set (CR 613.6) instead of re-evaluating
     * against the finished states (where a self-referencing filter would negate its own output).
     */
    public static Boolean activeL4FilterVerdict(PermanentPredicate filter, UUID permanentId) {
        Pass pass = ACTIVE_PASS.get();
        if (pass == null || pass.board == null) return null;
        Map<UUID, Boolean> verdicts = pass.board.l4FilterVerdicts().get(filter);
        return verdicts == null ? null : verdicts.get(permanentId);
    }

    // ===== layers 5 and 6 =====

    /**
     * Seeds the legacy one-shot color and ability state that has not been migrated to floating
     * effects yet, then snapshots the seeded baseline. Mirrors {@code Permanent.getEffectiveColor}
     * and {@code Permanent.hasKeyword}: perpetually gained keywords add, the
     * legacy "loses all abilities until end of turn" flag clears everything at seed time (so
     * later-timestamp layered grants still apply, matching the old accumulator behavior).
     */
    private void seedLegacyColorAndAbilityState(GameData gameData, Permanent permanent,
                                                CharacteristicState state,
                                                List<TextReplacement> globalWordChange) {
        // The object's own printed protection is an ability: a layer-6 "loses all abilities"
        // with any timestamp removes it (protection grants applied later re-add). Seeded with
        // the object's text changes applied (CR 613.2c): Mind Bend rewriting "black" to "blue"
        // on Paladin en-Vec changes what its printed protection protects from.
        if (!permanent.isFaceDown()) {
            Set<Keyword> printedKeywords = permanent.getCard().getKeywords();
            Set<Keyword> rewrittenKeywords = TextChangeTransformer.transformKeywords(
                    printedKeywords, gameData.textReplacements(permanent.getId()));
            for (Keyword keyword : printedKeywords) {
                if (!rewrittenKeywords.contains(keyword)) {
                    state.removeKeyword(keyword);
                }
            }
            Set<Keyword> perpetuallyRemoved = gameData.perpetualCardRemovedKeywords
                    .getOrDefault(permanent.getCard().getId(), Set.of());
            for (Keyword keyword : printedKeywords) {
                if (perpetuallyRemoved.contains(keyword)) {
                    state.removeKeyword(keyword);
                }
            }
            state.addKeywords(keepingPerpetualRemovals(gameData, permanent.getCard().getId(), rewrittenKeywords));
            // Fixed and chosen colours read nothing but the object; a set that reads the board waits for layer 6.
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (effect instanceof ProtectionFromColorsEffect protection && protection.subject() == null
                        && !protection.colorSet().readsBoard()) {
                    ProtectionFromColorsEffect rewritten = (ProtectionFromColorsEffect)
                            TextChangeTransformer.transform(protection, gameData.textReplacements(permanent.getId()),
                                    globalWordChange);
                    state.addProtectionColors(gameQueryService.protectionRules().protectionColorsForStaticEvaluation(
                            gameData, rewritten, permanent, null));
                }
            }
        }

        state.snapshotPrintedTriggerKeywords();
        // A keyword printed more than once ("Prowess, prowess") is that many instances (CR 702.108b).
        if (!permanent.isFaceDown()) {
            permanent.getCard().getExtraPrintedKeywordInstances()
                    .forEach(state::addPerpetualTriggerKeywordInstances);
        }
        // Perpetual keywords are part of the card; a face-down permanent has none of its card's text (CR 708.2a).
        if (!permanent.isFaceDown()) {
            if (permanent.getOriginalCard() != null
                    && !permanent.getOriginalCard().getId().equals(permanent.getCard().getId())) {
                // A copy keeps what its physical card gained before it became one.
                state.addKeywords(keepingPerpetualRemovals(gameData, permanent.getCard().getId(),
                        gameData.perpetualCardKeywords.getOrDefault(permanent.getOriginalCard().getId(), Set.of())));
            }
            state.addKeywords(keepingPerpetualRemovals(gameData, permanent.getCard().getId(),
                    gameData.perpetualCardKeywords.getOrDefault(permanent.getCard().getId(), Set.of())));
            gameData.perpetualCardExtraKeywordInstances
                    .getOrDefault(permanent.getCard().getId(), Map.of())
                    .forEach(state::addPerpetualTriggerKeywordInstances);
        }
        state.snapshotSeededCharacteristics();
    }

    /**
     * Seeds the abilities the permanent's card has perpetually gained: triggered ones as their grant, the effects of
     * static ones and the activated ones. A perpetual change is made to the card, not an effect with a duration
     * (CR 611.2a), so like the printed abilities they precede every effect and any "loses all abilities" removes
     * them. Each grant of an equal ability is its own instance (CR 113.2c); an activated ability is listed once.
     * A face-down permanent has none of its card's text (CR 708.2a), so none are seeded until it is turned face up.
     * Returns whether it seeded any.
     */
    private static boolean seedPerpetualAbilities(GameData gameData, Permanent permanent, CharacteristicState state) {
        if (permanent.getOriginalCard() == null || permanent.isFaceDown()) {
            return false;
        }
        boolean seeded = false;
        List<UUID> cardIds = new ArrayList<>(List.of(permanent.getOriginalCard().getId()));
        if (!cardIds.contains(permanent.getCard().getId())) {
            cardIds.add(permanent.getCard().getId());
        }
        List<ActivatedAbility> activated = new ArrayList<>();
        for (UUID cardId : cardIds) {
            for (Ability ability : gameData.perpetualAbilities(cardId)) {
                switch (ability) {
                    case TriggeredAbility triggered -> {
                        state.addStaticEffect(new GrantTriggeredAbilityEffect(triggered, Subjects.source()));
                        seeded = true;
                    }
                    case StaticAbility statik -> {
                        statik.effects().forEach(state::addStaticEffect);
                        seeded = true;
                    }
                    case ActivatedAbility activatedAbility -> {
                        // A graveyard ability ("it perpetually gains unearth") isn't one of the permanent's.
                        if (activatedAbility.functionsIn(Zone.BATTLEFIELD)
                                && !activated.contains(activatedAbility)) {
                            activated.add(activatedAbility);
                            state.addActivatedAbility(activatedAbility);
                            seeded = true;
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        return seeded;
    }

    /**
     * The subtypes correlated with a card type the permanent doesn't have are gone while it doesn't have it (CR 205.1a),
     * and it can't gain one either (CR 205.3d).
     */
    private static void removeSubtypesOfLostCardTypes(CharacteristicState state) {
        SUBTYPES_BY_CARD_TYPES.forEach(state::removeSubtypesWithoutCardType);
    }

    /**
     * Once every layer-4 effect has applied: a subtype given to a permanent without a card type it corresponds to isn't
     * gained (CR 205.3d). Judged here rather than as each effect applies, since the effect that gives the permanent
     * the card type may be newer ("it becomes an Angel in addition to its other types" on a Vehicle crewed again
     * later).
     */
    private static void removeSubtypesWithoutCardTypes(List<PermanentSlot> slots, LayeredBoardState board) {
        for (PermanentSlot slot : slots) {
            CharacteristicState state = board.states().get(slot.permanent().getId());
            removeSubtypesOfLostCardTypes(state);
        }
    }

    /**
     * Whether the finished layer 4 left the permanent without a card type the subtype corresponds to, so that it
     * doesn't have the subtype whatever effect gives it one (CR 205.3d).
     */
    public static boolean lacksCardTypeFor(CharacteristicState state, CardSubtype subtype) {
        for (Map.Entry<Set<CardType>, Predicate<CardSubtype>> entry : SUBTYPES_BY_CARD_TYPES.entrySet()) {
            if (entry.getValue().test(subtype)) {
                return entry.getKey().stream().noneMatch(state::hasCardType);
            }
        }
        return false;
    }

    /**
     * Seeds the card types, subtypes and supertypes the permanent's card has perpetually gained, the colours it
     * perpetually became and the colours of the mana it perpetually incorporated, and drops its printed creature types
     * when it perpetually became a creature type. A perpetual change is made to the card, not an effect with a
     * duration (CR 611.2a), so it is part of the characteristics every layer starts from, as the card's printed ones
     * are; a face-down permanent has none of its card's characteristics (CR 708.2a). The colour chosen for a commander
     * before the game is seeded the same way, as a characteristic-defining ability applies before other effects
     * (CR 613.3, 903.4b).
     */
    private static void seedPerpetualCardTypes(GameData gameData, Permanent permanent, CharacteristicState state) {
        if (permanent.getOriginalCard() == null || permanent.isFaceDown()) {
            return;
        }
        UUID cardId = permanent.getOriginalCard().getId();
        if (gameData.perpetualCreatureTypeReplacedCardIds.contains(cardId)) {
            state.removeSubtypesIf(CardSubtype::isCreatureType);
        }
        gameData.perpetualCardTypes.getOrDefault(cardId, Set.of()).forEach(state::addCardType);
        gameData.perpetualCardSubtypes.getOrDefault(cardId, Set.of()).forEach(state::addSubtype);
        gameData.perpetualCardSupertypes.getOrDefault(cardId, Set.of()).forEach(state::addSupertype);
        Set<CardColor> replacedColors = gameData.colorsInPlaceOfPrinted(permanent.getCard(), cardId);
        if (replacedColors != null) {
            state.replaceSeedColors(replacedColors);
        }
        ManaCost incorporated = gameData.perpetualManaCostIncreases.get(cardId);
        if (incorporated != null) {
            for (CardColor color : CardColor.values()) {
                if (incorporated.countColorSymbols(ManaColor.fromCode(color.getCode())) > 0) {
                    state.addColor(color);
                }
            }
        }
    }

    /** Whether a floating effect on {@code permanentId} grants it {@code keyword}. */
    private static boolean hasFloatingKeywordGrant(GameData gameData, UUID permanentId, Keyword keyword) {
        long newestGrant = gameData.floatingEffectsOnPermanent(permanentId, GrantKeywordEffect.class).stream()
                .filter(fe -> ((GrantKeywordEffect) fe.effect()).keywords().contains(keyword))
                .mapToLong(FloatingContinuousEffect::timestamp).max().orElse(Long.MIN_VALUE);
        long newestRemoval = gameData.floatingEffectsOnPermanent(permanentId, RemoveKeywordEffect.class).stream()
                .filter(fe -> ((RemoveKeywordEffect) fe.effect()).keyword() == keyword)
                .mapToLong(FloatingContinuousEffect::timestamp).max().orElse(Long.MIN_VALUE);
        return newestGrant != Long.MIN_VALUE && newestGrant > newestRemoval;
    }

    /**
     * Drops the keywords the card has perpetually lost from its own printed or perpetually gained
     * set. A perpetual removal is not a removal effect on the object: a later layer-6 grant of the
     * same keyword (Tan Jolom's Double Team) still applies, so the removal is applied to the card's
     * own keywords here rather than recorded as a removed keyword that every grant would lose to.
     */
    private static Set<Keyword> keepingPerpetualRemovals(GameData gameData, UUID cardId, Set<Keyword> keywords) {
        Set<Keyword> kept = new HashSet<>(keywords);
        kept.removeAll(gameData.perpetualCardRemovedKeywords.getOrDefault(cardId, Set.of()));
        return kept;
    }

    /**
     * Layer 3 applied to the object's own characteristics: a text replacement of one basic
     * land type word for another (Mind Bend on a Forest) rewrites the type word on the type
     * line, so the state's subtype — and, for a land, the intrinsic mana ability that type
     * carries (CR 305.6) — follows the new word, and its other basic land types stay. A text
     * change isn't an effect that sets the land's types (CR 305.7), so it records no type
     * override: the mana comes from the types the state has. Replacements compose in
     * application order, like everywhere else. A replacement of one creature type word for
     * another rewrites a printed creature type the same way (CR 612.2).
     */
    private void applyTextChangesToPrintedSubtypes(GameData gameData, Permanent permanent,
                                                   CharacteristicState state) {
        for (TextReplacement replacement : gameData.textReplacements(permanent.getId())) {
            CardSubtype from = TextChangeTransformer.basicLandTypeForWord(replacement.fromWord());
            CardSubtype to = TextChangeTransformer.basicLandTypeForWord(replacement.toWord());
            if (from == null || to == null) {
                from = TextChangeTransformer.creatureTypeForWord(replacement.fromWord());
                to = TextChangeTransformer.creatureTypeForWord(replacement.toWord());
            }
            if (from == null || to == null || !state.hasSubtype(from)) {
                continue;
            }
            CardSubtype replacedSubtype = from;
            state.removeSubtypesIf(subtype -> subtype == replacedSubtype);
            state.addSubtype(to);
        }
    }

    /**
     * Layer 5 (CR 613.2e): color-changing effects in timestamp order. Additive grants
     * ("in addition to its other colors" — Deep Freeze) add to the color set; setting effects
     * ("becomes red" — Incite, "is a black Zombie" — Nim Deathmantle) replace it (CR 105.3),
     * so of several setters the latest timestamp wins and earlier additive grants are wiped.
     */
    private void applyLayer5(GameData gameData, List<PermanentSlot> slots,
                             Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        applyInstances(gameData, collectInstances(gameData, slots, slotsById, Layer.L5_COLOR),
                slots, slotsById, board, this::applyL5Instance);
    }

    private void applyL5Instance(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                 Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        // CR 305.7: a land-type setter removed the source's printed abilities in layer 4.
        // (A layer-6 lose-all is not retroactive on layer 5.)
        if (staticSourceAbilitiesGone(instance, board, false)) {
            board.managedL56Effects().add(instance.original());
            return;
        }
        Map<UUID, CharacteristicState> states = board.states();
        if (instance.floating() != null) {
            // "Becomes [colors]" (Scrapbasket, Incite, Prismwake Merrow once the colors are chosen; none for
            // colorless): a floating instance carrying its full color set, applied at its own timestamp as an
            // override (CR 105.3), or added to the colors for "in addition to its other colors" (Indigo Faerie).
            if (instance.effect() instanceof BecomeColorsEffect becomes) {
                if (becomes.choice() != BecomeColorsEffect.ColorChoice.FIXED) return;
                for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                    CharacteristicState state = states.get(target.permanent().getId());
                    if (becomes.additive()) {
                        becomes.colors().forEach(state::addColor);
                    } else {
                        state.overrideColors(Set.copyOf(becomes.colors()));
                    }
                    board.l56Touched().add(target.permanent().getId());
                }
                return;
            }
            CardColor color = instance.effect() instanceof GrantColorEffect grant ? grant.color() : null;
            if (color == null) return;
            boolean setting = LayerClassifier.classify(instance.effect(), false).colorSetting();
            for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                CharacteristicState state = states.get(target.permanent().getId());
                if (setting) {
                    state.overrideColors(Set.of(color));
                } else {
                    state.addColor(color);
                }
                board.l56Touched().add(target.permanent().getId());
            }
            return;
        }
        HarvestConsumer colorHarvest = (target, harvested) -> {
            if (harvested.getGrantedColors().isEmpty() && !harvested.isColorOverriding()) {
                return;
            }
            CharacteristicState state = states.get(target.permanent().getId());
            if (harvested.isColorOverriding()) {
                state.overrideColors(harvested.getGrantedColors());
            } else {
                harvested.getGrantedColors().forEach(state::addColor);
            }
            board.l56Touched().add(target.permanent().getId());
        };
        if (instance.effect() instanceof AllLandsAreCreaturesEffect animateLands) {
            if (animateLands.color() != null) {
                for (UUID animated : board.animatedBy(instance.original())) {
                    states.get(animated).overrideColors(Set.of(animateLands.color()));
                    board.l56Touched().add(animated);
                }
            }
            return;
        }
        applyStaticInstanceViaHandlers(gameData, instance, slots, board, true, colorHarvest);
    }

    /**
     * Layer 6 (CR 613.2f): ability adding/removing effects, characteristic-defining self-scans
     * (Cairn Wanderer family) first, then timestamp order. Grants add; a keyword removal removes
     * as of its timestamp (a later grant re-adds); "loses all abilities" clears every ability
     * accumulated so far and records its timestamp on the state so 7a can suppress the object's
     * own CDAs — without retroactively undoing contributions the removed abilities already made
     * in layers 2-5 (CR 613: layers apply in order; a changeling under a lose-all keeps its
     * creature types).
     */
    private void applyLayer6(GameData gameData, List<PermanentSlot> slots,
                             Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        List<EffectInstance> instances = collectInstances(gameData, slots, slotsById, Layer.L6_ABILITIES);
        List<EffectInstance> deferredGrants = new ArrayList<>();
        applyInstances(gameData, withoutStaticGrantsLostToLaterAbilityLoss(gameData, instances, slots, slotsById, board),
                slots, slotsById, board, (pass, instance, passSlots, passSlotsById, passBoard) -> {
                    if (passBoard != board) {
                        // A dependency trial asks what one instance does. A deferred part is an effect of its own
                        // with its own timestamp, so it is no part of the grant's trial or of a later instance's.
                        applyL6Instance(pass, instance, passSlots, passSlotsById, passBoard, instances,
                                new ArrayList<>());
                        return;
                    }
                    applyDeferredGrants(pass, instance.timestamp(), passSlots, passSlotsById, passBoard, instances,
                            deferredGrants);
                    applyL6Instance(pass, instance, passSlots, passSlotsById, passBoard, instances, deferredGrants);
                });
        applyDeferredGrants(gameData, Long.MAX_VALUE, slots, slotsById, board, instances, deferredGrants);
        applyLoyaltyAbilitySharing(gameData, slots, board);
    }

    /**
     * Applies, in timestamp order, the granted static abilities' layer-6 parts deferred to a timestamp earlier than
     * {@code before}: each comes right after its holder's own layer-6 effects, before the next later
     * effect (CR 613.7a, see {@link #applyL6Instance}).
     */
    private void applyDeferredGrants(GameData gameData, long before, List<PermanentSlot> slots,
                                     Map<UUID, PermanentSlot> slotsById, LayeredBoardState board,
                                     List<EffectInstance> layerInstances,
                                     List<EffectInstance> deferredGrants) {
        while (true) {
            EffectInstance next = deferredGrants.stream()
                    .filter(grant -> grant.timestamp() < before)
                    .min(java.util.Comparator.comparingLong(EffectInstance::timestamp))
                    .orElse(null);
            if (next == null) {
                return;
            }
            deferredGrants.remove(next);
            applyL6Instance(gameData, next, slots, slotsById, board, layerInstances, deferredGrants);
        }
    }

    /**
     * Drops each resolved "gains [static ability]" grant (Tenth District Hero's "Other creatures you
     * control have indestructible") whose source is later made to lose all abilities by a floating or
     * static layer-6 effect with a later timestamp (an Aura attached afterwards, Minimus Containment):
     * the ability was gained, then removed (CR 613.7), so it
     * no longer affects anything. Name-setting grants are not abilities and are classified outside
     * layer 6, so they never reach this pass.
     */
    private List<EffectInstance> withoutStaticGrantsLostToLaterAbilityLoss(
            GameData gameData, List<EffectInstance> instances, List<PermanentSlot> slots,
            Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        List<EffectInstance> result = null;
        for (EffectInstance grant : instances) {
            if (grant.floating() == null || !(grant.effect() instanceof GrantStaticEffectToSourceEffect)
                    || grant.source() == null) {
                continue;
            }
            if (lostToLaterAbilityLoss(gameData, instances, grant.timestamp(), grant.source().permanent().getId(),
                    slots, slotsById, board)) {
                if (result == null) {
                    result = new ArrayList<>(instances);
                }
                result.remove(grant);
            }
        }
        return result == null ? instances : result;
    }

    /**
     * Whether an ability {@code holderId} gained at {@code timestamp} is removed again by one of the layer's
     * "loses all abilities" instances with a later timestamp: the ability was gained, then lost (CR 613.7).
     */
    private boolean lostToLaterAbilityLoss(GameData gameData, List<EffectInstance> layerInstances, long timestamp,
                                           UUID holderId, List<PermanentSlot> slots,
                                           Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        return layerInstances.stream().anyMatch(later -> later.timestamp() > timestamp
                && abilityLossTargets(gameData, later, slots, slotsById, board).stream()
                .anyMatch(target -> target.permanent().getId().equals(holderId)));
    }

    /**
     * The permanents a "loses all abilities" / "loses all non-mana abilities" instance strips: a floating effect's, or
     * the ones a static ability's subject names (Minimus Containment's enchanted permanent). Any other instance strips
     * nothing.
     */
    private List<PermanentSlot> abilityLossTargets(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                                   Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        return switch (instance.effect()) {
            case LosesAllAbilitiesEffect loss -> scopeTargets(gameData, instance, loss.subject(), loss.filter(),
                    slots, slotsById, board);
            default -> List.of();
        };
    }

    /**
     * "Each other planeswalker you control has all loyalty abilities of this planeswalker" (Kasmina,
     * Enigma Sage). The shared set includes loyalty abilities the source gained from other layer 6
     * effects, so it is applied after every other grant, from a snapshot of each source's abilities
     * taken before any sharing so that two sharing sources do not feed each other.
     */
    private void applyLoyaltyAbilitySharing(GameData gameData, List<PermanentSlot> slots, LayeredBoardState board) {
        Map<PermanentSlot, List<ActivatedAbility>> shared = new java.util.LinkedHashMap<>();
        for (PermanentSlot source : slots) {
            CharacteristicState sourceState = board.states().get(source.permanent().getId());
            if (sourceState == null || sourceState.isPrintedAbilitiesRemoved() || sourceState.isLosesAllAbilities()
                    || sourceState.isLosesAllNonManaAbilities()
                    || source.permanent().getCard().getStaticEffects().stream()
                    .noneMatch(ShareLoyaltyAbilitiesWithOtherPlaneswalkersEffect.class::isInstance)) {
                continue;
            }
            List<ActivatedAbility> abilities = new ArrayList<>();
            for (ActivatedAbility ability : TextChangeTransformer.readActivatedAbilities(gameData, source.permanent())) {
                if (ability.getLoyaltyCost() != null || ability.isVariableLoyaltyCost()) {
                    abilities.add(ability);
                }
            }
            for (ActivatedAbility ability : sourceState.getGrantedActivatedAbilities()) {
                if (ability.getLoyaltyCost() != null || ability.isVariableLoyaltyCost()) {
                    abilities.add(ability);
                }
            }
            shared.put(source, abilities);
        }
        shared.forEach((source, abilities) -> {
            for (PermanentSlot target : slots) {
                CharacteristicState targetState = board.states().get(target.permanent().getId());
                if (target.permanent() == source.permanent() || targetState == null
                        || !source.controllerId().equals(target.controllerId())
                        || !targetState.hasCardType(CardType.PLANESWALKER)) {
                    continue;
                }
                // Gained together from the source, its loyalty abilities are linked only to each other (CR 607.5).
                String gainLink = LinkedScope.gainLink(source.permanent().getId());
                abilities.forEach(ability -> targetState.addActivatedAbility(
                        ability.withGrantSource(source.permanent().getId()).withGainLink(gainLink)));
                board.l56Touched().add(target.permanent().getId());
            }
        });
    }

    /**
     * A source that gained "creatures you control have [ability]" (a Saga's chapter) only carries that
     * ability while it still has it: if a later-timestamp effect made the source lose all abilities
     * (CR 613.7, 613.1f), the creatures it was granting lose the ability too.
     *
     * <p>A ransom ability (Squidnapper) is granted to one specific creature but belongs to the source:
     * it is lost when the source later loses its abilities, and it is kept when the creature it was
     * granted to later loses its own.</p>
     */
    private void removeAbilitiesGrantedByLaterAbilityLoss(GameData gameData, LayeredBoardState board) {
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (!(floating.effect() instanceof GrantActivatedAbilityEffect grant)
                        || floating.sourcePermanentId() == null) {
                    continue;
                }
                boolean ransom = grant.ability().getEffects().stream().anyMatch(PayRansomEffect.class::isInstance);
                if (!Duration.WHILE_SOURCE_REMAINS.equals(grant.duration())
                        && !(ransom && Duration.UNTIL_SOURCE_LEAVES.equals(grant.duration()))) {
                    continue;
                }
                if (floating.affectedPermanentId() != null && !ransom) {
                    continue;
                }
                CharacteristicState sourceState = board.states().get(floating.sourcePermanentId());
                boolean sourceLostAbilities = sourceState != null && sourceState.isLosesAllAbilities()
                        && sourceState.getLosesAllAbilitiesTimestamp() > floating.timestamp();
                if (sourceLostAbilities) {
                    for (CharacteristicState state : board.states().values()) {
                        state.removeActivatedAbilitiesGrantedBy(floating.sourcePermanentId(),
                                grant.ability().getDescription());
                    }
                } else if (ransom && sourceState != null) {
                    CharacteristicState affectedState = board.states().get(floating.affectedPermanentId());
                    if (affectedState != null && affectedState.getGrantedActivatedAbilities().stream().noneMatch(
                            existing -> floating.sourcePermanentId().equals(existing.getGrantSourcePermanentId())
                                    && grant.ability().getDescription().equals(existing.getDescription()))) {
                        affectedState.addActivatedAbility(
                                grant.ability().withGrantSource(floating.sourcePermanentId()));
                    }
                }
            }
        }
    }

    /**
     * Applies one layer-6 instance. {@code layerInstances} is every instance of the layer, which decides whether a
     * static ability the instance grants another permanent is removed again later in the layer. A granted static
     * ability's own layer-6 part whose holder has the later timestamp is put in {@code deferredGrants} for
     * {@link #applyDeferredGrants}.
     */
    private void applyL6Instance(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                 Map<UUID, PermanentSlot> slotsById, LayeredBoardState board,
                                 List<EffectInstance> layerInstances,
                                 List<EffectInstance> deferredGrants) {
        if (instance.emblem() != null) {
            applyEmblemGrant(gameData, instance, slots, board);
            return;
        }
        Map<UUID, CharacteristicState> states = board.states();
        if (instance.floating() != null) {
            if (instance.effect() instanceof GrantStaticEffectToSourceEffect grant) {
                applyFloatingStaticGrant(gameData, instance, grant, slotsById, board);
                return;
            }
            for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                CharacteristicState state = states.get(target.permanent().getId());
                switch (instance.effect()) {
                    case AnimateNoncreatureArtifactsEffect animation -> {
                        if (animation.losesAllAbilities()
                                && board.animatedBy(instance.original()).contains(target.permanent().getId())) {
                            state.loseAllAbilities(instance.timestamp());
                            board.clearGrantedEffects(target.permanent().getId());
                            board.recordProvenance(target.permanent().getId(),
                                    ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(),
                                    Set.of(), true));
                        }
                    }
                    case LosesAllAbilitiesEffect loss -> {
                        if (loss.exceptManaAbilities()) {
                            state.loseAllNonManaAbilities(instance.timestamp());
                        } else {
                            state.loseAllAbilities(instance.timestamp());
                        }
                        board.clearGrantedEffects(target.permanent().getId());
                        board.recordProvenance(target.permanent().getId(),
                                ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(), Set.of(),
                                true));
                    }
                    case PrimevalCounterEffect ignored -> {
                        state.loseAllAbilities(instance.timestamp());
                        state.preventAbilityGain();
                        board.clearGrantedEffects(target.permanent().getId());
                        board.recordProvenance(target.permanent().getId(),
                                ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(), Set.of(),
                                true));
                    }
                    case RemoveKeywordEffect remove -> {
                        state.removeKeyword(remove.keyword(), instance.timestamp());
                        board.recordProvenance(target.permanent().getId(),
                                ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(),
                                Set.of(remove.keyword()), false));
                    }
                    case RemoveAllLandwalkAbilitiesEffect ignored -> {
                        state.removeLandwalk(instance.timestamp());
                        board.recordProvenance(target.permanent().getId(),
                                ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(),
                                Keyword.LANDWALK_MAP.keySet(), false));
                    }
                    case RemoveProtectionFromColorUntilEndOfTurnEffect remove ->
                            state.removeProtectionColors(Set.of(remove.color()), instance.timestamp());
                    case RemoveAllProtectionUntilEndOfTurnEffect ignored ->
                            state.removeAllProtection(instance.timestamp());
                    case LosesStaticAbilitiesEffect remove ->
                            state.removeStaticAbilities(remove.effectType());
                    case GrantKeywordEffect grant -> {
                        state.addKeywords(grant.keywords(), instance.timestamp());
                        board.recordProvenance(target.permanent().getId(),
                                ModifierLine.abilities(provenanceSourceName(gameData, instance), grant.keywords(),
                                Set.of(), false));
                    }
                    case GrantActivatedAbilityEffect grant -> {
                        // An ability that already names the permanent that granted it (one gained from another
                        // creature) keeps it; otherwise the effect's source is its grantor.
                        state.addActivatedAbility(grant.ability().getGrantSourcePermanentId() != null
                                ? grant.ability()
                                : grant.ability().withGrantSource(instance.floating().sourcePermanentId()));
                        board.recordGrantedEffect(target.permanent().getId(),
                                provenanceSourceName(gameData, instance), grant);
                    }
                    case CantHaveOrGainKeywordEffect restriction -> {
                        state.addNonAbilityEffect(restriction);
                        board.recordGrantedEffect(target.permanent().getId(),
                                provenanceSourceName(gameData, instance), restriction);
                    }
                    case GrantEffectEffect grant -> {
                        if (!(grant.subject() instanceof PermanentSubject.Target
                                || grant.subject() instanceof PermanentSubject.Source)) {
                            continue;
                        }
                        // A granted "loses all (non-mana) abilities" (Patriar's Humiliation's perpetual one) takes
                        // effect in this layer-6 pass at the grant's timestamp, rather than only being recorded.
                        if (grant.effect() instanceof LosesAllAbilitiesEffect loss) {
                            if (loss.exceptManaAbilities()) {
                                state.loseAllNonManaAbilities(instance.timestamp());
                            } else {
                                state.loseAllAbilities(instance.timestamp());
                            }
                            board.clearGrantedEffects(target.permanent().getId());
                            board.recordProvenance(target.permanent().getId(),
                                    ModifierLine.abilities(provenanceSourceName(gameData, instance), Set.of(),
                                    Set.of(), true));
                            continue;
                        }
                        state.addStaticEffect(grant.effect(), instance.timestamp());
                        board.recordGrantedEffect(target.permanent().getId(),
                                provenanceSourceName(gameData, instance), grant.effect());
                    }
                    case GrantNonAbilityEffectEffect grant -> {
                        if (!(grant.subject() instanceof PermanentSubject.Target)) {
                            continue;
                        }
                        state.addNonAbilityEffect(grant.effect());
                        board.recordGrantedEffect(target.permanent().getId(),
                                provenanceSourceName(gameData, instance), grant.effect());
                    }
                    case GrantTriggeredAbilityEffect grant -> {
                        state.addStaticEffect(GrantTriggeredAbilityEffectHandler.asGrantedInstance(grant,
                                instance.floating().id()), instance.timestamp());
                        board.recordGrantedEffect(target.permanent().getId(),
                                provenanceSourceName(gameData, instance), grant);
                    }
                    default -> {
                        continue;
                    }
                }
                board.l56Touched().add(target.permanent().getId());
            }
            return;
        }

        // A scope-less protection static is the object's OWN printed protection ability, attached or not
        // (CR 702.16a): already seeded into its state (and removable by a lose-all there).
        if (instance.effect() instanceof ProtectionFromColorsEffect protection
                && protection.subject() == null && !protection.colorSet().readsBoard() && instance.source() != null) {
            return;
        }
        // CR 613.8a(1): the ability no longer exists — its source lost all abilities (an
        // earlier-applied layer-6 removal; dependency ordering guarantees the removal applies
        // first regardless of timestamps) or had its printed abilities removed by a layer-4
        // land-type setter (CR 305.7). A lose-all'd lord grants nothing.
        // CR 613.6: a keyword grant that belongs to an ability whose layer 3 or 4 part already applied keeps
        // applying to the same objects; its own timestamp then orders it against the removal (CR 613.7).
        boolean abilitiesGone = staticSourceAbilitiesGone(instance, board, true);
        CardEffect earlierPart = sameAbilityEarlierPart(instance.original());
        if (abilitiesGone && earlierPart == null) {
            board.managedL56Effects().add(instance.original());
            return;
        }
        if (abilitiesGone && isSelfAnimation(withoutCondition(instance.original()))
                && !board.hasL4Contribution(earlierPart, instance.source().permanent().getId())) {
            // An animation that never started to apply stays unmanaged, so that the assembly skips it with the
            // source's other lost abilities.
            return;
        }
        if (withoutCondition(instance.effect()) instanceof AnimatePermanentsEffect animate
                && isSetAnimation(animate)) {
            board.managedL56Effects().add(instance.original());
            for (PermanentSlot target : slots) {
                UUID targetId = target.permanent().getId();
                if (!animate.grantedKeywords().isEmpty() && board.hasL4Contribution(instance.original(), targetId)) {
                    states.get(targetId).addKeywords(animate.grantedKeywords(), instance.timestamp());
                    board.recordProvenance(targetId, ModifierLine.abilities(provenanceSourceName(gameData, instance),
                            animate.grantedKeywords(), Set.of(), false));
                    board.l56Touched().add(targetId);
                }
            }
            return;
        }
        applyStaticInstanceViaHandlers(gameData, instance, slots, board, (target, harvested) -> {
            if (!hasLayer6Output(harvested)) {
                return;
            }
            if (abilitiesGone && !board.hasL4Contribution(earlierPart, target.permanent().getId())) {
                return;
            }
            if ((instance.effect() instanceof PlaneswalkersWithLoyaltyBecomeCreaturesEffect
                    || instance.effect() instanceof AnimateNoncreatureArtifactsEffect)
                    && !board.animatedBy(instance.original()).contains(target.permanent().getId())) {
                // Only what this animation itself turned into a creature in layer 4 loses its abilities (CR 613.6):
                // an artifact an earlier effect (March of the Machines) already animated was a creature when
                // Titania's Song applied, and a planeswalker an earlier effect made a non-planeswalker is not one of
                // Spark Rupture's (CR 613.1d).
                return;
            }
            CharacteristicState state = states.get(target.permanent().getId());
            boolean touched = false;
            // Removal before grants within one harvested instance: "loses all other
            // abilities" never eats what the same printed ability grants.
            if (harvested.isLosesAllAbilities()) {
                state.loseAllAbilities(instance.timestamp());
                board.clearGrantedEffects(target.permanent().getId());
                if (instance.source() != null && target.permanent() == instance.source().permanent()) {
                    // The source's own "creatures lose all abilities" (Dress Down animated by
                    // Opalescence): its effect keeps applying to the rest of the board (CR 613.6).
                    board.selfInflictedLoseAll().add(target.permanent().getId());
                }
                touched = true;
            }
            if (harvested.isLosesAllNonManaAbilities()) {
                state.loseAllNonManaAbilities(instance.timestamp());
                board.clearGrantedEffects(target.permanent().getId());
                touched = true;
            }
            if (harvested.isTokenized()) {
                state.setTokenized(true);
                touched = true;
            }
            for (Keyword removed : harvested.getRemovedKeywords()) {
                state.removeKeyword(removed, instance.timestamp());
                touched = true;
            }
            if (!harvested.getKeywords().isEmpty()) {
                state.addKeywords(harvested.getKeywords(), instance.timestamp());
                touched = true;
            }
            board.recordProvenance(target.permanent().getId(),
                    ModifierLine.abilities(provenanceSourceName(gameData, instance), harvested.getKeywords(),
                            harvested.getRemovedKeywords(), harvested.isLosesAllAbilities()
                                    || harvested.isLosesAllNonManaAbilities()));
            if (!harvested.getProtectionColors().isEmpty()) {
                state.addProtectionColors(harvested.getProtectionColors());
                if (instance.source() == null || !instance.source().permanent().getId().equals(target.permanent().getId())) {
                    ProtectionFromColorsEffect attributedProtection =
                            new ProtectionFromColorsEffect(Set.copyOf(harvested.getProtectionColors()));
                    board.recordGrantedEffect(target.permanent().getId(),
                            provenanceSourceName(gameData, instance), attributedProtection);
                }
                touched = true;
            }
            if (!harvested.getGrantedActivatedAbilities().isEmpty()) {
                harvested.getGrantedActivatedAbilities().forEach(state::addActivatedAbility);
                touched = true;
            }
            if (!harvested.getGrantedEffects().isEmpty()) {
                harvested.getGrantedEffects().forEach(effect -> {
                    state.addStaticEffect(effect, instance.timestamp());
                    board.recordGrantedEffect(target.permanent().getId(),
                            provenanceSourceName(gameData, instance), effect);
                    // The granted ability's own layer-6 part (an Equipment's "equipped creature has trample")
                    // exists only while its new holder has the ability: it depends on a later "loses all
                    // abilities" on the holder, waits for it and then applies nothing (CR 613.8a), as the
                    // ability's 7c boost does once the removal cleared it from the holder's state.
                    LayerClassifier.LayerClassification classification = classifyOrNull(effect);
                    if (effect instanceof com.github.laxika.magicalvibes.model.effect.StaticBoostEffect
                            && classification != null && classification.layers().contains(Layer.L6_ABILITIES)
                            && staticEffectRegistry.getHandler(effect) != null
                            && !lostToLaterAbilityLoss(gameData, layerInstances, instance.timestamp(),
                            target.permanent().getId(), slots, slotsById, board)) {
                        // It has the holder's timestamp or the grant's, whichever is later; a holder stamped anew
                        // after the grant (Colossus Hammer equipped again under Rune of Flight) keeps its own
                        // abilities first, so the granted part applies right after them (CR 613.7a).
                        long holderTimestamp = timestampOf(target.permanent());
                        long grantedTimestamp = Math.max(holderTimestamp, instance.timestamp());
                        EffectInstance grantedInstance = new EffectInstance(target, effect, effect, null,
                                classification.characteristicDefining(), grantedTimestamp, target.position());
                        if (holderTimestamp > instance.timestamp()) {
                            deferredGrants.add(grantedInstance);
                        } else {
                            applyL6Instance(gameData, grantedInstance, slots, slotsById, board, layerInstances,
                                    deferredGrants);
                        }
                    }
                });
                touched = true;
            }
            if (!harvested.getNonAbilityEffects().isEmpty()) {
                harvested.getNonAbilityEffects().forEach(effect -> {
                    state.addNonAbilityEffect(effect);
                    board.recordGrantedEffect(target.permanent().getId(), provenanceSourceName(gameData, instance),
                            effect);
                });
                touched = true;
            }
            if (touched) {
                board.l56Touched().add(target.permanent().getId());
            }
        });
    }

    /** What an emblem's ability gives each permanent it names: keywords, or an activated or triggered ability. */
    private void applyEmblemGrant(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                  LayeredBoardState board) {
        Emblem emblem = instance.emblem();
        switch (instance.effect()) {
            case StaticBoostEffect boost -> applyEmblemGrant(gameData, emblem, boost.subject(), boost.filter(), slots,
                    board, (targetId, state) -> grantEmblemKeywords(board, emblem, targetId, state,
                            boost.grantedKeywords()));
            case GrantKeywordEffect grant -> applyEmblemGrant(gameData, emblem, grant.subject(), grant.filter(), slots,
                    board, (targetId, state) -> grantEmblemKeywords(board, emblem, targetId, state, grant.keywords()));
            case GrantActivatedAbilityEffect grant -> applyEmblemGrant(gameData, emblem, grant.subject(), grant.filter(),
                    slots, board, (targetId, state) -> {
                        state.addActivatedAbility(grant.ability());
                        board.recordGrantedEffect(targetId, emblem.source(), grant);
                    });
            case GrantTriggeredAbilityEffect grant -> applyEmblemGrant(gameData, emblem, grant.subject(), grant.filter(),
                    slots, board, (targetId, state) -> {
                        state.addStaticEffect(grant, emblem.timestamp());
                        board.recordGrantedEffect(targetId, emblem.source(), grant);
                    });
            default -> {
            }
        }
    }

    private static void grantEmblemKeywords(LayeredBoardState board, Emblem emblem, UUID targetId,
                                            CharacteristicState state, Set<Keyword> keywords) {
        state.addKeywords(keywords, emblem.timestamp());
        board.recordProvenance(targetId, ModifierLine.abilities(emblem.source(), keywords, Set.of(), false));
    }

    private void applyEmblemGrant(GameData gameData, Emblem emblem, PermanentSubject subject, PermanentPredicate filter,
                                  List<PermanentSlot> slots, LayeredBoardState board,
                                  BiConsumer<UUID, CharacteristicState> grant) {
        for (PermanentSlot target : slots) {
            if (namesByEmblem(gameData, emblem, target, subject, filter)) {
                UUID targetId = target.permanent().getId();
                grant.accept(targetId, board.states().get(targetId));
                board.l56Touched().add(targetId);
            }
        }
    }

    /** Whether an ability of {@code emblem} over {@code subject} and {@code filter} applies to {@code target}. */
    private boolean namesByEmblem(GameData gameData, Emblem emblem, PermanentSlot target, PermanentSubject subject,
                                  PermanentPredicate filter) {
        return subject instanceof PermanentSubject.ControlledBy
                && subjectResolutionService.names(gameData, null, emblem.controllerId(), target.controllerId(),
                target.permanent(), subject, typeLayerReads)
                && predicateEvaluationService.matchesStaticFilter(target.permanent(), filter,
                FilterContext.of(gameData).withSourceControllerId(emblem.controllerId()));
    }

    /**
     * Whether a handler's per-target result carries anything the layer-6 harvest in
     * {@link #applyL6Instance} writes: ability loss, tokenization, keyword grants and removals,
     * protection, granted activated abilities, granted effects or non-ability rules. A static handler runs against
     * every permanent and matches few of them, so the harvest skips the rest without touching
     * their states or provenance. A new output the harvest consumes is added here too.
     */
    private static boolean hasLayer6Output(StaticBonusAccumulator harvested) {
        return harvested.isLosesAllAbilities() || harvested.isLosesAllNonManaAbilities()
                || harvested.isTokenized()
                || !harvested.getKeywords().isEmpty() || !harvested.getRemovedKeywords().isEmpty()
                || !harvested.getProtectionColors().isEmpty()
                || !harvested.getGrantedActivatedAbilities().isEmpty()
                || !harvested.getGrantedEffects().isEmpty()
                || !harvested.getNonAbilityEffects().isEmpty();
    }

    private void applyFloatingStaticGrant(GameData gameData, EffectInstance instance,
                                           GrantStaticEffectToSourceEffect grant,
                                           Map<UUID, PermanentSlot> slotsById,
                                           LayeredBoardState board) {
        PermanentSlot source = instance.source();
        if (source == null) {
            return;
        }
        StaticEffectHandler handler = staticEffectRegistry.getHandler(grant.staticEffect());
        if (handler == null) {
            if (staticEffectRegistry.getSelfHandler(grant.staticEffect()) != null) {
                return;
            }
            // No layer applies such an ability: whoever asks the source for it does (toxic, a cleanup rule).
            CharacteristicState sourceState = board.states().get(source.permanent().getId());
            if (sourceState != null) {
                sourceState.addStaticEffect(grant.staticEffect(), instance.timestamp());
                board.recordGrantedEffect(source.permanent().getId(), provenanceSourceName(gameData, instance),
                        grant.staticEffect());
                board.l56Touched().add(source.permanent().getId());
            }
            return;
        }
        CardEffect transformed = TextChangeTransformer.transform(
                grant.staticEffect(), gameData.textReplacements(source.permanent().getId()),
                TextChangeTransformer.globalColorWordReplacements(gameData));
        for (PermanentSlot target : slotsById.values()) {
            applyFloatingStaticGrantToTarget(gameData, instance, source, target, handler, transformed, board);
        }
    }

    private void applyFloatingStaticGrantToTarget(GameData gameData, EffectInstance instance,
                                                  PermanentSlot source, PermanentSlot target,
                                                  StaticEffectHandler handler, CardEffect transformed,
                                                  LayeredBoardState board) {
        StaticBonusAccumulator harvested = new StaticBonusAccumulator();
        handler.apply(new StaticEffectContext(source.permanent(), target.permanent(), source.controllerId(),
                source.controllerId().equals(target.controllerId()), gameData), transformed, harvested);

        CharacteristicState state = board.states().get(target.permanent().getId());
        if (harvested.isLosesAllAbilities()) {
            state.loseAllAbilities(instance.timestamp());
            board.clearGrantedEffects(target.permanent().getId());
        }
        if (harvested.isLosesAllNonManaAbilities()) {
            state.loseAllNonManaAbilities(instance.timestamp());
            board.clearGrantedEffects(target.permanent().getId());
        }
        for (Keyword removed : harvested.getRemovedKeywords()) {
            state.removeKeyword(removed, instance.timestamp());
        }
        if (!harvested.getKeywords().isEmpty()) {
            state.addKeywords(harvested.getKeywords(), instance.timestamp());
        }
        board.recordProvenance(target.permanent().getId(),
                ModifierLine.abilities(provenanceSourceName(gameData, instance), harvested.getKeywords(),
                        harvested.getRemovedKeywords(), harvested.isLosesAllAbilities()
                                || harvested.isLosesAllNonManaAbilities()));
        if (!harvested.getProtectionColors().isEmpty()) {
            state.addProtectionColors(harvested.getProtectionColors());
            board.recordGrantedEffect(target.permanent().getId(), provenanceSourceName(gameData, instance),
                    new ProtectionFromColorsEffect(Set.copyOf(harvested.getProtectionColors())));
        }
        for (var ability : harvested.getGrantedActivatedAbilities()) {
            state.addActivatedAbility(ability);
        }
        for (CardEffect effect : harvested.getGrantedEffects()) {
            state.addStaticEffect(effect, instance.timestamp());
            board.recordGrantedEffect(target.permanent().getId(), provenanceSourceName(gameData, instance), effect);
        }
        for (CardEffect effect : harvested.getNonAbilityEffects()) {
            state.addNonAbilityEffect(effect);
            board.recordGrantedEffect(target.permanent().getId(), provenanceSourceName(gameData, instance), effect);
        }
        board.l56Touched().add(target.permanent().getId());
    }

    // ===== sublayer 7b =====

    /** One base-P/T-setting application collected for the 7b pass; a {@code null} component
     *  leaves that component untouched (power-only exchanges). {@code sourceName} is the
     *  display attribution recorded as board provenance. */
    /**
     * The base power and toughness a set animation ("each ... you control is a 4/4 creature") gives each permanent its
     * layer 4 part animated (CR 613.6); a permanent keeps its card's value where the animation names none.
     */
    private void addSetAnimationBasePtEntries(GameData gameData, EffectInstance instance,
                                              AnimatePermanentsEffect animate, List<PermanentSlot> slots,
                                              LayeredBoardState board, List<BasePtEntry> entries) {
        if (instance.source() == null) {
            return;
        }
        AmountContext context = AmountContext.forStaticEffect(
                instance.source().permanent(), instance.source().controllerId());
        for (PermanentSlot target : slots) {
            if (!board.hasL4Contribution(instance.original(), target.permanent().getId())) {
                continue;
            }
            Card card = target.permanent().getCard();
            entries.add(new BasePtEntry(target.permanent().getId(),
                    animate.power() != null ? (Integer) amountEvaluationService.evaluate(gameData, animate.power(), context)
                            : Objects.requireNonNullElse(card.getPower(), 0),
                    animate.toughness() != null
                            ? (Integer) amountEvaluationService.evaluate(gameData, animate.toughness(), context)
                            : Objects.requireNonNullElse(card.getToughness(), 0),
                    instance.timestamp(), instance.position(), provenanceSourceName(gameData, instance)));
        }
    }

    /**
     * The sublayer-7b part of a mana-value animation: each permanent the instance animated in layer 4 has base power
     * and toughness equal to its mana value (CR 613.4b, 613.6), at the instance's timestamp.
     */
    private void addManaValueBasePtEntries(GameData gameData, EffectInstance instance, List<PermanentSlot> slots,
                                           LayeredBoardState board, List<BasePtEntry> entries) {
        Set<UUID> animated = board.animatedBy(instance.original());
        for (PermanentSlot target : slots) {
            Permanent permanent = target.permanent();
            if (animated.contains(permanent.getId())) {
                int manaValue = gameQueryService.getPermanentManaValue(gameData, permanent);
                entries.add(new BasePtEntry(permanent.getId(), manaValue, manaValue,
                        instance.timestamp(), instance.position(), provenanceSourceName(gameData, instance)));
            }
        }
    }

    private record BasePtEntry(UUID targetId, Integer power, Integer toughness, long timestamp, int position,
                               GameText sourceName) {
    }

    /**
     * Sublayer 7b (CR 613.4b): applies every base-P/T-setting effect in timestamp order —
     * static setters (Lignify, Deep Freeze) at their attach timestamp, floating one-shots
     * (Diminish, Wings of Velis Vel, migrated animation base P/T) at their resolution
     * timestamp, March of the Machines' MV-based P/T at March's own timestamp (CR 613.4: one
     * timestamp with its layer-4 type change); floating setters with no stated duration (an
     * exchange of life and power, a chosen form) are floating one-shots like any other. The last-applied value per component
     * wins; the static-bonus assembly overrides the 7a/intrinsic base with the result. The
     * object's own {@code SetPowerToughnessToAmountEffect} is its 7a CDA and is NOT collected
     * here — the assembly applies (and lose-all-suppresses, CR 613.4a) it before merging 7b.
     */
    private void applyLayer7b(GameData gameData, List<PermanentSlot> slots,
                              Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        List<BasePtEntry> entries = new ArrayList<>();

        // Base-P/T counters and perpetual base P/T are part of the permanent itself; they order
        // with the 7b effects by their own timestamps.
        for (PermanentSlot slot : slots) {
            Permanent permanent = slot.permanent();
            if (permanent.getCounterCount(CounterType.BASE_POWER_FOUR) > 0) {
                entries.add(new BasePtEntry(permanent.getId(), 4, null,
                        permanent.getCounterTimestamp(CounterType.BASE_POWER_FOUR), slot.position(),
                        GameText.plain("base power 4 counter")));
            }
            // A change made to the physical card stays with it while it is a copy of something else, as the 7c
            // modifier does; a copy's own card is read first.
            var perpetualBase = gameData.perpetualCardBasePowerToughness.get(permanent.getCard().getId());
            if (perpetualBase == null && permanent.getOriginalCard() != null) {
                perpetualBase = gameData.perpetualCardBasePowerToughness.get(permanent.getOriginalCard().getId());
            }
            if (perpetualBase != null && !permanent.isFaceDown()) {
                entries.add(new BasePtEntry(permanent.getId(), perpetualBase.power(), perpetualBase.toughness(),
                        perpetualBase.timestamp(), slot.position(), GameText.plain("Perpetual base P/T")));
            }
            if (permanent.getCounterCount(CounterType.BASE_TOUGHNESS_FOUR) > 0) {
                entries.add(new BasePtEntry(permanent.getId(), null, 4,
                        permanent.getCounterTimestamp(CounterType.BASE_TOUGHNESS_FOUR), slot.position(),
                        GameText.plain("base toughness 4 counter")));
            }
        }

        for (EffectInstance instance : collectInstances(gameData, slots, slotsById, Layer.L7B_SET_PT)) {
            // CR 613.8a(1): a static setter whose source's abilities are gone (lose-all in
            // layer 6, or a layer-4 land-type set removing printed abilities) contributes no
            // 7b entry.
            // CR 613.6: the 7b part of an ability whose layer 4 part already applied to an object
            // keeps applying to that object after the source's abilities are removed.
            boolean abilitiesGone = staticSourceAbilitiesGone(instance, board, true);
            CardEffect sameAbilityEarlierPart = sameAbilityEarlierPart(instance.original());
            if (abilitiesGone && sameAbilityEarlierPart == null) {
                continue;
            }
            switch (instance.effect()) {
                case SetBasePowerToughnessEffect setPt -> {
                    if (instance.floating() != null) {
                        for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                            entries.add(new BasePtEntry(target.permanent().getId(), setPt.power(),
                                    setPt.toughness(), instance.timestamp(), instance.position(),
                                    provenanceSourceName(gameData, instance)));
                        }
                    } else {
                        applyStaticInstanceViaHandlers(gameData, instance, slots, board, false, (target, harvested) -> {
                            if (abilitiesGone && !board.hasL4Contribution(
                                    sameAbilityEarlierPart, target.permanent().getId())) {
                                return;
                            }
                            if (harvested.isBasePTOverridden()) {
                                entries.add(new BasePtEntry(target.permanent().getId(),
                                        harvested.getBasePowerOverride(), harvested.getBaseToughnessOverride(),
                                        instance.timestamp(), instance.position(),
                                        provenanceSourceName(gameData, instance)));
                            }
                        });
                    }
                }
                case SetPowerToughnessToAmountEffect setPt -> {
                    if (instance.floating() != null) {
                        Permanent source = instance.source() == null ? null : instance.source().permanent();
                        AmountContext context = AmountContext.forStaticEffect(
                                source, instance.floating().controllerId());
                        for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                            // The only floating source of this effect is an animation's granted
                            // "power and toughness are each equal to ..." ability, so a later
                            // "loses all abilities" removes it (CR 613.1f, 613.4a).
                            CharacteristicState targetState = board.states().get(target.permanent().getId());
                            if (targetState != null
                                    && ((targetState.isLosesAllAbilities()
                                    && instance.timestamp() < targetState.getLosesAllAbilitiesTimestamp())
                                    || (targetState.isLosesAllNonManaAbilities()
                                    && instance.timestamp() < targetState.getLosesAllNonManaAbilitiesTimestamp()))) {
                                // Without the ability the permanent keeps only its printed power and
                                // toughness, not the value the animation computed when it resolved.
                                Integer printedPower = target.permanent().getCard().getPower();
                                Integer printedToughness = target.permanent().getCard().getToughness();
                                entries.add(new BasePtEntry(target.permanent().getId(),
                                        printedPower == null ? 0 : printedPower,
                                        printedToughness == null ? 0 : printedToughness,
                                        instance.timestamp(), instance.position(),
                                        provenanceSourceName(gameData, instance)));
                                continue;
                            }
                            // "your" in the granted characteristic-defining ability is the permanent's
                            // current controller, which may differ from whoever animated it.
                            UUID currentControllerId = currentBattlefieldController(gameData, target.permanent());
                            AmountContext targetContext = currentControllerId == null
                                    || currentControllerId.equals(instance.floating().controllerId())
                                    ? context : context.withControllerId(currentControllerId);
                            entries.add(new BasePtEntry(target.permanent().getId(),
                                    amountEvaluationService.evaluate(gameData, setPt.power(), targetContext),
                                    amountEvaluationService.evaluate(gameData, setPt.toughness(), targetContext),
                                    instance.timestamp(), instance.position(),
                                    provenanceSourceName(gameData, instance)));
                        }
                    }
                }
                case ConditionalEffect conditional when conditional.wrapped() instanceof AnimateNoncreatureArtifactsEffect ->
                        addManaValueBasePtEntries(gameData, instance, slots, board, entries);
                case ConditionalEffect conditional when conditional.wrapped() instanceof AnimatePermanentsEffect animate
                        && isSetAnimation(animate) -> addSetAnimationBasePtEntries(gameData, instance, animate, slots,
                        board, entries);
                case ConditionalEffect ignored ->
                        applyStaticInstanceViaHandlers(gameData, instance, slots, board, false,
                                (target, harvested) -> {
                                    if (abilitiesGone && !board.hasL4Contribution(
                                            sameAbilityEarlierPart, target.permanent().getId())) {
                                        return;
                                    }
                                    if (harvested.isBasePTOverridden()) {
                                        entries.add(new BasePtEntry(target.permanent().getId(),
                                                harvested.getBasePowerOverride(),
                                                harvested.getBaseToughnessOverride(),
                                                instance.timestamp(), instance.position(),
                                                provenanceSourceName(gameData, instance)));
                                    }
                                });
                case EnchantedPermanentConditionalEffect ignored ->
                        applyStaticInstanceViaHandlers(gameData, instance, slots, board, false,
                                (target, harvested) -> {
                                    if (harvested.isBasePTOverridden()) {
                                        entries.add(new BasePtEntry(target.permanent().getId(),
                                                harvested.getBasePowerOverride(),
                                                harvested.getBaseToughnessOverride(),
                                                instance.timestamp(), instance.position(),
                                                provenanceSourceName(gameData, instance)));
                                    }
                                });
                case AllLandsAreCreaturesEffect lands ->
                        board.animatedBy(instance.original()).forEach(animated -> entries.add(new BasePtEntry(animated,
                                lands.power(), lands.toughness(), instance.timestamp(), instance.position(),
                                provenanceSourceName(gameData, instance))));
                case EnchantedPermanentBecomesCreatureEffect ignored ->
                        applyStaticInstanceViaHandlers(gameData, instance, slots, board, false,
                                (target, harvested) -> {
                                    // Animate Artifact's "isn't a creature" was decided when the type change
                                    // applied, and the base P/T follows that decision (CR 613.6).
                                    if (!board.hasL4Contribution(
                                            instance.original(), target.permanent().getId())) {
                                        return;
                                    }
                                    if (harvested.isBasePTOverridden()) {
                                        entries.add(new BasePtEntry(target.permanent().getId(),
                                                harvested.getBasePowerOverride(),
                                                harvested.getBaseToughnessOverride(),
                                                instance.timestamp(), instance.position(),
                                                provenanceSourceName(gameData, instance)));
                                    }
                                });
                case SetBasePowerToughnessToAmountEffect ignored ->
                        applyStaticInstanceViaHandlers(gameData, instance, slots, board, false,
                                (target, harvested) -> {
                                    if (harvested.isBasePTOverridden()) {
                                        entries.add(new BasePtEntry(target.permanent().getId(),
                                                harvested.getBasePowerOverride(),
                                                harvested.getBaseToughnessOverride(),
                                                instance.timestamp(), instance.position(),
                                                provenanceSourceName(gameData, instance)));
                                    }
                                });
                case GrantStaticEffectToSourceEffect grant -> {
                    if (instance.floating() == null
                            || instance.source() == null
                            || !(grant.staticEffect() instanceof SetBasePowerToughnessToAmountEffect setPt)
                            || !(setPt.subject() instanceof PermanentSubject.Source)) {
                        continue;
                    }
                    PermanentSlot source = instance.source();
                    CharacteristicState sourceState = board.states().get(source.permanent().getId());
                    if (sourceState != null && sourceState.isLosesAllAbilities()
                            && sourceState.getLosesAllAbilitiesTimestamp() > instance.timestamp()) {
                        continue;
                    }
                    AmountContext context = AmountContext.forStaticEffect(source.permanent(), source.controllerId());
                    Integer power = setPt.power() == null ? null
                            : amountEvaluationService.evaluate(gameData, setPt.power(), context);
                    Integer toughness = setPt.toughness() == null ? null
                            : amountEvaluationService.evaluate(gameData, setPt.toughness(), context);
                    for (PermanentSlot target : floatingTargets(gameData, instance, slots, slotsById, board)) {
                        entries.add(new BasePtEntry(target.permanent().getId(), power, toughness,
                                instance.timestamp(), instance.position(), provenanceSourceName(gameData, instance)));
                    }
                }
                case PlaneswalkersWithLoyaltyBecomeCreaturesEffect ignored -> {
                    // Each planeswalker this effect turned into a creature in layer 4 (CR 613.6) has base P/T
                    // equal to its loyalty counters; one an earlier effect already made a non-planeswalker is not.
                    for (PermanentSlot target : slots) {
                        Permanent permanent = target.permanent();
                        if (board.animatedBy(instance.original()).contains(permanent.getId())) {
                            int loyalty = permanent.getCounterCount(CounterType.LOYALTY);
                            entries.add(new BasePtEntry(permanent.getId(), loyalty, loyalty,
                                    instance.timestamp(), instance.position(),
                                    provenanceSourceName(gameData, instance)));
                        }
                    }
                }
                case AnimatePermanentsEffect animate -> {
                    if (isSetAnimation(animate)) {
                        addSetAnimationBasePtEntries(gameData, instance, animate, slots, board, entries);
                    }
                }
                case AnimateNoncreatureArtifactsEffect ignored ->
                        addManaValueBasePtEntries(gameData, instance, slots, board, entries);
                default -> {
                }
            }
        }

        for (Emblem emblem : gameData.emblems) {
            for (CardEffect emblemEffect : emblem.staticEffects()) {
                if (!(emblemEffect instanceof SetBasePowerToughnessEffect setPt)) {
                    continue;
                }
                for (PermanentSlot target : slots) {
                    Permanent permanent = target.permanent();
                    if (!namesByEmblem(gameData, emblem, target, setPt.subject(), setPt.filter())) {
                        continue;
                    }
                    entries.add(new BasePtEntry(permanent.getId(), setPt.power(), setPt.toughness(),
                            emblem.timestamp(), target.position(),
                            emblem.source()));
                }
            }
        }

        entries.sort(Comparator.comparingLong(BasePtEntry::timestamp).thenComparingInt(BasePtEntry::position));
        for (BasePtEntry entry : entries) {
            BasePt previous = board.basePt7b().get(entry.targetId());
            board.basePt7b().put(entry.targetId(), new BasePt(
                    entry.power() != null ? entry.power() : previous == null ? null : previous.power(),
                    entry.toughness() != null ? entry.toughness() : previous == null ? null : previous.toughness()));
            // Provenance in resolved order: base lines fold last-wins per component downstream.
            board.recordProvenance(entry.targetId(),
                    ModifierLine.base(entry.sourceName(), entry.power(), entry.toughness()));
        }
    }

    /**
     * Sublayer 7d (CR 613.4d): P/T switching. Every switch is a floating effect created by a
     * resolving spell/ability (Twisted Image, Turtleshell Changeling) and applies as its own
     * step on the P/T calculated by the layers before it — switches are never merged or
     * reordered, so two switches cancel and only the per-permanent parity survives.
     * {@code LayeredBoardState.switchedPt7d} holds the permanents with an ODD number of active
     * switches; {@code GameQueryService.getEffectivePower/getEffectiveToughness} swap the
     * finished 7a-7c values for them (a 7b setter or 7c pump resolving AFTER the switch still
     * slots in before the swap — layers, not timestamps, order them).
     */
    private void applyLayer7d(GameData gameData, List<PermanentSlot> slots,
                              Map<UUID, PermanentSlot> slotsById, LayeredBoardState board) {
        for (EffectInstance instance : collectInstances(gameData, slots, slotsById, Layer.L7D_SWITCH_PT)) {
            if (instance.floating() == null) {
                // SwitchPowerToughnessEffect has no static-slot producer; a switch is always
                // the one-shot result of a resolved spell/ability.
                continue;
            }
            UUID affectedId = instance.floating().affectedPermanentId();
            if (affectedId == null || !slotsById.containsKey(affectedId)) {
                continue;
            }
            if (!board.switchedPt7d().add(affectedId)) {
                board.switchedPt7d().remove(affectedId);
            }
            // Every switch is recorded (not just the surviving parity): downstream display
            // derives the parity from the count of switch lines.
            board.recordProvenance(affectedId, ModifierLine.switchPt(provenanceSourceName(gameData, instance)));
        }
    }

    /** Display attribution for one layered instance: the floating effect's source
     *  ({@link FaceDownVisibility#effectSource}), otherwise the source permanent, each naming a
     *  face-down source only to the players who may look at it (CR 708.5). */
    private static GameText provenanceSourceName(GameData gameData, EffectInstance instance) {
        if (instance.floating() != null && instance.floating().sourceCardName() != null) {
            return FaceDownVisibility.effectSource(gameData, instance.floating());
        }
        if (instance.source() != null) {
            return GameText.of(FaceDownVisibility.ref(gameData, instance.source().permanent()));
        }
        return GameText.plain("Effect");
    }

    @FunctionalInterface
    private interface HarvestConsumer {
        void accept(PermanentSlot target, StaticBonusAccumulator harvested);
    }

    private void applyStaticInstanceViaHandlers(GameData gameData, EffectInstance instance,
                                                List<PermanentSlot> slots, LayeredBoardState board,
                                                HarvestConsumer harvest) {
        applyStaticInstanceViaHandlers(gameData, instance, slots, board, true, harvest);
    }

    /**
     * Applies one static-slot layered instance by invoking its legacy staticfx handler(s)
     * against every potential target into a throwaway accumulator (reusing all scope/filter
     * logic), handing each per-target result to {@code harvest}. With {@code manage} the effect
     * instance is marked managed so the static-bonus assembly suppresses the same handler's
     * layer 5/6 outputs — other-layer outputs (a lord boost's 7c power) still run there. The
     * 7b pass harvests unmanaged: its handlers' only output (the base-P/T override) is
     * consumed from the board's 7b result, which the assembly merges over the accumulator.
     */
    private void applyStaticInstanceViaHandlers(GameData gameData, EffectInstance instance,
                                                List<PermanentSlot> slots, LayeredBoardState board,
                                                boolean manage, HarvestConsumer harvest) {
        StaticEffectHandler handler = staticEffectRegistry.getHandler(instance.effect());
        StaticEffectHandler selfHandler = staticEffectRegistry.getSelfHandler(instance.effect());
        if (handler == null && selfHandler == null) {
            return;
        }
        if (manage) {
            // Keyed by the ORIGINAL (pre-text-change) instance — the assembly's suppression
            // check looks up the effect it iterates off the card's slot.
            board.managedL56Effects().add(instance.original());
        }
        if (instance.planarSource() != null) {
            if (handler != null) {
                UUID controller = gameData.planechase.controllerId;
                for (PermanentSlot target : slots) {
                    StaticBonusAccumulator harvested = new StaticBonusAccumulator();
                    handler.apply(new StaticEffectContext(null, target.permanent(), controller,
                            controller.equals(target.controllerId()), gameData, instance.planarSource()),
                            instance.effect(), harvested);
                    harvest.accept(target, harvested);
                }
            }
            return;
        }
        PermanentSlot source = instance.source();
        if (source == null) {
            return;
        }
        if (handler != null) {
            for (PermanentSlot target : slots) {
                if (target.permanent() == source.permanent()) continue;
                StaticBonusAccumulator harvested = new StaticBonusAccumulator();
                handler.apply(new StaticEffectContext(source.permanent(), target.permanent(), source.controllerId(),
                        source.controllerId().equals(target.controllerId()), gameData),
                        instance.effect(), harvested);
                harvest.accept(target, harvested);
            }
        }
        if (selfHandler != null) {
            StaticBonusAccumulator harvested = new StaticBonusAccumulator();
            selfHandler.apply(new StaticEffectContext(
                            source.permanent(), source.permanent(), source.controllerId(), true, gameData),
                    instance.effect(), harvested);
            harvest.accept(source, harvested);
        }
    }

    private static UUID currentBattlefieldController(GameData gameData, Permanent permanent) {
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            if (battlefield.getValue().stream().anyMatch(candidate -> candidate.getId().equals(permanent.getId()))) {
                return battlefield.getKey();
            }
        }
        return null;
    }
}
