package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.CreatureSpellAdditionalCountersCostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeToReduceColoredCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantOffspringToCreatureSpellsEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.RepeatedAdditionalCostPaid;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The single home for non-mana <b>additional cast costs</b> (CR 601.2b/601.2h): which cost
 * types exist on a spell, whether they are satisfiable at all, and whether a concrete payment
 * selection is legal. Every cast path must call {@link #validateAll} (or the per-cost validators)
 * <b>before any cost is paid</b> — a cast either completes or leaves the game state untouched;
 * a throw after partial payment would leak the mana/costs already consumed, because the engine
 * has no transactional rewind (payments broadcast log entries eagerly).
 *
 * <p>This service is deliberately <b>pure</b> — it mutates nothing and depends on nothing that
 * broadcasts. Payment (mutation + logging + triggers) stays in {@code SpellCastingService}, whose
 * pay methods each start by calling their validator here. {@code CostEffectClassificationTest}
 * fails the build when a new {@code CostEffect} type is not classified in
 * {@link #HANDLED_SPELL_COST_TYPES} (or its ability-only list), so a new cost type cannot be
 * silently invisible to satisfiability/validation the way {@code DiscardCardTypeCost} once was.
 */
@Component
@RequiredArgsConstructor(onConstructor_ = @org.springframework.beans.factory.annotation.Autowired)
public class AdditionalSpellCostService {

    /**
     * Every additional-cast-cost type this service knows how to check. A spell-slot
     * {@code CostEffect} not in this set is invisible to satisfiability and validation —
     * the classification guard test enforces that this never happens silently.
     */
    public static final Set<Class<? extends CardEffect>> HANDLED_SPELL_COST_TYPES = Set.of(
            AnyOfCost.class,
            CasualtyCost.class,
            ForageCost.class,
            SacrificePermanentCost.class,
            ExilePermanentCost.class,
            EscalateCost.class,
            TapAnyNumberOfPermanentsCost.class,
            TapCreaturesForManaCost.class,
            TapMultiplePermanentsCost.class,
            TeamworkCost.class,
            ReturnPermanentToHandCost.class,
            PutCounterOnControlledCreatureCost.class,
            PayLifeCost.class,
            PayManaCost.class,
            ExileCardFromHandCost.class,
            PutOpponentOwnedExiledCardIntoGraveyardCost.class,
            CollectEvidenceCost.class,
            ExileCardsFromGraveyardCost.class,
            DiscardCardTypeCost.class,
            DiscardRandomCardCost.class,
            DiscardHandCost.class,
            DiscardXCardsCost.class,
            RepeatableAdditionalManaCost.class,
            ChooseXValueCost.class,
            ChooseCreatureTypeCost.class,
            ChooseCreatureOrRevealCreatureCardCost.class,
            ChooseCreatureOrWarpedCardCost.class,
            BeholdAndExileCost.class,
            BeholdCost.class,
            DelveCost.class,
            RevealCardFromHandCost.class,
            TieredManaCost.class,
            SpreeAdditionalManaCost.class,
            WaterbendCost.class,
            LandDropCost.class);

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ObjectProvider<CastingCostService> castingCostService;
    private final ObjectProvider<AmountEvaluationService> amountEvaluationService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    /**
     * Compatibility constructor for isolated additional-cost queries without a casting-cost service. Without an amount
     * evaluator, a life cost reads only a fixed amount.
     */
    public AdditionalSpellCostService(GameQueryService gameQueryService,
                                      PredicateEvaluationService predicateEvaluationService) {
        this(gameQueryService, predicateEvaluationService, null, null);
    }

    /** Returns the spell's optional counter-removal cost reduction, if it has one. */
    public RemoveCountersForCostReductionEffect findRemoveCountersForCostReductionEffect(Card card) {
        if (card == null) {
            return null;
        }
        return card.getStaticEffects().stream()
                .filter(RemoveCountersForCostReductionEffect.class::isInstance)
                .map(RemoveCountersForCostReductionEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** Maximum generic reduction available from the counters on the caster's creatures. */
    public int maximumRemoveCountersForCostReduction(GameData gameData, UUID playerId, Card card) {
        RemoveCountersForCostReductionEffect effect = findRemoveCountersForCostReductionEffect(card);
        if (effect == null) {
            return 0;
        }
        int counterCount = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .mapToInt(permanent -> removableCostCounters(gameData, permanent, effect.counterType()))
                .sum();
        return counterCount * effect.reductionPerCounter();
    }

    /** Validates the selected creatures for an optional counter-removal cost reduction. */
    public void validateRemoveCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        if (effect == null) {
            return;
        }
        Map<UUID, Integer> selectedCounts = new HashMap<>();
        for (UUID permanentId : permanentIds == null ? List.<UUID>of() : permanentIds) {
            if (permanentId == null) {
                throw new IllegalStateException("Invalid creature selected for the counter cost");
            }
            selectedCounts.merge(permanentId, 1, Integer::sum);
        }
        for (var selected : selectedCounts.entrySet()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selected.getKey());
            if (permanent == null
                    || !player.getId().equals(gameQueryService.findPermanentController(gameData, selected.getKey()))
                    || !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Counters must be removed from creatures you control");
            }
            if (removableCostCounters(gameData, permanent, effect.counterType()) < selected.getValue()) {
                throw new IllegalStateException("Creature does not have enough counters to reduce "
                        + card.getName() + "'s cost");
            }
        }
    }

    /**
     * The additional cast costs found on one spell, in canonical payment order. Extracted once
     * per cast so extraction, validation and payment can never disagree about what the spell
     * costs. {@code SpellCastingService.payAdditionalCosts} must consume every field.
     * <p>
     * {@code anyOfCost} is an "[A] or [B]" additional cost whose alternative is not chosen yet;
     * {@link AdditionalSpellCostService#withChosenAlternative} swaps the chosen alternative into its own slot before the
     * costs are validated or paid. {@code extractedCosts} are the cost effects this extraction removed, in the spell's
     * order, so the extraction can be made again with the chosen alternative. {@code additionalManaCost} is the mana
     * alternative of such a cost when it is the one chosen, paid as part of the total cost (CR 601.2f), and
     * {@code chosenFrom} the "[A] or [B]" cost the chosen alternative came from (null before the choice).
     */
    public record ExtractedCosts(
            SacrificePermanentCost sacrificeAllCost,
            CasualtyCost casualtyCost,
            SacrificePermanentCost sacrificePermanentCost,
            ExilePermanentCost exilePermanentCost,
            SacrificePermanentCost sacrificeMultiplePermanentsCost,
            SacrificePermanentCost sacrificeFractionRoundedUpCost,
            EscalateCost escalateCost,
            SacrificePermanentCost sacrificeAnyNumberCost,
            TapAnyNumberOfPermanentsCost tapAnyNumberCost,
            TapCreaturesForManaCost tapCreaturesForManaCost,
            TapMultiplePermanentsCost tapMultipleCost,
            TeamworkCost teamworkCost,
            ReturnPermanentToHandCost returnAnyNumberCost,
            ReturnPermanentToHandCost returnPermanentToHand,
            PutCounterOnControlledCreatureCost putCounterCost,
            PayLifeCost payLifeCost,
            LifeOrManaCost lifeOrManaCost,
            ExileCardFromHandCost exileAnyNumberOfCardsFromHandCost,
            ExileCardsFromGraveyardCost exileAnyNumberOfCardsFromGraveyardCost,
            ExileCardsFromGraveyardCost exileXCardsCost,
            PutOpponentOwnedExiledCardIntoGraveyardCost putOpponentOwnedExiledCardIntoGraveyardCost,
            CollectEvidenceCost collectEvidenceCost,
            ExileCardsFromGraveyardCost exileNCardsCost,
            DiscardCardTypeCost discardCost,
            DiscardRandomCardCost discardRandomCost,
            boolean discardHand,
            DiscardXCardsCost discardXCardsCost,
            RepeatableAdditionalManaCost repeatableManaCost,
            ChooseXValueCost chooseXValueCost,
            BeholdAndExileCost beholdCost,
            BeholdCost beholdSelectionCost,
            ChooseCreatureOrWarpedCardCost chosenCreatureOrWarpedCardCost,
            DelveCost delveCost,
            RevealCardFromHandCost revealCardCost,
            ChooseCreatureOrRevealCreatureCardCost chooseCreatureOrRevealCreatureCardCost,
            ChooseCreatureTypeCost chooseCreatureTypeCost,
            TieredManaCost tieredManaCost,
            SpreeAdditionalManaCost spreeAdditionalManaCost,
            WaterbendCost waterbendCost,
            ForageCost forageCost,
            boolean landDropCost,
            AnyOfCost anyOfCost,
            PayManaCost additionalManaCost,
            AnyOfCost chosenFrom,
            List<CardEffect> extractedCosts
    ) {
        public ExtractedCosts {
            extractedCosts = List.copyOf(extractedCosts);
        }

        /** Whether the cast pays no mana cost of its own, read by the life-or-mana costs' mana alternatives. */
        private boolean baseManaCostWaived() {
            return lifeOrManaCost != null && lifeOrManaCost.baseManaCostWaived();
        }

        /** True when the spell has any additional cast cost at all. */
        public boolean any() {
            return hasNonEscalateCost() || hasEscalate();
        }

        /** True when the spell has an additional cost that is not charged per extra mode. */
        public boolean hasNonEscalateCost() {
            return repeatableManaCost != null || hasCostBesidesRepeatableOrEscalate();
        }

        /**
         * True when the spell has a cost other than one it may pay any number of times (multikicker, squad, offspring,
         * replicate), whose payments a cast announces with its kicker, and other than escalate.
         */
        public boolean hasCostBesidesRepeatableOrEscalate() {
            return sacrificeAllCost != null
                    || casualtyCost != null
                    || sacrificePermanentCost != null || exilePermanentCost != null
                    || sacrificeMultiplePermanentsCost != null
                    || sacrificeFractionRoundedUpCost != null
                    || sacrificeAnyNumberCost != null
                    || tapAnyNumberCost != null || tapCreaturesForManaCost != null
                    || tapMultipleCost != null || returnAnyNumberCost != null
                    || teamworkCost != null
                    || returnPermanentToHand != null
                    || putCounterCost != null
                    || payLifeCost != null || lifeOrManaCost != null
                    || exileAnyNumberOfCardsFromHandCost != null
                    || exileAnyNumberOfCardsFromGraveyardCost != null
                    || exileXCardsCost != null
                    || putOpponentOwnedExiledCardIntoGraveyardCost != null
                    || collectEvidenceCost != null || exileNCardsCost != null
                    || discardCost != null || discardRandomCost != null
                    || discardHand || discardXCardsCost != null
                    || chooseXValueCost != null
                    || beholdCost != null || beholdSelectionCost != null || delveCost != null
                    || chosenCreatureOrWarpedCardCost != null
                    || revealCardCost != null || chooseCreatureTypeCost != null
                    || chooseCreatureOrRevealCreatureCardCost != null
                    || tieredManaCost != null
                    || spreeAdditionalManaCost != null || waterbendCost != null
                    || forageCost != null || landDropCost || anyOfCost != null
                    || additionalManaCost != null;
        }

        /** True when the spell has any per-extra-mode cost. */
        public boolean hasEscalate() {
            return escalateCost != null;
        }
    }

    /**
     * The caster's payment choices, as carried by the cast request. {@code spellCardIndex} is the
     * spell's own pre-removal hand index (used to adjust {@code discardHandCardIndex}); pass a
     * negative value for casts not from hand.
     * <p>
     * {@code discardHandCardIndices} pays escalate (one discard per mode beyond the first);
     * {@code escalateModeCount} is the number of modes chosen for that escalate payment (0 when
     * unused). {@code sacrificePermanentIds} pays any multi-permanent cost — a multi-permanent
     * sacrifice (Phyrexian Tribute's "sacrifice two creatures" or an entwine sacrifice), a "tap any number of permanents
     * you control" cost (Burn at the Stake), or a "return any number of permanents you control to
     * hand" cost (Infernal Harvest); no spell carries more than one of these. The single-permanent
     * costs keep using {@code sacrificePermanentId}. {@code announcedSides} are the sides of the spell's "[A] or [B]"
     * additional costs the cast announces by keying a payment to them (CR 601.2b): each such cost's position among
     * the spell's additional costs ({@link ExtractedCosts#extractedCosts}) to the side announced; a cost no payment
     * announces a side of is left out. Its life-or-mana costs' sides are among them ({@link LifeOrManaCost}).
     */
    public record CostSelection(
            UUID sacrificePermanentId,
            List<Integer> exileGraveyardCardIndices,
            Integer discardHandCardIndex,
            List<Integer> discardHandCardIndices,
            int escalateModeCount,
            int spellCardIndex,
            List<UUID> sacrificePermanentIds,
            UUID beholdPermanentId,
            Integer beholdHandCardIndex,
            List<UUID> beholdPermanentIds,
            List<Integer> beholdHandCardIndices,
            CardSubtype beholdChosenSubtype,
            UUID chosenObjectId,
            Map<Integer, Integer> announcedSides
    ) {
        public CostSelection {
            announcedSides = announcedSides == null ? Map.of() : Map.copyOf(announcedSides);
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex,
                             List<UUID> sacrificePermanentIds, UUID beholdPermanentId,
                             Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                             List<Integer> beholdHandCardIndices, CardSubtype beholdChosenSubtype) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    sacrificePermanentIds, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds,
                    beholdHandCardIndices, beholdChosenSubtype, null, Map.of());
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex,
                             List<UUID> sacrificePermanentIds, UUID beholdPermanentId,
                             Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                             List<Integer> beholdHandCardIndices, CardSubtype beholdChosenSubtype,
                             UUID chosenObjectId) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    sacrificePermanentIds, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds,
                    beholdHandCardIndices, beholdChosenSubtype, chosenObjectId, Map.of());
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex,
                             List<UUID> sacrificePermanentIds, UUID beholdPermanentId,
                             Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                             List<Integer> beholdHandCardIndices) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    sacrificePermanentIds, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds,
                    beholdHandCardIndices, null, null, Map.of());
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex,
                             List<UUID> sacrificePermanentIds, UUID beholdPermanentId,
                             Integer beholdHandCardIndex) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    sacrificePermanentIds, beholdPermanentId, beholdHandCardIndex, List.of(), List.of());
        }

        public static CostSelection none() {
            return new CostSelection(null, null, null, null, 0, -1, List.of(), null, null,
                    List.of(), List.of());
        }

        /** Convenience for the common single-discard / no-escalate case. */
        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             int spellCardIndex) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, null, 0, spellCardIndex, List.of(), null, null,
                    List.of(), List.of());
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    List.of(), null, null, List.of(), List.of());
        }

        public CostSelection(UUID sacrificePermanentId,
                             List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                             List<Integer> discardHandCardIndices, int escalateModeCount, int spellCardIndex,
                             List<UUID> sacrificePermanentIds) {
            this(sacrificePermanentId, exileGraveyardCardIndices,
                    discardHandCardIndex, discardHandCardIndices, escalateModeCount, spellCardIndex,
                    sacrificePermanentIds, null, null, List.of(), List.of());
        }
    }

    /**
     * Removes every handled additional-cost effect from {@code effects} (a mutable copy of the
     * spell's SPELL-slot effects — never the frozen card list itself) and returns them. The
     * stripped list is what goes onto the stack; costs are paid at cast time, not resolved.
     */
    public ExtractedCosts extractAndRemove(List<CardEffect> effects) {
        return extractAndRemove(effects, null, false);
    }

    private ExtractedCosts extractAndRemove(List<CardEffect> effects, AnyOfCost chosenFrom,
                                            boolean baseManaCostWaived) {
        List<CardEffect> before = new ArrayList<>(effects);
        boolean landDropCost = effects.removeIf(LandDropCost.class::isInstance);
        if (effects.stream().anyMatch(effect -> effect instanceof SacrificePermanentCost sacrifice && sacrifice.xForm())) {
            throw new IllegalStateException("Sacrificing an announced X permanents is an activated ability's cost only");
        }
        if (effects.stream().anyMatch(effect -> effect instanceof ExileCardFromHandCost exile && exile.exactCount())) {
            throw new IllegalStateException(
                    "Exiling an exact number of cards from hand is an activated ability's cost only");
        }
        SacrificePermanentCost sacAllCost = removeFirst(effects, SacrificePermanentCost.class,
                SacrificePermanentCost::allForm);
        CasualtyCost casualtyCost = removeFirst(effects, CasualtyCost.class);
        SacrificePermanentCost permCost = removeFirst(effects, SacrificePermanentCost.class, cost -> !cost.multiple());
        ExilePermanentCost exilePermanentCost = removeFirst(effects, ExilePermanentCost.class);
        SacrificePermanentCost multiPermCost = removeFirst(effects, SacrificePermanentCost.class,
                cost -> cost.exactCount() && cost.multiple());
        SacrificePermanentCost fractionRoundedUpCost =
                removeFirst(effects, SacrificePermanentCost.class, SacrificePermanentCost::halfForm);
        EscalateCost escalateCost = removeFirst(effects, EscalateCost.class);
        SacrificePermanentCost sacAnyNumberCost =
                removeFirst(effects, SacrificePermanentCost.class, SacrificePermanentCost::anyNumberForm);
        TapAnyNumberOfPermanentsCost tapAnyNumberCost = removeFirst(effects, TapAnyNumberOfPermanentsCost.class);
        TapCreaturesForManaCost tapCreaturesForManaCost = removeFirst(effects, TapCreaturesForManaCost.class);
        TapMultiplePermanentsCost tapMultipleCost = removeFirst(effects, TapMultiplePermanentsCost.class);
        TeamworkCost teamworkCost = removeFirst(effects, TeamworkCost.class);
        ReturnPermanentToHandCost returnAnyNumberCost =
                removeFirst(effects, ReturnPermanentToHandCost.class, ReturnPermanentToHandCost::anyNumber);
        ReturnPermanentToHandCost returnPermanentToHand = removeFirst(effects, ReturnPermanentToHandCost.class);
        PutCounterOnControlledCreatureCost putCounterCost = removeFirst(effects, PutCounterOnControlledCreatureCost.class);
        PayLifeCost payLifeCost = removeFirst(effects, PayLifeCost.class);
        List<AnyOfCost> lifeOrManaUnits = effects.stream()
                .filter(effect -> effect instanceof AnyOfCost anyOf && anyOf.isLifeOrMana())
                .map(AnyOfCost.class::cast).toList();
        effects.removeIf(effect -> effect instanceof AnyOfCost anyOf && anyOf.isLifeOrMana());
        ExileCardFromHandCost exileAnyNumberOfCardsFromHandCost =
                removeFirst(effects, ExileCardFromHandCost.class, ExileCardFromHandCost::anyNumberForm);
        ExileCardsFromGraveyardCost exileAnyNumberOfCardsFromGraveyardCost =
                removeFirst(effects, ExileCardsFromGraveyardCost.class, ExileCardsFromGraveyardCost::anyNumberForm);
        ExileCardsFromGraveyardCost exileXCardsCost =
                removeFirst(effects, ExileCardsFromGraveyardCost.class, ExileCardsFromGraveyardCost::xForm);
        PutOpponentOwnedExiledCardIntoGraveyardCost putOpponentOwnedExiledCardIntoGraveyardCost =
                removeFirst(effects, PutOpponentOwnedExiledCardIntoGraveyardCost.class);
        CollectEvidenceCost collectEvidenceCost = removeFirst(effects, CollectEvidenceCost.class);
        ExileCardsFromGraveyardCost exileNCardsCost =
                removeFirst(effects, ExileCardsFromGraveyardCost.class, ExileCardsFromGraveyardCost::exactFromYourGraveyard);
        DiscardCardTypeCost discardCost = removeFirst(effects, DiscardCardTypeCost.class);
        DiscardRandomCardCost discardRandomCost = removeFirst(effects, DiscardRandomCardCost.class);
        boolean discardHand = effects.removeIf(DiscardHandCost.class::isInstance);
        DiscardXCardsCost discardXCards = removeFirst(effects, DiscardXCardsCost.class);
        List<RepeatableAdditionalManaCost> repeatableManaCosts = effects.stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast)
                .toList();
        effects.removeIf(RepeatableAdditionalManaCost.class::isInstance);
        RepeatableAdditionalManaCost repeatableManaCost = repeatableManaCosts.isEmpty()
                ? null
                : repeatableManaCosts.size() == 1
                ? repeatableManaCosts.getFirst()
                : RepeatableAdditionalManaCost.combine(repeatableManaCosts);
        ChooseXValueCost chooseXValueCost = removeFirst(effects, ChooseXValueCost.class);
        BeholdAndExileCost beholdCost = removeFirst(effects, BeholdAndExileCost.class);
        BeholdCost beholdSelectionCost = removeFirst(effects, BeholdCost.class);
        ChooseCreatureOrWarpedCardCost chosenCreatureOrWarpedCardCost =
                removeFirst(effects, ChooseCreatureOrWarpedCardCost.class);
        DelveCost delveCost = removeFirst(effects, DelveCost.class);
        RevealCardFromHandCost revealCardCost = removeFirst(effects, RevealCardFromHandCost.class);
        ChooseCreatureTypeCost chooseCreatureTypeCost = removeFirst(effects, ChooseCreatureTypeCost.class);
        ChooseCreatureOrRevealCreatureCardCost chooseCreatureOrRevealCreatureCardCost =
                removeFirst(effects, ChooseCreatureOrRevealCreatureCardCost.class);
        TieredManaCost tieredManaCost = removeFirst(effects, TieredManaCost.class);
        SpreeAdditionalManaCost spreeAdditionalManaCost = removeFirst(effects, SpreeAdditionalManaCost.class);
        WaterbendCost waterbendCost = removeFirst(effects, WaterbendCost.class);
        ForageCost forageCost = removeFirst(effects, ForageCost.class);
        AnyOfCost anyOfCost = removeFirst(effects, AnyOfCost.class);
        PayManaCost additionalManaCost = removeFirst(effects, PayManaCost.class);
        Set<CardEffect> remaining = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        remaining.addAll(effects);
        List<CardEffect> extracted = before.stream().filter(effect -> !remaining.contains(effect)).toList();
        List<CardEffect> positions = chosenFrom == null ? extracted : before;
        LifeOrManaCost lifeOrManaCost = lifeOrManaUnits.isEmpty() ? null
                : new LifeOrManaCost(lifeOrManaUnits, lifeOrManaUnits.stream()
                        .map(unit -> positionOf(positions, unit)).toList(), baseManaCostWaived);
        return new ExtractedCosts(sacAllCost,
                casualtyCost,
                permCost, exilePermanentCost, multiPermCost,
                fractionRoundedUpCost, escalateCost,
                sacAnyNumberCost, tapAnyNumberCost, tapCreaturesForManaCost, tapMultipleCost, teamworkCost, returnAnyNumberCost,
                returnPermanentToHand,
                putCounterCost,
                payLifeCost, lifeOrManaCost, exileAnyNumberOfCardsFromHandCost,
                exileAnyNumberOfCardsFromGraveyardCost,
                exileXCardsCost, putOpponentOwnedExiledCardIntoGraveyardCost,
                collectEvidenceCost, exileNCardsCost, discardCost, discardRandomCost,
                discardHand, discardXCards, repeatableManaCost,
                chooseXValueCost, beholdCost, beholdSelectionCost, chosenCreatureOrWarpedCardCost,
                delveCost, revealCardCost, chooseCreatureOrRevealCreatureCardCost, chooseCreatureTypeCost, tieredManaCost,
                spreeAdditionalManaCost, waterbendCost,
                forageCost, landDropCost, anyOfCost, additionalManaCost, chosenFrom, extracted);
    }

    /**
     * The position of {@code cost} itself among {@code costs}, or -1 when it isn't one: an equal cost elsewhere, as a
     * second Defiler's life-or-mana cost is, is another cost.
     */
    private static int positionOf(List<CardEffect> costs, CardEffect cost) {
        for (int position = 0; position < costs.size(); position++) {
            if (costs.get(position) == cost) {
                return position;
            }
        }
        return -1;
    }

    /** Adds additional costs granted by permanents before extracting the spell's cast costs. */
    public ExtractedCosts extractAndRemove(GameData gameData, UUID playerId, Card card,
                                           List<CardEffect> effects) {
        return extractAndRemove(gameData, playerId, card, effects, true);
    }

    /** Extracts granted costs, optionally omitting life payments that reduce the base mana cost. */
    public ExtractedCosts extractAndRemove(GameData gameData, UUID playerId, Card card,
                                           List<CardEffect> effects, boolean includeBaseManaReduction) {
        if (effects.stream().noneMatch(DelveCost.class::isInstance)
                && gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.DELVE)) {
            effects.add(new DelveCost());
        }
        if (hasCreatureSpellAdditionalCountersCost(gameData, playerId, card)) {
            effects.add(new RepeatableAdditionalManaCost(List.of("{1}")));
        }
        // An offspring perpetually granted to a card that has a kicker of its own, then those static abilities give
        // the creature spell (CR 702.175a, 702.175b).
        gameData.perpetualStaticEffects(card.getId()).stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .forEach(effects::add);
        grantedOffspringCosts(gameData, playerId, card).forEach(cost ->
                effects.add(RepeatableAdditionalManaCost.singlePayment(List.of(cost))));
        ManaCost ownManaCost = gameData.manaCostOf(card);
        if (ownManaCost != null) {
            gameQueryService.getSpellCastingAbilityGrantValues(gameData, playerId, card, Keyword.REPLICATE)
                    .stream()
                    .map(value -> value > 0 ? "{" + value + "}" : ownManaCost.toManaCostString())
                    .distinct()
                    .forEach(replicateCost ->
                            effects.add(new RepeatableAdditionalManaCost(List.of(replicateCost))));
        }
        addPayLifeToReduceColoredCastCost(gameData, playerId, card, effects, includeBaseManaReduction);
        return extractAndRemove(effects, null, !includeBaseManaReduction);
    }

    private void addPayLifeToReduceColoredCastCost(GameData gameData, UUID playerId, Card card,
                                                   List<CardEffect> effects, boolean includeBaseManaReduction) {
        ManaCost ownManaCost = gameData.manaCostOf(card);
        ManaCost remaining = includeBaseManaReduction && ownManaCost != null ? ownManaCost : new ManaCost("");
        for (var entry : gameData.playerBattlefields.entrySet()) {
            UUID sourceControllerId = entry.getKey();
            for (Permanent permanent : entry.getValue()) {
                if (!gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, PayLifeToReduceColoredCastCostEffect.class)) {
                    continue;
                }
                List<PayLifeToReduceColoredCastCostEffect> applicable = permanent.getCard().getStaticEffects().stream()
                        .filter(PayLifeToReduceColoredCastCostEffect.class::isInstance)
                        .map(PayLifeToReduceColoredCastCostEffect.class::cast)
                        .filter(effect -> appliesToCaster(effect.scope(), sourceControllerId, playerId))
                        .filter(effect -> predicateEvaluationService.matchesCardPredicate(
                                card, effect.spellFilter(), permanent.getCard().getId(), gameData, playerId))
                        .toList();
                for (PayLifeToReduceColoredCastCostEffect effect : applicable) {
                    ManaCost reduced = remaining.reducedByColoredOnly(new ManaCost(effect.reductionManaCost()));
                    StringBuilder restored = new StringBuilder();
                    for (var color : remaining.getColoredCosts().entrySet()) {
                        int count = color.getValue() - reduced.getColoredCosts().getOrDefault(color.getKey(), 0);
                        restored.append(("{" + color.getKey().getCode() + "}").repeat(Math.max(0, count)));
                    }
                    effects.add(AnyOfCost.lifeOrMana(effect.lifeAmount(), restored.toString()));
                    remaining = reduced;
                }
            }
        }
    }

    private boolean appliesToCaster(CostModificationScope scope,
                                    UUID sourceControllerId, UUID casterId) {
        return switch (scope) {
            case SELF -> sourceControllerId.equals(casterId);
            case OPPONENT -> !sourceControllerId.equals(casterId);
            case ALL -> true;
        };
    }

    /**
     * Returns whether an active Chorus of the Conclave-style effect applies to this spell: "creature spells you cast"
     * names the effect's controller (CR 109.5), so only a permanent {@code playerId} controls offers it.
     */
    public boolean hasCreatureSpellAdditionalCountersCost(GameData gameData, UUID playerId, Card card) {
        if (!gameQueryService.cardHasType(card, CardType.CREATURE, gameData, playerId)) {
            return false;
        }
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .anyMatch(permanent -> gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, CreatureSpellAdditionalCountersCostEffect.class));
    }

    /**
     * The costs of the offspring that the static abilities of permanents {@code playerId} controls give {@code card} as
     * a creature spell they cast, from whichever zone (Zinnia, Valley's Voice): one per granting ability, each an
     * instance of its own (CR 702.175b).
     */
    public List<String> grantedOffspringCosts(GameData gameData, UUID playerId, Card card) {
        if (card == null || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, playerId)) {
            return List.of();
        }
        List<String> costs = new ArrayList<>();
        for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (!gameQueryService.hasActiveStaticEffect(gameData, source, GrantOffspringToCreatureSpellsEffect.class)) {
                continue;
            }
            for (CardEffect effect : source.getCard().getStaticEffects()) {
                if (effect instanceof GrantOffspringToCreatureSpellsEffect grant) {
                    costs.add(grant.offspringCost());
                }
            }
        }
        return costs;
    }

    /**
     * The enters triggers of the offspring {@link #grantedOffspringCosts} gives {@code card} (CR 702.175a), which the
     * spell keeps for the permanent it becomes (CR 400.7b). Each is a single-payment cost added after the card's own
     * and perpetually granted ones, so its trigger reads the payment of that mana after theirs (CR 702.175b).
     */
    public List<TriggeredAbility> grantedOffspringEntryAbilities(GameData gameData, UUID playerId, Card card) {
        List<String> costs = grantedOffspringCosts(gameData, playerId, card);
        if (costs.isEmpty()) {
            return List.of();
        }
        List<TriggeredAbility> abilities = new ArrayList<>();
        Map<String, Integer> earlierGrants = new HashMap<>();
        for (String cost : costs) {
            int instance = 1 + RepeatableAdditionalManaCost.singlePaymentOptionCount(card.getCastingCosts(), cost)
                    + RepeatableAdditionalManaCost.singlePaymentOptionCount(
                            gameData.perpetualStaticEffects(card.getId()), cost)
                    + earlierGrants.merge(cost, 1, Integer::sum) - 1;
            abilities.add(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                    TriggerOptions.DEFAULT.withInterveningIf(new RepeatedAdditionalCostPaid(cost, instance)),
                    CreateTokenCopyOfTargetPermanentEffect.offspringCopy()));
        }
        return abilities;
    }

    /**
     * Resolves the X value supplied by an additional cost whose payment count defines X.
     * This is needed before cast-time target validation, while payment itself still happens later.
     */
    public int resolveXValue(ExtractedCosts costs, CostSelection selection, int announcedXValue) {
        if (costs.sacrificeAnyNumberCost() != null
                || costs.tapAnyNumberCost() != null
                || costs.returnAnyNumberCost() != null) {
            return selection.sacrificePermanentIds() == null ? 0 : selection.sacrificePermanentIds().size();
        }
        return announcedXValue;
    }

    /** Reads the card's additional cast costs without touching the card (for gating queries). */
    public ExtractedCosts peek(Card card) {
        return extractAndRemove(new ArrayList<>(card.getCastingCostsAndSpellEffects()));
    }

    /** Reads printed and battlefield-granted additional cast costs without touching the card. */
    public ExtractedCosts peek(GameData gameData, UUID playerId, Card card) {
        return extractAndRemove(gameData, playerId, card, new ArrayList<>(card.getCastingCostsAndSpellEffects()));
    }

    /**
     * The costs with the chosen alternative of their "[A] or [B]" cost in that alternative's own slot, so it is
     * validated and paid like the same cost standing alone (CR 601.2b, 601.2h); the costs unchanged when they have no
     * such cost. Every reader of a cast's costs and its selection calls this, so they agree on the alternative.
     */
    public ExtractedCosts withChosenAlternative(ExtractedCosts costs, CostSelection selection, Card card) {
        if (costs.anyOfCost() == null) {
            return costs;
        }
        CostEffect chosen = chosenAlternative(costs.anyOfCost(), selection.announcedSides()
                .get(positionOf(costs.extractedCosts(), costs.anyOfCost())), card);
        List<CardEffect> chosenCosts = new ArrayList<>(costs.extractedCosts().size());
        for (CardEffect cost : costs.extractedCosts()) {
            chosenCosts.add(cost == costs.anyOfCost() ? chosen : cost);
        }
        return extractAndRemove(chosenCosts, costs.anyOfCost(), costs.baseManaCostWaived());
    }

    /**
     * The alternative of an "[A] or [B]" additional cost the caster announced (CR 601.2b): {@code announcedSide}, the
     * side a payment is keyed to (the {@code alternative} of its {@link CostKey}), whether that side takes objects or,
     * as paying life or mana does, none. With no side announced ({@code null}) the mana alternative is paid, else the
     * life alternative; a cost with neither must be announced, and a side it doesn't have is refused.
     */
    public CostEffect chosenAlternative(AnyOfCost cost, Integer announcedSide, Card card) {
        String mustPay = mustPayMessage(cost, card);
        if (announcedSide != null) {
            if (announcedSide < 0 || announcedSide >= cost.alternatives().size()) {
                throw new IllegalStateException(mustPay + ": the cost has no such alternative");
            }
            return cost.alternatives().get(announcedSide);
        }
        return cost.alternatives().stream().filter(PayManaCost.class::isInstance).findFirst()
                .or(() -> cost.alternatives().stream().filter(PayLifeCost.class::isInstance).findFirst())
                .orElseThrow(() -> new IllegalStateException(mustPay));
    }

    private static String mustPayMessage(AnyOfCost cost, Card card) {
        return "Must " + String.join(" or ",
                cost.alternatives().stream().map(AdditionalSpellCostService::alternativeWords).toList())
                + " to cast " + card.getName();
    }

    /** The words "Must [alternative] or [alternative]" names an alternative of an "[A] or [B]" cost with. */
    public static String alternativeWords(CostEffect alternative) {
        return switch (alternative) {
            case SacrificePermanentCost cost -> "sacrifice " + cost.description();
            case DiscardCardTypeCost ignored -> "discard a card";
            case PayLifeCost cost -> "pay " + cost.fixedAmount() + " life";
            case PayManaCost cost -> "pay " + cost.manaCost();
            case PutCounterOnControlledCreatureCost ignored -> "put counters on a creature you control";
            case ExileCardsFromGraveyardCost cost -> "exile " + cost.count() + " cards from your graveyard";
            case TapMultiplePermanentsCost ignored -> "tap an untapped permanent";
            case ForageCost ignored -> "forage";
            default -> alternative.getClass().getSimpleName();
        };
    }

    /** The option text a caster choosing how to pay an "[A] or [B]" cost is offered one alternative with. */
    public static String alternativeLabel(CostEffect alternative) {
        return switch (alternative) {
            case DiscardCardTypeCost ignored -> "Discard a card";
            case PayLifeCost cost -> "Pay " + cost.fixedAmount() + " life";
            case SacrificePermanentCost cost -> "Sacrifice " + cost.description();
            case PayManaCost cost -> "Pay " + cost.manaCost();
            case PutCounterOnControlledCreatureCost ignored -> "Put counters on a creature you control";
            case TapMultiplePermanentsCost ignored -> "Tap an untapped permanent";
            case ExileCardsFromGraveyardCost cost -> "Exile " + cost.count() + " cards from your graveyard";
            default -> alternativeWords(alternative);
        };
    }

    /**
     * The alternatives of {@code card}'s "[A] or [B]" additional cast cost its caster chooses from while casting it from
     * hand, the command zone, exile or the top of a library (CR 601.2b), in the cost's order, each with the objects that can pay it and whether it can be paid now
     * (CR 118.3), and the key a payment announcing it is keyed to: the cost's position among the spell's additional
     * costs with the side's ({@link CostKey.Group#ADDITIONAL}), naming the objects that pay it, or nothing for the
     * mana and the life sides. Foraging is offered as its two ways, sacrificing a Food or exiling three cards from the
     * graveyard, both under the forage side's key. Empty when the card has no such cost, or only a life-or-mana one,
     * whose life side the card view's {@code additionalCostLifeKey} names.
     */
    public List<CastCostAlternative> castCostAlternatives(GameData gameData, UUID playerId, Card card) {
        ExtractedCosts costs = peek(card);
        AnyOfCost anyOf = costs.anyOfCost();
        if (anyOf == null) {
            return List.of();
        }
        int position = positionOf(costs.extractedCosts(), anyOf);
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<CastCostAlternative> alternatives = new ArrayList<>();
        for (int side = 0; side < anyOf.alternatives().size(); side++) {
            CostEffect alternative = anyOf.alternatives().get(side);
            CostKey key = CostKey.alternative(CostKey.Group.ADDITIONAL, position, side);
            if (alternative instanceof ForageCost forage) {
                List<UUID> foods = permanentIds(battlefield, permanent ->
                        predicateEvaluationService.matchesPermanentPredicate(
                                gameData, permanent, forage.consumedPermanentFilter())
                                && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent));
                List<Integer> graveyardCards = graveyardIndices(graveyard, candidate ->
                        !candidate.getId().equals(card.getId()));
                alternatives.add(new CastCostAlternative(CastCostAlternative.Kind.SACRIFICE,
                        "Forage: sacrifice a Food", !foods.isEmpty(), foods, List.of(), List.of(), 1, null, key));
                alternatives.add(new CastCostAlternative(CastCostAlternative.Kind.EXILE_FROM_GRAVEYARD,
                        "Forage: exile " + forage.consumedGraveyardCardCount() + " cards from your graveyard",
                        graveyardCards.size() >= forage.consumedGraveyardCardCount(), List.of(), List.of(),
                        graveyardCards, forage.consumedGraveyardCardCount(), null, key));
                continue;
            }
            alternatives.add(castCostAlternative(gameData, playerId, card, alternative, battlefield, graveyard, key));
        }
        return alternatives;
    }

    private CastCostAlternative castCostAlternative(GameData gameData, UUID playerId, Card card, CostEffect alternative,
                                                    List<Permanent> battlefield, List<Card> graveyard, CostKey key) {
        boolean payable = alternativeSatisfiable(gameData, playerId, card, alternative, false);
        String label = alternativeLabel(alternative);
        return switch (alternative) {
            case PayManaCost cost -> new CastCostAlternative(CastCostAlternative.Kind.PAY_MANA, label, payable,
                    List.of(), List.of(), List.of(), 0, cost.manaCost(), key);
            case PayLifeCost ignored -> new CastCostAlternative(CastCostAlternative.Kind.PAY_LIFE, label, payable,
                    List.of(), List.of(), List.of(), 0, null, key);
            case DiscardCardTypeCost cost -> new CastCostAlternative(CastCostAlternative.Kind.DISCARD, label, payable,
                    List.of(), discardCostIndices(gameData, playerId, card, cost), List.of(), cost.count(), null, key);
            case SacrificePermanentCost cost -> new CastCostAlternative(CastCostAlternative.Kind.SACRIFICE, label,
                    payable, permanentIds(battlefield, permanent ->
                            predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter())
                                    && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)),
                    List.of(), List.of(), cost.count(), null, key);
            case PutCounterOnControlledCreatureCost cost -> new CastCostAlternative(
                    CastCostAlternative.Kind.PUT_COUNTERS, label, payable, permanentIds(battlefield, permanent ->
                            isChoosableCreature(gameData, permanent)
                                    && canReceiveCounters(gameData, permanent, cost.counterType())),
                    List.of(), List.of(), 1, null, key);
            case TapMultiplePermanentsCost cost -> new CastCostAlternative(CastCostAlternative.Kind.TAP, label,
                    payable, permanentIds(battlefield, permanent -> !permanent.isTapped()
                            && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter())
                            && !gameQueryService.cantBeChosen(gameData, permanent)),
                    List.of(), List.of(), fixedTapCount(cost), null, key);
            case ExileCardsFromGraveyardCost cost -> new CastCostAlternative(
                    CastCostAlternative.Kind.EXILE_FROM_GRAVEYARD, label, payable, List.of(), List.of(),
                    graveyardIndices(graveyard, candidate ->
                            (cost.requiredType() == null || candidate.hasType(cost.requiredType()))
                                    && (cost.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                                    candidate, cost.predicate(), null, gameData))),
                    cost.count(), null, key);
            default -> throw new IllegalStateException(
                    "A cast request can't name " + alternativeWords(alternative) + " as an additional cost payment");
        };
    }

    private static List<UUID> permanentIds(List<Permanent> battlefield, Predicate<Permanent> eligible) {
        return battlefield.stream().filter(eligible).map(Permanent::getId).toList();
    }

    private static List<Integer> graveyardIndices(List<Card> graveyard, Predicate<Card> eligible) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < graveyard.size(); i++) {
            if (eligible.test(graveyard.get(i))) {
                indices.add(i);
            }
        }
        return indices;
    }

    private <T extends CardEffect> T removeFirst(List<CardEffect> effects, Class<T> type) {
        return removeFirst(effects, type, cost -> true);
    }

    /** The first of {@code effects} of {@code type} that {@code which} accepts, after removing every one it accepts. */
    private <T extends CardEffect> T removeFirst(List<CardEffect> effects, Class<T> type,
                                                 java.util.function.Predicate<T> which) {
        T cost = effects.stream().filter(type::isInstance).map(type::cast).filter(which).findFirst().orElse(null);
        if (cost != null) {
            effects.removeIf(effect -> type.isInstance(effect) && which.test(type.cast(effect)));
        }
        return cost;
    }

    // ------------------------------------------------------------------
    // Satisfiability — can the costs be paid at all, with the best selection?
    // ------------------------------------------------------------------

    /**
     * True when every additional cast cost on the card could be paid by some selection right now.
     * The engine's single satisfiability query: the AI castability check, the MCTS simulator and
     * the playable-card computation all route here, so they can never disagree with the
     * validation below.
     */
    public boolean satisfiable(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, false);
    }

    /** True when the additional costs on a graveyard cast can be paid at all. */
    public boolean satisfiableForGraveyardCast(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, true);
    }

    private boolean satisfiable(GameData gameData, UUID playerId, Card card,
                                boolean includeFlashbackOnlyCosts) {
        return satisfiable(gameData, playerId, card, includeFlashbackOnlyCosts, false);
    }

    /** Checks required additional costs when the spell's printed mana cost will not be paid. */
    public boolean satisfiableWithoutManaCost(GameData gameData, UUID playerId, Card card) {
        return satisfiable(gameData, playerId, card, false, true);
    }

    private boolean satisfiable(GameData gameData, UUID playerId, Card card,
                                boolean includeFlashbackOnlyCosts, boolean withoutManaCost) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        // Battlefield static effects may prohibit life payments or particular permanent sacrifices.
        boolean lifePaymentAllowed = gameQueryService.canPayLifeForCosts(gameData, playerId);
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (!costSatisfiable(gameData, playerId, card, effect, includeFlashbackOnlyCosts, withoutManaCost,
                    battlefield, graveyard, hand, lifePaymentAllowed)) {
                return false;
            }
        }
        return true;
    }

    /**
     * True when the caster could pay one additional cast cost of {@code card} right now. An "[A] or [B]" cost can be
     * paid while any alternative can (CR 118.3).
     */
    public boolean alternativeSatisfiable(GameData gameData, UUID playerId, Card card, CostEffect alternative,
                                          boolean withoutManaCost) {
        return costSatisfiable(gameData, playerId, card, alternative, false, withoutManaCost,
                gameData.playerBattlefields.getOrDefault(playerId, List.of()),
                gameData.playerGraveyards.getOrDefault(playerId, List.of()),
                gameData.playerHands.getOrDefault(playerId, List.of()),
                gameQueryService.canPayLifeForCosts(gameData, playerId));
    }

    private boolean costSatisfiable(GameData gameData, UUID playerId, Card card, CardEffect effect,
                                    boolean includeFlashbackOnlyCosts, boolean withoutManaCost,
                                    List<Permanent> battlefield, List<Card> graveyard, List<Card> hand,
                                    boolean lifePaymentAllowed) {
        switch (effect) {
            case AnyOfCost cost -> {
                return cost.alternatives().stream().anyMatch(alternative -> costSatisfiable(gameData, playerId,
                        card, alternative, includeFlashbackOnlyCosts, withoutManaCost, battlefield, graveyard,
                        hand, lifePaymentAllowed));
            }
            case LandDropCost ignored -> {
                if (!canPayLandDropCost(gameData, playerId)) return false;
            }
            // Casualty is optional, so it never makes a spell uncastable by itself.
            case CasualtyCost ignored -> { }
            case ForageCost cost -> {
                if (!canPayForageCost(gameData, playerId, card, cost)) {
                    return false;
                }
            }
            case ExilePermanentCost cost -> {
                if (battlefield.stream().noneMatch(p ->
                        predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter())
                                && !gameQueryService.cantBeChosen(gameData, p))) {
                    return false;
                }
            }
            case PayManaCost cost -> {
                ManaPool pool = gameData.playerManaPools.get(playerId);
                boolean canPayMana = withoutManaCost
                        ? pool != null && new ManaCost(cost.manaCost()).canPay(pool, ManaSpendRules.contextFor(
                        manaSpendRules, gameData, playerId, pool, new ManaPaidFor.Spell(card)), 0)
                        : canAffordManaOption(gameData, playerId, card, cost.manaCost());
                if (!canPayMana) {
                    return false;
                }
            }
            case ReturnPermanentToHandCost cost when cost.anyNumber() -> { }
            case ReturnPermanentToHandCost cost -> {
                if (battlefield.stream().noneMatch(p ->
                        predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter())
                                && !gameQueryService.cantBeChosen(gameData, p))) {
                    return false;
                }
            }
            case PutCounterOnControlledCreatureCost cost -> {
                if (!cost.optional()
                        && battlefield.stream().noneMatch(p -> isChoosableCreature(gameData, p))) {
                    return false;
                }
            }
            case SacrificePermanentCost cost when cost.halfForm() -> {
                long matching = battlefield.stream()
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                        .count();
                int required = cost.halfOf((int) matching);
                long sacrificable = battlefield.stream()
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                        .filter(p -> gameQueryService.canChooseToSacrificeForCosts(gameData, p))
                        .count();
                if (sacrificable < required) return false;
            }
            case SacrificePermanentCost cost when cost.allForm() -> {
                if (battlefield.stream().anyMatch(p -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, p, cost.filter())
                        && !gameQueryService.canSacrificePermanentForCosts(gameData, p))) return false;
            }
            // Sacrificing "any number of" permanents is payable with zero, so it never blocks a cast.
            case SacrificePermanentCost cost when cost.anyNumberForm() -> { }
            case SacrificePermanentCost cost when cost.xForm() ->
                    throw new IllegalStateException("Sacrificing X permanents is an activated ability's cost only");
            case SacrificePermanentCost cost -> {
                if (cost.optional()) {
                    return true;
                }
                long matching = battlefield.stream()
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                        .filter(p -> gameQueryService.canChooseToSacrificeForCosts(gameData, p))
                        .count();
                if (matching < cost.count()) return false;
            }
            case TapMultiplePermanentsCost cost -> {
                int required = fixedTapCount(cost);
                long matching = battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                        .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                        .count();
                if (matching < required) return false;
            }
            // Teamwork is optional, so declining it is always legal.
            case TeamworkCost ignored -> { }
            case WaterbendCost cost -> {
                if (cost.optional()) {
                    return true;
                }
                int amount = cost.effectiveAmount(0);
                long matching = battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> gameQueryService.isArtifact(gameData, p)
                                || gameQueryService.isCreature(gameData, p))
                        .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                        .count();
                int availableMana = gameData.playerManaPools.getOrDefault(playerId, new ManaPool()).getTotalAllMana();
                if (availableMana + Math.min(amount, (int) matching) < amount) return false;
            }
            case ExileCardsFromGraveyardCost cost when cost.exactCount() -> {
                if (!includeFlashbackOnlyCosts && cost.onlyFromGraveyard()) {
                    return true;
                }
                long matchingCount = graveyard.stream()
                        .filter(c -> (cost.requiredType() == null || c.hasType(cost.requiredType()))
                                && (cost.predicate() == null
                                || predicateEvaluationService.matchesCardPredicate(c, cost.predicate(), null, gameData)))
                        .count();
                if (matchingCount < cost.count()) return false;
            }
            case PutOpponentOwnedExiledCardIntoGraveyardCost ignored -> {
                if (gameData.exiledCards.stream().noneMatch(exiled ->
                        gameData.playerIds.contains(exiled.ownerId())
                                && !playerId.equals(exiled.ownerId()))) return false;
            }
            case ExileCardsFromGraveyardCost cost when cost.xForm() -> {
                if (graveyard.stream().noneMatch(c -> cost.requiredType() == null || c.hasType(cost.requiredType()))) return false;
            }
            case ExileCardFromHandCost cost when cost.exactCount() -> throw new IllegalStateException(
                    "Exiling an exact number of cards from hand is an activated ability's cost only");
            // Exiling "any number of" hand cards is payable with zero, so it never blocks a cast.
            case ExileCardFromHandCost ignored -> { }
            // Exiling "any number of" graveyard cards is payable with zero, so it never blocks a cast.
            case ExileCardsFromGraveyardCost ignored -> { }
            case CollectEvidenceCost cost -> {
                if (!cost.optional() && graveyard.stream()
                        .filter(cardInGraveyard -> matchesCollectEvidenceCard(gameData, cardInGraveyard, cost))
                        .mapToInt(cardInGraveyard -> collectEvidenceValue(gameData, cardInGraveyard, cost)).sum()
                        < cost.minimumManaValue()) return false;
            }
            case DiscardCardTypeCost cost -> {
                if (discardCostIndices(gameData, playerId, card, cost).size() < cost.count()) return false;
            }
            case RevealCardFromHandCost cost -> {
                if (!cost.optional() && revealCardIndices(gameData, playerId, card, cost).isEmpty()) return false;
            }
            case ChooseCreatureOrRevealCreatureCardCost ignored -> {
                boolean hasCreature = battlefield.stream()
                        .anyMatch(permanent -> isChoosableCreature(gameData, permanent));
                boolean hasCreatureCard = hand.stream()
                        .filter(candidate -> !candidate.getId().equals(card.getId()))
                        .anyMatch(candidate -> candidate.hasType(CardType.CREATURE));
                if (!hasCreature && !hasCreatureCard) return false;
            }
            case DiscardRandomCardCost ignored -> {
                if (hand.stream().noneMatch(candidate -> !candidate.getId().equals(card.getId()))) return false;
            }
            // Choosing X consumes no resource and is always satisfiable within its declared range.
            case ChooseXValueCost ignored -> { }
            case ChooseCreatureTypeCost ignored -> { }
            // A life payment is only legal while the life total covers it (CR 119.4); "pay X life" is always
            // payable, as X may be announced as 0.
            case PayLifeCost cost -> {
                int amount = spellLifePayment(gameData, playerId, cost, 0);
                if (amount > 0 && !lifePaymentAllowed) return false;
                if (gameData.getLife(playerId) < amount) return false;
            }
             // Escalate is payable with a single mode (zero extra payments), so it never blocks
             // playability by itself — concrete mode+payment selections are validated at cast.
             case EscalateCost ignored -> { }
             // Entwine is paid as a fixed mana suffix only when all modes are selected.
             case TieredManaCost ignored -> { }
            // Discarding your entire hand is legal with an empty hand.
            case DiscardHandCost ignored -> { }
            // "Discard X cards" is payable with X = 0, so it never blocks a cast on its own;
            // the announced X is checked against the hand by validateDiscardXCardsCost.
            case DiscardXCardsCost ignored -> { }
            // Tapping "any number of" permanents is payable with zero, so it never blocks a cast.
            case TapAnyNumberOfPermanentsCost ignored -> { }
            case TapCreaturesForManaCost ignored -> { }
            case BeholdAndExileCost cost -> {
                boolean hasPermanent = battlefield.stream().anyMatch(p ->
                        predicateEvaluationService.matchesPermanentPredicate(
                                gameData, p, new PermanentHasSubtypePredicate(cost.subtype()))
                                && !gameQueryService.cantBeChosen(gameData, p));
                boolean hasHandCard = hand.stream().anyMatch(c ->
                        !c.getId().equals(card.getId())
                                && predicateEvaluationService.matchesCardPredicate(
                                c, new CardSubtypePredicate(cost.subtype()), c.getId(), gameData));
                if (!hasPermanent && !hasHandCard) return false;
            }
            // Fixed BeholdCost is a flashback-only additional cost. Optional chosen-type
            // BeholdCost is payable by declining the optional cost.
            case BeholdCost cost -> {
                if (cost.alternativeManaCost() != null) {
                    boolean canBehold = battlefield.stream().anyMatch(permanent ->
                            predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                                    new PermanentHasSubtypePredicate(cost.subtype()))
                                    && !gameQueryService.cantBeChosen(gameData, permanent))
                            || hand.stream().anyMatch(candidate -> !candidate.getId().equals(card.getId())
                            && predicateEvaluationService.matchesCardPredicate(candidate,
                                    new CardSubtypePredicate(cost.subtype()), candidate.getId(), gameData));
                    if (!canBehold && !canAffordManaOption(gameData, playerId, card,
                            cost.alternativeManaCost())) return false;
                }
                if (includeFlashbackOnlyCosts && !cost.optional() && !cost.chosenCreatureType()) {
                    long matchingPermanents = battlefield.stream()
                            .filter(p -> predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, p, new PermanentHasSubtypePredicate(cost.subtype())))
                            .filter(p -> !gameQueryService.cantBeChosen(gameData, p))
                            .count();
                    long matchingHandCards = hand.stream()
                            .filter(c -> !c.getId().equals(card.getId()))
                            .filter(c -> predicateEvaluationService.matchesCardPredicate(
                                    c, new CardSubtypePredicate(cost.subtype()), c.getId(), gameData))
                            .count();
                    if (matchingPermanents + matchingHandCards < cost.count()) return false;
                }
            }
            case ChooseCreatureOrWarpedCardCost ignored -> {
                boolean hasCreature = battlefield.stream()
                        .anyMatch(permanent -> isChoosableCreature(gameData, permanent));
                boolean hasWarpedCreatureCard = gameData.exiledCards.stream()
                        .filter(entry -> playerId.equals(entry.ownerId()) && !entry.faceDown())
                        .map(ExiledCardEntry::card)
                        .anyMatch(exiledCard -> exiledCard.hasType(CardType.CREATURE)
                                && gameData.isWarpedExileStay(exiledCard.getId()));
                if (!hasCreature && !hasWarpedCreatureCard) return false;
            }
            default -> { }
        }
        return true;
    }

    /**
     * Hand indices (as the caller/UI sees them, with the spell still in hand) whose card can pay
     * the spell's "discard a card" additional cast cost (plain discard, or the discard option of
     * discard-or-pay-mana). Returns {@code null} when the card has no such cost, an empty list when
     * the cost exists but is unpayable via discard (the discard alternative of an "[A] or [B]" cost included). Any card
     * other than the spell itself that
     * matches the cost's predicate qualifies (CR 601.2b — the spell is on the stack when costs are
     * paid, so it can never be its own discard).
     */
    public List<Integer> validDiscardCostIndices(GameData gameData, UUID playerId, Card card) {
        ExtractedCosts costs = peek(card);
        if (costs.discardCost() != null) {
            return discardCostIndices(gameData, playerId, card, costs.discardCost());
        }
        DiscardCardTypeCost discardAlternative = costs.anyOfCost() == null ? null
                : costs.anyOfCost().alternatives().stream().filter(DiscardCardTypeCost.class::isInstance)
                        .map(DiscardCardTypeCost.class::cast).findFirst().orElse(null);
        if (discardAlternative != null) {
            return discardCostIndices(gameData, playerId, card, discardAlternative);
        }
        if (costs.revealCardCost() != null) {
            return revealCardIndices(gameData, playerId, card, costs.revealCardCost());
        }
        return null;
    }

    private List<Integer> revealCardIndices(GameData gameData, UUID playerId, Card card,
                                            RevealCardFromHandCost cost) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Card candidate = hand.get(i);
            if (!candidate.getId().equals(card.getId())
                    && (cost.predicate() == null
                    || predicateEvaluationService.matchesCardPredicate(candidate, cost.predicate(), candidate.getId(), gameData))) {
                indices.add(i);
            }
        }
        return indices;
    }

    /** The hand indices of the cards {@code cost}, a discard cost of {@code card}'s cast, could discard. */
    public List<Integer> validDiscardCostIndices(GameData gameData, UUID playerId, Card card, DiscardCardTypeCost cost) {
        return discardCostIndices(gameData, playerId, card, cost);
    }

    private List<Integer> discardCostIndices(GameData gameData, UUID playerId, Card card, DiscardCardTypeCost cost) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Card candidate = hand.get(i);
            if (candidate.getId().equals(card.getId())) continue;
            if (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(candidate, cost.predicate(), candidate.getId(), gameData)) continue;
            indices.add(i);
        }
        return indices;
    }

    // ------------------------------------------------------------------
    // Validation — is this concrete selection a legal payment? Mutates nothing.
    // ------------------------------------------------------------------

    private boolean canPayLandDropCost(GameData gameData, UUID playerId) {
        return playerId != null
                && playerId.equals(gameData.activePlayerId)
                && gameData.landDropsUsedThisTurn(playerId)
                < gameQueryService.getMaxLandsThisTurn(gameData, playerId);
    }

    public void validateLandDropCost(GameData gameData, Player player, Card card) {
        if (!canPayLandDropCost(gameData, player.getId())) {
            throw new IllegalStateException("No land drop available to cast " + card.getName());
        }
    }

    /**
     * Validates every extracted cost against the caster's selection, in canonical payment order,
     * throwing {@link IllegalStateException} on the first unpayable one. Mutates nothing — call
     * before any cost (mana included) is paid.
     */
    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts costs, CostSelection selection) {
        validateAll(gameData, player, card, costs, selection, null, null);
    }

    /**
     * Validates additional costs while retaining the announced X value for costs whose amount
     * must match the spell's mana-cost X.
     */
    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts costs, CostSelection selection, Integer announcedXValue) {
        validateAll(gameData, player, card, costs, selection, announcedXValue, true);
    }

    /** Validates additional costs while recording whether an optional waterbend cost was chosen. */
    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts costs, CostSelection selection, Integer announcedXValue,
                            boolean waterbendPaid) {
        validateAll(gameData, player, card, costs, selection, announcedXValue, waterbendPaid, null);
    }

    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts costs, CostSelection selection, Integer announcedXValue,
                            Integer resolvedCollectEvidenceMinimumManaValue) {
        validateAll(gameData, player, card, costs, selection, announcedXValue, true,
                resolvedCollectEvidenceMinimumManaValue);
    }

    /**
     * Validates additional costs using both the optional waterbend choice and any target-based
     * evidence threshold locked in when the spell's targets were chosen.
     */
    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts extractedCosts, CostSelection selection, Integer announcedXValue,
                            boolean waterbendPaid, Integer resolvedCollectEvidenceMinimumManaValue) {
        validateAll(gameData, player, card, extractedCosts, selection, announcedXValue, waterbendPaid,
                resolvedCollectEvidenceMinimumManaValue, false);
    }

    /**
     * {@link #validateAll(GameData, Player, Card, ExtractedCosts, CostSelection, Integer, boolean, Integer)} for a cast
     * that pays no mana for the spell's own mana cost when {@code ownManaCostUnpaid} (a free play, or life paid rather
     * than its mana cost), so an "[A] or [B]" cost's mana alternative is judged without it (CR 601.2f).
     */
    public void validateAll(GameData gameData, Player player, Card card,
                            ExtractedCosts extractedCosts, CostSelection selection, Integer announcedXValue,
                            boolean waterbendPaid, Integer resolvedCollectEvidenceMinimumManaValue,
                            boolean ownManaCostUnpaid) {
        ExtractedCosts costs = withChosenAlternative(extractedCosts, selection, card);
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(player.getId(), List.of());
        if (costs.landDropCost()) {
            validateLandDropCost(gameData, player, card);
        }
        if (costs.sacrificeAllCost() != null
                && battlefield.stream().anyMatch(p -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, p, costs.sacrificeAllCost().filter())
                && !gameQueryService.canSacrificePermanentForCosts(gameData, p))) {
            throw new IllegalStateException("A permanent " + card.getName()
                    + " would sacrifice can't be sacrificed to cast it");
        }
        if (costs.payLifeCost() != null) {
            validateSpellLifeCost(gameData, player, card, costs.payLifeCost(),
                    announcedXValue == null ? 0 : announcedXValue);
        }
        if (costs.lifeOrManaCost() != null) {
            LifeOrManaCost cost = costs.lifeOrManaCost();
            if (cost.paysLife(selection)) {
                validateCanPayLifeForCost(gameData, player.getId(), card);
            }
            chooseLifeOrManaPayment(gameData, player.getId(), card, cost, selection,
                    gameData.playerManaPools.get(player.getId()));
        }
        validateCasualtyCost(gameData, player, card, costs.casualtyCost(), selection.sacrificePermanentId(),
                announcedXValue);
        if (costs.forageCost() != null) {
            validateForageCost(
                    gameData, player, card, costs.forageCost(), selection, -1);
        }
        if (costs.additionalManaCost() != null
                && !canAffordManaOption(gameData, player.getId(), card, costs.additionalManaCost().manaCost(),
                        gameData.playerManaPools.get(player.getId()), ownManaCostUnpaid)) {
            throw new com.github.laxika.magicalvibes.service.spell.NotEnoughManaException(costs.chosenFrom() == null
                    ? "Not enough mana to pay " + costs.additionalManaCost().manaCost() + " for " + card.getName()
                    : mustPayMessage(costs.chosenFrom(), card));
        }
        if (costs.revealCardCost() != null) {
            validateRevealCardCost(gameData, player, card, costs.revealCardCost(),
                    selection.discardHandCardIndex(), selection.spellCardIndex());
        }
        if (costs.chooseCreatureOrRevealCreatureCardCost() != null) {
            validateChooseCreatureOrRevealCreatureCardCost(gameData, player, card, selection);
        }
        if (costs.sacrificePermanentCost() != null
                && (!costs.sacrificePermanentCost().optional() || selection.sacrificePermanentId() != null)) {
            Permanent selected = validateSingleSacrificeCost(gameData, player, card, selection.sacrificePermanentId(),
                    costs.sacrificePermanentCost().description(),
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, costs.sacrificePermanentCost().filter()));
            if (gameQueryService.isCreature(gameData, selected)) {
                validateCanSacrificeCreatureForCost(gameData, card);
            }
        }
        if (costs.exilePermanentCost() != null) {
            validateExilePermanentCost(gameData, player, card, costs.exilePermanentCost(),
                    selection.sacrificePermanentId());
        }
        if (costs.sacrificeMultiplePermanentsCost() != null) {
            validateMultipleSacrificeCost(gameData, player, card, costs.sacrificeMultiplePermanentsCost(),
                    selection.sacrificePermanentIds());
        }
        if (costs.sacrificeFractionRoundedUpCost() != null) {
            validateSacrificeFractionRoundedUpCost(gameData, player, card,
                    costs.sacrificeFractionRoundedUpCost(), selection.sacrificePermanentIds());
        }
        if (costs.escalateCost() != null && costs.escalateCost().sacrifices()) {
            validateEscalateSacrificeCost(gameData, player, card, costs.escalateCost(),
                    selection.escalateModeCount(), selection.sacrificePermanentIds());
        }
        if (costs.escalateCost() != null && costs.escalateCost().taps()) {
            validateEscalateTapCost(gameData, player, card, costs.escalateCost(),
                    selection.escalateModeCount(), selection.sacrificePermanentIds());
        }
        if (costs.sacrificeAnyNumberCost() != null) {
            validateSacrificeAnyNumberOfPermanentsCost(gameData, player, card, costs.sacrificeAnyNumberCost(),
                    selection.sacrificePermanentIds());
        }
        if (costs.tapAnyNumberCost() != null) {
            validateTapAnyNumberOfPermanentsCost(gameData, player, card, costs.tapAnyNumberCost(),
                    selection.sacrificePermanentIds());
        }
        if (costs.tapCreaturesForManaCost() != null) {
            validateTapCreaturesForManaCost(gameData, player, card,
                    selection.sacrificePermanentIds());
        }
        if (costs.tapMultipleCost() != null) {
            validateTapMultiplePermanentsCost(gameData, player, card, costs.tapMultipleCost(),
                    selection.sacrificePermanentIds(), announcedXValue == null ? 0 : announcedXValue);
        }
        if (costs.teamworkCost() != null && selection.sacrificePermanentIds() != null
                && !selection.sacrificePermanentIds().isEmpty()) {
            validateTeamworkCost(gameData, player, card, costs.teamworkCost(),
                    selection.sacrificePermanentIds());
        }
        if (costs.waterbendCost() != null
                && (!costs.waterbendCost().optional() || waterbendPaid)) {
            validateWaterbendCost(gameData, player, card, costs.waterbendCost(),
                    selection.sacrificePermanentIds(), announcedXValue == null ? 0 : announcedXValue);
        }
        if (costs.returnAnyNumberCost() != null) {
            validateReturnAnyNumberOfPermanentsToHandCost(gameData, player, card, costs.returnAnyNumberCost(),
                    selection.sacrificePermanentIds());
        }
        if (costs.returnPermanentToHand() != null) {
            validateReturnPermanentToHandCost(gameData, player, card, costs.returnPermanentToHand(),
                    selection.sacrificePermanentId());
        }
        // Sacrificing all creatures / permanents you control has no failure mode (zero is legal).
        // Discarding your entire hand has no failure mode (empty hand is legal).
        if (costs.putCounterCost() != null
                && (!costs.putCounterCost().optional() || selection.sacrificePermanentId() != null)) {
            validatePutCounterOnControlledCreatureCost(gameData, player, card, costs.putCounterCost(),
                    selection.sacrificePermanentId());
        }
        if (costs.exileAnyNumberOfCardsFromHandCost() != null) {
            validateExileAnyNumberOfCardsFromHandCost(gameData, player, card,
                    costs.exileAnyNumberOfCardsFromHandCost(), selection.discardHandCardIndices(),
                    selection.spellCardIndex());
        }
        if (costs.exileAnyNumberOfCardsFromGraveyardCost() != null) {
            validateExileAnyNumberOfCardsFromGraveyardCost(gameData, player, card,
                    costs.exileAnyNumberOfCardsFromGraveyardCost(), selection.exileGraveyardCardIndices());
        }
        if (costs.putOpponentOwnedExiledCardIntoGraveyardCost() != null) {
            validatePutOpponentOwnedExiledCardIntoGraveyardCost(
                    gameData, player, card, selection.chosenObjectId());
        }
        if (costs.exileXCardsCost() != null) {
            validateExileXCardsFromGraveyardCost(gameData, player, card, costs.exileXCardsCost(),
                    selection.exileGraveyardCardIndices(), announcedXValue);
        }
        if (costs.collectEvidenceCost() != null
                && (!costs.collectEvidenceCost().optional()
                || (selection.exileGraveyardCardIndices() != null
                && !selection.exileGraveyardCardIndices().isEmpty()))) {
            int minimumManaValue = costs.collectEvidenceCost().usesTargetManaValue()
                    ? requireResolvedCollectEvidenceMinimum(resolvedCollectEvidenceMinimumManaValue, card)
                    : costs.collectEvidenceCost().minimumManaValue();
            validateCollectEvidenceCost(gameData, player, card, costs.collectEvidenceCost(),
                    selection.exileGraveyardCardIndices(), minimumManaValue);
        }
        if (costs.exileNCardsCost() != null) {
            validateExileNCardsFromGraveyardCost(gameData, player, card, costs.exileNCardsCost(),
                    selection.exileGraveyardCardIndices(), -1);
        }
        if (costs.delveCost() != null) {
            validateDelveCost(gameData, player, card, costs.delveCost(), selection.exileGraveyardCardIndices());
        }
        if (costs.discardCost() != null) {
            if (costs.discardCost().count() == 1) {
                validateDiscardCost(gameData, player, card, costs.discardCost(),
                        selection.discardHandCardIndex(), selection.spellCardIndex());
            } else {
                validateDiscardCardsCost(gameData, player, card, costs.discardCost(),
                        selection.discardHandCardIndices(), selection.spellCardIndex());
            }
        }
        if (costs.discardRandomCost() != null) {
            validateRandomDiscardCost(gameData, player, card);
        }
        if (costs.escalateCost() != null) {
            if (costs.escalateCost().manaCost() != null && selection.escalateModeCount() < 1) {
                throw new IllegalStateException("Must choose at least one mode to cast " + card.getName());
            }
            escalatePayments(card, costs.escalateCost(), selection.escalateModeCount());
        }
        if (costs.escalateCost() != null && costs.escalateCost().discards()) {
            validateEscalateDiscardCost(gameData, player, card, costs.escalateCost(), selection.escalateModeCount(),
                    selection.discardHandCardIndices(), selection.spellCardIndex());
        }
        if (costs.tieredManaCost() != null) {
            validateTieredManaCost(card, costs.tieredManaCost(), announcedXValue == null ? 0 : announcedXValue);
        }
        if (costs.chooseXValueCost() != null) {
            validateChooseXValueCost(card, costs.chooseXValueCost(), announcedXValue != null ? announcedXValue : 0);
        }
        if (costs.beholdCost() != null) {
            validateBeholdCost(gameData, player, card, costs.beholdCost(), selection);
        }
        if (costs.beholdSelectionCost() != null) {
            validateBeholdCost(gameData, player, card, costs.beholdSelectionCost(), selection);
        }
        if (costs.chosenCreatureOrWarpedCardCost() != null) {
            validateChosenCreatureOrWarpedCard(gameData, player, card, selection.chosenObjectId());
        }
        if (costs.chooseCreatureTypeCost() != null) {
            validateChooseCreatureTypeCost(gameData, card, selection.beholdChosenSubtype());
        }
    }

    public record ChosenCreatureOrWarpedCard(UUID permanentId, Card card, int power) {
    }

    public ChosenCreatureOrWarpedCard validateChosenCreatureOrWarpedCard(
            GameData gameData, Player player, Card card, UUID chosenObjectId) {
        if (chosenObjectId == null) {
            throw new IllegalStateException("Choose a creature you control or a warped creature card in exile to cast "
                    + card.getName());
        }

        Permanent permanent = gameQueryService.findPermanentById(gameData, chosenObjectId);
        if (permanent != null) {
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, permanent.getId()))
                    || !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Must choose a creature you control to cast " + card.getName());
            }
            rejectUnchoosable(gameData, permanent);
            return new ChosenCreatureOrWarpedCard(permanent.getId(), null,
                    Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)));
        }

        ExiledCardEntry exiledEntry = gameData.findExiledCard(chosenObjectId);
        if (exiledEntry == null || !player.getId().equals(exiledEntry.ownerId())
                || exiledEntry.faceDown()
                || !exiledEntry.card().hasType(CardType.CREATURE)
                || !gameData.isWarpedExileStay(exiledEntry.card().getId())) {
            throw new IllegalStateException("Must choose a warped creature card you own in exile to cast "
                    + card.getName());
        }
        Integer power = exiledEntry.card().getPower();
        return new ChosenCreatureOrWarpedCard(null, exiledEntry.card(), power == null ? 0 : Math.max(0, power));
    }

    /** Validates the creature subtype chosen as an additional cast cost. */
    public void validateChooseCreatureTypeCost(GameData gameData, Card card, CardSubtype chosenSubtype) {
        if (chosenSubtype == null || !gameQueryService.isCreatureSubtype(chosenSubtype)) {
            throw new IllegalStateException("Choose a creature type to cast " + card.getName());
        }
    }

    public Card validateBeholdCost(GameData gameData, Player player, Card card,
                                   BeholdAndExileCost cost, CostSelection selection) {
        boolean hasPermanentChoice = selection.beholdPermanentId() != null;
        boolean hasHandChoice = selection.beholdHandCardIndex() != null;
        if (hasPermanentChoice == hasHandChoice) {
            throw new IllegalStateException("Choose either a matching permanent or a matching card from hand to cast "
                    + card.getName());
        }
        if (hasPermanentChoice) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selection.beholdPermanentId());
            if (permanent == null || !player.getId().equals(
                    gameQueryService.findPermanentController(gameData, permanent.getId()))) {
                throw new IllegalStateException("Must behold a permanent you control to cast " + card.getName());
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(
                    gameData, permanent, new PermanentHasSubtypePredicate(cost.subtype()))) {
                throw new IllegalStateException("Beheld permanent must be a " + cost.subtype().name().toLowerCase());
            }
            rejectUnchoosable(gameData, permanent);
            return permanent.getOriginalCard();
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        int selectedIndex = selection.beholdHandCardIndex();
        if (selectedIndex == selection.spellCardIndex() || hand == null) {
            throw new IllegalStateException("Must behold a matching card from hand to cast " + card.getName());
        }
        int effectiveIndex = selection.spellCardIndex() >= 0 && selectedIndex > selection.spellCardIndex()
                ? selectedIndex - 1 : selectedIndex;
        if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
            throw new IllegalStateException("Invalid hand card selected for behold");
        }
        Card beheldCard = hand.get(effectiveIndex);
        if (!predicateEvaluationService.matchesCardPredicate(
                beheldCard, new CardSubtypePredicate(cost.subtype()), beheldCard.getId(), gameData)) {
            throw new IllegalStateException("Beheld card must be a " + cost.subtype().name().toLowerCase());
        }
        return beheldCard;
    }

    public void validateBeholdCost(GameData gameData, Player player, Card card,
                                   BeholdCost cost, CostSelection selection) {
        if (cost.chosenCreatureType()) {
            validateBeholdSelectionCost(gameData, player, card, cost, selection);
            return;
        }
        List<UUID> permanentIds = selection.beholdPermanentIds() != null
                ? selection.beholdPermanentIds() : List.of();
        List<Integer> handIndices = selection.beholdHandCardIndices() != null
                ? selection.beholdHandCardIndices() : List.of();
        if (permanentIds.isEmpty() && handIndices.isEmpty() && cost.optional()) {
            return;
        }
        if (permanentIds.size() + handIndices.size() != cost.count()) {
            throw new IllegalStateException("Must behold exactly " + cost.count() + " "
                    + cost.subtype().name().toLowerCase());
        }
        if (Set.copyOf(permanentIds).size() != permanentIds.size()) {
            throw new IllegalStateException("Cannot behold the same permanent more than once");
        }
        if (Set.copyOf(handIndices).size() != handIndices.size()) {
            throw new IllegalStateException("Cannot behold the same card more than once");
        }
        Set<UUID> chosenObjectIds = new java.util.HashSet<>(permanentIds);
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null || !player.getId().equals(
                    gameQueryService.findPermanentController(gameData, permanentId))) {
                throw new IllegalStateException("Must behold a permanent you control");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(
                    gameData, permanent, new PermanentHasSubtypePredicate(cost.subtype()))) {
                throw new IllegalStateException("Beheld permanent must be a " + cost.subtype().name().toLowerCase());
            }
            rejectUnchoosable(gameData, permanent);
        }

        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        for (Integer selectedIndex : handIndices) {
            if (selectedIndex == null) {
                throw new IllegalStateException("Invalid hand card selected for behold");
            }
            int effectiveIndex = selection.spellCardIndex() >= 0 && selectedIndex > selection.spellCardIndex()
                    ? selectedIndex - 1 : selectedIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Invalid hand card selected for behold");
            }
            Card beheldCard = hand.get(effectiveIndex);
            if (beheldCard.getId().equals(card.getId())
                    || !predicateEvaluationService.matchesCardPredicate(
                    beheldCard, new CardSubtypePredicate(cost.subtype()), beheldCard.getId(), gameData)) {
                throw new IllegalStateException("Beheld card must be a " + cost.subtype().name().toLowerCase());
            }
            if (!chosenObjectIds.add(beheldCard.getId())) {
                throw new IllegalStateException("Cannot behold the same object more than once");
            }
        }
    }

    private void validateBeholdSelectionCost(GameData gameData, Player player, Card card,
                                             BeholdCost cost, CostSelection selection) {
        List<UUID> permanentIds = selection.beholdPermanentIds() != null
                ? selection.beholdPermanentIds() : List.of();
        List<Integer> handIndices = selection.beholdHandCardIndices() != null
                ? selection.beholdHandCardIndices() : List.of();
        if (permanentIds.isEmpty() && handIndices.isEmpty() && cost.optional()
                && selection.beholdChosenSubtype() == null) {
            return;
        }
        if (permanentIds.size() + handIndices.size() != cost.count()) {
            throw new IllegalStateException("Must behold exactly " + cost.count() + " creatures of the chosen type");
        }
        CardSubtype chosenSubtype = selection.beholdChosenSubtype();
        if (chosenSubtype == null) {
            throw new IllegalStateException("Choose a creature type to pay the behold cost");
        }
        Set<UUID> chosenObjectIds = new java.util.HashSet<>();
        for (UUID permanentId : permanentIds) {
            if (permanentId == null || !chosenObjectIds.add(permanentId)) {
                throw new IllegalStateException("Cannot behold the same object more than once");
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null || !player.getId().equals(
                    gameQueryService.findPermanentController(gameData, permanentId))
                    || !gameQueryService.isCreature(gameData, permanent)
                    || !predicateEvaluationService.matchesPermanentPredicate(
                    gameData, permanent, new PermanentHasSubtypePredicate(chosenSubtype))) {
                throw new IllegalStateException("Beheld permanents must be creatures you control of the chosen type");
            }
            rejectUnchoosable(gameData, permanent);
        }

        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        for (Integer selectedIndex : handIndices) {
            if (selectedIndex == null) {
                throw new IllegalStateException("Invalid hand card selected for behold");
            }
            int effectiveIndex = selection.spellCardIndex() >= 0 && selectedIndex > selection.spellCardIndex()
                    ? selectedIndex - 1 : selectedIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Invalid hand card selected for behold");
            }
            Card beheldCard = hand.get(effectiveIndex);
            if (beheldCard.getId().equals(card.getId())
                    || !beheldCard.hasType(CardType.CREATURE)
                    || !predicateEvaluationService.matchesCardPredicate(
                    beheldCard, new CardSubtypePredicate(chosenSubtype), beheldCard.getId(), gameData)) {
                throw new IllegalStateException("Beheld cards must be creatures of the chosen type");
            }
            if (!chosenObjectIds.add(beheldCard.getId())) {
                throw new IllegalStateException("Cannot behold the same object more than once");
            }
        }
    }

    /** Validates the caster's chosen X against a range declared by an additional cast cost. */
    public void validateChooseXValueCost(Card card, ChooseXValueCost cost, int chosenXValue) {
        if (chosenXValue < cost.minValue() || chosenXValue > cost.maxValue()) {
            throw new IllegalStateException("X must be between " + cost.minValue() + " and "
                    + cost.maxValue() + " for " + card.getName());
        }
    }

    /**
     * Validates a fixed "pay N life" additional cast cost (Fumarole). A player may pay life only
     * while their life total is at least the amount paid (CR 119.4).
     */
    public void validatePayLifeCost(GameData gameData, Player player, Card card, PayLifeCost cost) {
        validateCanPayLifeForCost(gameData, player.getId(), card);
        int life = gameData.getLife(player.getId());
        int amount = cost.fixedAmount();
        if (life < amount) {
            throw new IllegalStateException("Not enough life to pay " + amount + " life for " + card.getName());
        }
    }

    /**
     * Angel of Jubilation: a life payment can't be used as a cost of casting a spell; nor can a caster who can't lose
     * life pay one (CR 119.8).
     */
    private void validateCanPayLifeForCost(GameData gameData, UUID playerId, Card card) {
        if (!gameQueryService.canPayLifeForCosts(gameData, playerId)) {
            throw new IllegalStateException("Players can't pay life to cast " + card.getName());
        }
    }

    /**
     * Angel of Jubilation: a creature sacrifice can't be used as a cost of casting a spell.
     */
    private void validateCanSacrificeCreatureForCost(GameData gameData, Card card) {
        if (!gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
            throw new IllegalStateException("Players can't sacrifice creatures to cast " + card.getName());
        }
    }

    /** Validates the optional casualty sacrifice when the caster chose to pay it. */
    public void validateCasualtyCost(GameData gameData, Player player, Card card,
                                     CasualtyCost cost, UUID sacrificePermanentId) {
        validateCasualtyCost(gameData, player, card, cost, sacrificePermanentId, null);
    }

    /** Validates an optional casualty sacrifice, including a power-equals-X casualty cost. */
    public void validateCasualtyCost(GameData gameData, Player player, Card card,
                                     CasualtyCost cost, UUID sacrificePermanentId,
                                     Integer announcedXValue) {
        if (cost == null || sacrificePermanentId == null) {
            return;
        }
        validateCanSacrificeCreatureForCost(gameData, card);
        int chosenXValue = announcedXValue != null ? announcedXValue : 0;
        String description = cost.powerAtLeastChosenX()
                ? "a creature with power " + chosenXValue + " or greater"
                : "a creature with power " + cost.minimumPower() + " or greater";
        validateSingleSacrificeCost(gameData, player, card, sacrificePermanentId,
                description,
                p -> cost.powerAtLeastChosenX()
                        ? gameQueryService.isCreature(gameData, p)
                                && gameQueryService.getEffectivePower(gameData, p) >= chosenXValue
                        : predicateEvaluationService.matchesPermanentPredicate(
                                gameData, p, cost.consumedPermanentFilter()));
    }

    /**
     * Validates a spell's "pay [amount] life" additional cast cost (Fumarole's 3, Fire Covenant's X) with the X
     * announced as it is cast (CR 107.3a, 601.2f). A player may pay life only while their life total is at least the
     * amount paid (CR 119.4); paying 0 life is no life payment.
     */
    public void validateSpellLifeCost(GameData gameData, Player player, Card card, PayLifeCost cost,
                                      int announcedX) {
        int amount = spellLifePayment(gameData, player.getId(), cost, announcedX);
        if (amount < 0) {
            throw new IllegalStateException("X cannot be negative for " + card.getName());
        }
        if (amount > 0) {
            validateCanPayLifeForCost(gameData, player.getId(), card);
        }
        if (gameData.getLife(player.getId()) < amount) {
            throw new IllegalStateException("Not enough life to pay " + amount + " life for " + card.getName());
        }
    }

    /**
     * The life a spell's "pay [amount] life" cost asks of its payer with the announced X, as the total cost is
     * determined (CR 107.3a, 601.2f; {@code AmountEvaluationService.evaluateCost}). Without an amount evaluator (the
     * compatibility constructor) only a fixed amount is read.
     */
    private int spellLifePayment(GameData gameData, UUID payerId, PayLifeCost cost, int announcedX) {
        AmountEvaluationService evaluator = amountEvaluationService == null
                ? null : amountEvaluationService.getIfAvailable();
        return evaluator == null ? cost.fixedAmount()
                : evaluator.evaluateCost(gameData, cost.amount(), payerId, null, announcedX);
    }

    /**
     * Builds the mana-symbol suffix paid for a mana escalate or entwine cost: the cost repeated once per payment
     * {@link #escalatePayments} owes. Empty when there is no mana escalate or entwine cost or nothing is owed.
     */
    public String escalateManaSuffix(Card card, EscalateCost cost, int modesChosen) {
        if (cost == null || cost.manaCost() == null) {
            return "";
        }
        return cost.manaCost().repeat(escalatePayments(card, cost, modesChosen));
    }

    /**
     * How many times an escalate or entwine cost is paid for {@code modesChosen} modes of {@code card}'s modal
     * choice (CR 702.120a: one payment per mode beyond the first; CR 702.42a: one payment for choosing all modes
     * instead of the number specified); none when no mode count is known. Rejects an entwine choice of more modes
     * than specified but fewer than all.
     */
    public int escalatePayments(Card card, EscalateCost cost, int modesChosen) {
        if (modesChosen < 1) {
            return 0;
        }
        ChooseOneEffect modal = card.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Escalate and entwine require a modal spell: " + card.getName()));
        if (cost.kind() == EscalateCost.Kind.ENTWINE && modesChosen > modal.choicesRequired()
                && modesChosen != modal.options().size()) {
            throw new IllegalStateException("Choose exactly " + modal.choicesRequired()
                    + " modes, or all modes when paying entwine for " + card.getName());
        }
        return cost.payments(modesChosen, modal.choicesRequired());
    }

    /** Builds the selected mode's additional mana-cost suffix for a tiered spell. */
    public String tieredManaSuffix(TieredManaCost cost, int modeIndex) {
        if (cost == null) {
            return "";
        }
        if (modeIndex < 0 || modeIndex >= cost.additionalManaCosts().size()) {
            throw new IllegalStateException("Invalid tiered mode index: " + modeIndex);
        }
        return cost.additionalManaCosts().get(modeIndex);
    }

    /** Validates the selected mode for a tiered spell's additional mana cost. */
    public void validateTieredManaCost(Card card, TieredManaCost cost, int modeIndex) {
        if (modeIndex < 0 || modeIndex >= cost.additionalManaCosts().size()) {
            throw new IllegalStateException("Invalid tiered mode for " + card.getName());
        }
    }

    /**
     * Builds the mana-symbol suffix paid for a {@link RepeatableAdditionalManaCost} — the caster's
     * chosen payments concatenated, so the normal mana path pays them as part of the spell's total
     * cost (CR 601.2f–h), exactly as escalate's suffix is paid. Rejects a payment that is not one
     * of the cost's declared options, and any payment at all on a spell without the cost.
     */
    public String repeatedAdditionalCostSuffix(Card card, RepeatableAdditionalManaCost cost, List<String> payments) {
        if (payments == null || payments.isEmpty()) {
            return "";
        }
        if (cost == null) {
            throw new IllegalStateException(card.getName() + " has no repeatable additional cost to pay");
        }
        int[] paymentCounts = new int[cost.paymentOptions().size()];
        for (String payment : payments) {
            int optionIndex = -1;
            int matchingOptionIndex = -1;
            for (int i = 0; i < cost.paymentOptions().size(); i++) {
                RepeatableAdditionalManaCost.PaymentOption option = cost.paymentOptions().get(i);
                if (option.manaCost().equals(payment)) {
                    matchingOptionIndex = i;
                    if (paymentCounts[i] < option.maxPayments()) {
                        optionIndex = i;
                        break;
                    }
                }
            }
            if (optionIndex < 0) {
                if (matchingOptionIndex >= 0
                        && cost.paymentOptions().get(matchingOptionIndex).maxPayments() != Integer.MAX_VALUE) {
                    throw new IllegalStateException("Additional cost payment " + payment
                            + " may be paid at most "
                            + cost.paymentOptions().get(matchingOptionIndex).maxPayments() + " time(s) for "
                            + card.getName());
                }
                throw new IllegalStateException("Invalid additional cost payment " + payment
                        + " for " + card.getName());
            }
            paymentCounts[optionIndex]++;
        }
        return String.join("", payments);
    }

    public boolean canPayForageCost(GameData gameData, UUID playerId, Card card,
                                              ForageCost cost) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        boolean hasFood = battlefield.stream().anyMatch(permanent ->
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, cost.consumedPermanentFilter()));
        long graveyardCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                .count();
        return hasFood || graveyardCards >= cost.consumedGraveyardCardCount();
    }

    public void validateForageCost(GameData gameData, Player player, Card card,
                                             ForageCost cost, CostSelection selection,
                                             int excludedGraveyardIndex) {
        List<Integer> graveyardIndices = selection.exileGraveyardCardIndices();
        boolean hasGraveyardSelection = graveyardIndices != null && !graveyardIndices.isEmpty();
        if (selection.sacrificePermanentId() != null && hasGraveyardSelection) {
            throw new IllegalStateException("Choose only one way to forage to cast " + card.getName());
        }
        if (selection.sacrificePermanentId() != null) {
            validateSingleSacrificeCost(gameData, player, card, selection.sacrificePermanentId(),
                    "a Food", permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, cost.consumedPermanentFilter()));
        } else if (hasGraveyardSelection) {
            validateExileNCardsFromGraveyardCost(gameData, player, card,
                    new ExileCardsFromGraveyardCost(cost.consumedGraveyardCardCount(), null),
                    graveyardIndices, excludedGraveyardIndex);
        } else {
            throw new IllegalStateException("Must forage to cast " + card.getName());
        }
    }

    /**
     * True when {@code pool} can pay the spell's mana cost with the mana alternative of its "[A] or [B]" additional
     * cost added, as one total cost (CR 601.2f).
     */
    public boolean canAffordManaAlternative(GameData gameData, UUID playerId, Card card, PayManaCost alternative,
                                            ManaPool pool) {
        return canAffordManaOption(gameData, playerId, card, alternative.manaCost(), pool);
    }

    private boolean canAffordManaOption(GameData gameData, UUID playerId, Card card, String optionManaCost) {
        return canAffordManaOption(gameData, playerId, card, optionManaCost,
                gameData.playerManaPools.get(playerId));
    }

    /**
     * The life-or-mana costs of one cast ({@link AnyOfCost#isLifeOrMana}): the spell's own ("pay 5 life or pay {2}")
     * and the ones a permanent adds ({@code PayLifeToReduceColoredCastCostEffect}: its life or the colored mana it would
     * have removed), each paid by its life when the cast announces its life side, else by its mana (CR 601.2b). Each
     * is a cost of its own, so a cast with two Defilers announces each one's life apart.
     *
     * @param units              the life-or-mana costs, in the order they were found
     * @param positions          each unit's position among the spell's additional costs
     *                           ({@link ExtractedCosts#extractedCosts}), the {@code part} of its sides' keys
     * @param baseManaCostWaived whether the spell's own mana cost isn't paid (an alternative cost of no mana), so the
     *                           mana alternatives are judged without it
     */
    public record LifeOrManaCost(List<AnyOfCost> units, List<Integer> positions, boolean baseManaCostWaived) {

        public LifeOrManaCost {
            units = List.copyOf(units);
            positions = List.copyOf(positions);
        }

        /** Whether {@code selection} announces the life side of the unit at {@code index}. */
        public boolean paysLife(CostSelection selection, int index) {
            Integer side = selection.announcedSides().get(positions.get(index));
            return side != null && units.get(index).alternatives().get(side) instanceof PayLifeCost;
        }

        /** Whether {@code selection} announces the life side of any unit. */
        public boolean paysLife(CostSelection selection) {
            for (int index = 0; index < units.size(); index++) {
                if (paysLife(selection, index)) {
                    return true;
                }
            }
            return false;
        }

        /** The life paid when every unit is paid with life. */
        public int lifeAmount() {
            return units.stream().mapToInt(AnyOfCost::lifeAlternative).sum();
        }

        /** The mana paid when every unit is paid with mana. */
        public String manaCost() {
            return units.stream().map(AnyOfCost::manaAlternative).collect(java.util.stream.Collectors.joining());
        }
    }

    /** The selected independent life payments and the mana owed for the remaining units. */
    public record LifeOrManaPayment(int lifeAmount, String manaCost) {}

    /**
     * The life and the mana {@code cost}'s units take as {@code selection} announces them (CR 601.2b): the life of each
     * unit whose life side it announces, the mana of every other unit, so a unit no payment announces a side of pays
     * its mana.
     *
     * @throws IllegalStateException when the life announced can't be paid (CR 119.4, 119.8) or the mana left can't be
     *                               paid with {@code pool} and the spell's mana cost (CR 601.2h)
     */
    public LifeOrManaPayment chooseLifeOrManaPayment(GameData gameData, UUID playerId, Card card,
            LifeOrManaCost cost, CostSelection selection, ManaPool pool) {
        int lifeAmount = 0;
        StringBuilder manaCost = new StringBuilder();
        for (int index = 0; index < cost.units().size(); index++) {
            AnyOfCost unit = cost.units().get(index);
            if (cost.paysLife(selection, index)) {
                lifeAmount += unit.lifeAlternative();
            } else {
                manaCost.append(unit.manaAlternative());
            }
        }
        if (cost.paysLife(selection)) {
            if (!gameQueryService.canPayLifeForCosts(gameData) || !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
                throw new IllegalStateException("Life cannot be paid for " + card.getName());
            }
            if (gameData.getLife(playerId) < lifeAmount) {
                throw new IllegalStateException("Not enough life to pay " + lifeAmount + " life for " + card.getName());
            }
        }
        if (!canAffordManaOption(gameData, playerId, card, manaCost.toString(), pool, cost.baseManaCostWaived())) {
            throw new IllegalStateException("Cannot pay the selected life or mana costs for " + card.getName());
        }
        return new LifeOrManaPayment(lifeAmount, manaCost.toString());
    }

    private boolean canAffordManaOption(GameData gameData, UUID playerId, Card card,
                                        String optionManaCost, ManaPool pool) {
        return canAffordManaOption(gameData, playerId, card, optionManaCost, pool, false);
    }

    private boolean canAffordManaOption(GameData gameData, UUID playerId, Card card,
                                        String optionManaCost, ManaPool pool, boolean baseManaCostWaived) {
        if (pool == null) {
            return false;
        }
        ManaCost ownManaCost = gameData.manaCostOf(card);
        ManaCost baseCost = !baseManaCostWaived && ownManaCost != null ? ownManaCost : new ManaCost("");
        for (var entry : gameData.playerBattlefields.entrySet()) {
            UUID sourceControllerId = entry.getKey();
            for (Permanent permanent : entry.getValue()) {
                if (!gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, PayLifeToReduceColoredCastCostEffect.class)) {
                    continue;
                }
                for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                    if (!(effect instanceof PayLifeToReduceColoredCastCostEffect payLifeEffect)
                            || !appliesToCaster(payLifeEffect.scope(), sourceControllerId, playerId)
                            || !predicateEvaluationService.matchesCardPredicate(
                                    card, payLifeEffect.spellFilter(), permanent.getCard().getId(),
                                    gameData, playerId)) {
                        continue;
                    }
                    baseCost = baseCost.reducedByColoredOnly(new ManaCost(payLifeEffect.reductionManaCost()));
                }
            }
        }
        ManaCost totalCost = baseCost.increasedBy(new ManaCost(optionManaCost));
        int genericAdjustment = castingCostService == null ? 0
                : castingCostService.getObject().getCastCostModifier(gameData, playerId, card);
        if (genericAdjustment < 0) {
            totalCost = totalCost.reducedBy(new ManaCost("{" + -genericAdjustment + "}"));
        } else if (genericAdjustment > 0) {
            totalCost = totalCost.increasedBy(new ManaCost("{" + genericAdjustment + "}"));
        }
        return totalCost.canPay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                new ManaPaidFor.Spell(card)), 0);
    }

    /**
     * Runs the single-sacrifice legality checks without mutating anything. Returns the permanent
     * that would be sacrificed. Also used for kicker sacrifice costs.
     */
    public Permanent validateSingleSacrificeCost(GameData gameData, Player player, Card sourceCard,
                                                 UUID sacrificePermanentId, String typeDescription,
                                                 Predicate<Permanent> typeCheck) {
        Permanent toSacrifice = validateSinglePermanentCost(gameData, player, sourceCard,
                sacrificePermanentId, typeDescription, typeCheck);
        if (!gameQueryService.canSacrificePermanentForCosts(gameData, toSacrifice)) {
            if (gameQueryService.isCreature(gameData, toSacrifice)
                    && !gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
                throw new IllegalStateException("Players can't sacrifice creatures to cast " + sourceCard.getName());
            }
            throw new IllegalStateException("Players can't sacrifice nonland permanents to cast " + sourceCard.getName());
        }
        rejectUnchoosable(gameData, toSacrifice);
        return toSacrifice;
    }

    /** Validates the common lookup, control, and type checks for a permanent cost. */
    public Permanent validateSinglePermanentCost(GameData gameData, Player player, Card sourceCard,
                                                 UUID permanentId, String typeDescription,
                                                 Predicate<Permanent> typeCheck) {
        if (permanentId == null) {
            throw new IllegalStateException("Must sacrifice " + typeDescription + " to cast " + sourceCard.getName());
        }
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice == null) {
            throw new IllegalStateException("Sacrifice target not found on battlefield");
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
        if (!player.getId().equals(controllerId)) {
            throw new IllegalStateException("Can only sacrifice permanents you control");
        }
        if (!typeCheck.test(toSacrifice)) {
            throw new IllegalStateException("Sacrifice target must be " + typeDescription);
        }
        return toSacrifice;
    }

    /**
     * Validates a spell's "as an additional cost to cast this spell, exile a [permanent] you control" cost (Necrotic
     * Fumes: "exile a creature you control") without mutating anything. Returns the permanent that would be exiled.
     */
    public Permanent validateExilePermanentCost(GameData gameData, Player player, Card card, ExilePermanentCost cost,
                                                UUID permanentId) {
        return validateSinglePermanentCost(gameData, player, card, permanentId, cost.description(),
                p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter())
                        && !gameQueryService.cantBeChosen(gameData, p));
    }

    /** Validates a graveyard casting cost that removes counters from controlled creatures. */
    public void validateRemoveCountersFromControlledCreaturesCost(
            GameData gameData, Player player, Card card,
            RemoveCountersFromControlledCreaturesCastingCost cost, List<UUID> permanentIds) {
        if (cost == null) {
            return;
        }
        if (cost.count() < 1) {
            throw new IllegalStateException("The counter cost must remove at least one counter");
        }
        List<UUID> ids = permanentIds != null ? permanentIds : List.of();
        if (ids.size() != cost.count()) {
            throw new IllegalStateException("Must remove exactly " + cost.count()
                    + " counters to cast " + card.getName());
        }

        HashMap<UUID, Integer> selectedCounts = new HashMap<>();
        for (UUID id : ids) {
            if (id == null) {
                throw new IllegalStateException("Invalid creature selected for the counter cost");
            }
            selectedCounts.merge(id, 1, Integer::sum);
        }
        for (var selected : selectedCounts.entrySet()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selected.getKey());
            if (permanent == null
                    || !player.getId().equals(gameQueryService.findPermanentController(gameData, selected.getKey()))
                    || !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Counters must be removed from creatures you control");
            }
            if (removableCostCounters(gameData, permanent, cost.counterType()) < selected.getValue()) {
                throw new IllegalStateException("Creature does not have enough counters to pay "
                        + card.getName() + "'s cost");
            }
        }
    }

    /** Validates a variable counter cost on a graveyard cast. */
    public void validateRemoveXCountersFromControlledPermanentsCost(
            GameData gameData, Player player, Card card,
            RemoveXCountersFromControlledPermanentsCastingCost cost, int xValue,
            List<UUID> permanentIds) {
        if (cost == null) {
            return;
        }
        if (xValue < 1) {
            throw new IllegalStateException("X must be greater than zero for " + card.getName()
                    + "'s counter cost");
        }
        List<UUID> ids = permanentIds != null ? permanentIds : List.of();
        if (ids.size() != xValue) {
            throw new IllegalStateException("Must remove exactly " + xValue
                    + " counters to cast " + card.getName());
        }

        HashMap<UUID, Integer> selectedCounts = new HashMap<>();
        for (UUID id : ids) {
            if (id == null) {
                throw new IllegalStateException("Invalid permanent selected for the counter cost");
            }
            selectedCounts.merge(id, 1, Integer::sum);
        }
        for (var selected : selectedCounts.entrySet()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selected.getKey());
            if (permanent == null
                    || !player.getId().equals(gameQueryService.findPermanentController(gameData, selected.getKey()))) {
                throw new IllegalStateException("Counters must be removed from permanents you control");
            }
            if (cost.permanentPredicate() != null
                    && !predicateEvaluationService.matchesPermanentPredicate(permanent, cost.permanentPredicate(),
                    FilterContext.of(gameData)
                            .withSourceControllerId(player.getId()))) {
                throw new IllegalStateException("Permanent does not match the counter cost restriction");
            }
            if (removableCostCounters(gameData, permanent, cost.counterType()) < selected.getValue()) {
                throw new IllegalStateException("Permanent does not have enough counters to pay "
                        + card.getName() + "'s cost");
            }
        }
    }

    /**
     * How many counters a spell-casting "remove counters" cost can take from {@code permanent}: of any kind for a null
     * {@code counterType}, -1/-1 and +1/+1 counters for {@link CounterType#ANY}, else of that kind. A stun counter an
     * opponent's Fear of Sleep Paralysis keeps on it never counts ({@link GameQueryService#removableCounterCount}):
     * the cost can't be paid with it (CR 118.3).
     */
    public int removableCostCounters(GameData gameData, Permanent permanent, CounterType counterType) {
        if (counterType == null) {
            return gameQueryService.removableCounterTotal(gameData, permanent);
        }
        if (counterType == CounterType.ANY) {
            return gameQueryService.removableCounterCount(gameData, permanent, CounterType.MINUS_ONE_MINUS_ONE)
                    + gameQueryService.removableCounterCount(gameData, permanent, CounterType.PLUS_ONE_PLUS_ONE);
        }
        return gameQueryService.removableCounterCount(gameData, permanent, counterType);
    }

    /**
     * Validates a multi-permanent sacrifice additional cast cost (Phyrexian Tribute's "sacrifice
     * two creatures") without mutating anything. Requires exactly {@code cost.count()} distinct
     * permanents the caster controls, each matching the cost's filter. Returns them in selection
     * order so payment cannot re-resolve a different set.
     */
    public List<Permanent> validateMultipleSacrificeCost(GameData gameData, Player player, Card card,
                                                         SacrificePermanentCost cost,
                                                         List<UUID> sacrificePermanentIds) {
        List<UUID> ids = sacrificePermanentIds != null ? sacrificePermanentIds : List.of();
        if (ids.size() != cost.count()) {
            throw new IllegalStateException("Must sacrifice " + cost.count()
                    + " permanents to cast " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate sacrifice targets for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = validateSingleSacrificeCost(gameData, player, card, id, "a matching permanent",
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()));
            if (gameQueryService.isCreature(gameData, permanent)) {
                validateCanSacrificeCreatureForCost(gameData, card);
            }
            chosen.add(permanent);
        }
        return chosen;
    }

    /** Validates a rounded-up fraction of matching permanents sacrificed as an additional cost. */
    public List<Permanent> validateSacrificeFractionRoundedUpCost(
            GameData gameData, Player player, Card card, SacrificePermanentCost cost,
            List<UUID> sacrificePermanentIds) {
        List<Permanent> matching = gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()))
                .toList();
        int required = cost.halfOf(matching.size());
        List<UUID> ids = sacrificePermanentIds != null ? sacrificePermanentIds : List.of();
        if (ids.size() != required) {
            throw new IllegalStateException("Must sacrifice " + required
                    + " permanents to cast " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate sacrifice targets for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = validateSingleSacrificeCost(gameData, player, card, id,
                    "a matching permanent",
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()));
            if (gameQueryService.isCreature(gameData, permanent)) {
                validateCanSacrificeCreatureForCost(gameData, card);
            }
            chosen.add(permanent);
        }
        return chosen;
    }

    /** Validates an exact-count permanent sacrifice cost using an arbitrary permanent predicate. */
    public List<Permanent> validateMultipleSacrificeCost(GameData gameData, Player player, Card card,
                                                         int count, String typeDescription,
                                                         Predicate<Permanent> typeCheck,
                                                         List<UUID> sacrificePermanentIds) {
        List<UUID> ids = sacrificePermanentIds != null ? sacrificePermanentIds : List.of();
        if (ids.size() != count) {
            throw new IllegalStateException("Must sacrifice " + typeDescription + " to cast " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate sacrifice targets for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            chosen.add(validateSingleSacrificeCost(gameData, player, card, id, typeDescription, typeCheck));
        }
        return chosen;
    }

    /**
     * Validates an escalate or entwine cost paid by sacrificing permanents, once per payment owed.
     */
    public List<Permanent> validateEscalateSacrificeCost(GameData gameData, Player player, Card card,
                                                         EscalateCost cost, int modesChosen,
                                                         List<UUID> sacrificePermanentIds) {
        int required = cost.permanentsPerPayment() * escalatePayments(card, cost, modesChosen);
        List<UUID> ids = sacrificePermanentIds != null ? sacrificePermanentIds : List.of();
        if (ids.size() != required) {
            throw new IllegalStateException("Must sacrifice " + required
                    + " permanents to " + cost.verb() + " " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate " + cost.verb() + " sacrifice targets for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = validateSingleSacrificeCost(gameData, player, card, id, "a matching permanent",
                    p -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, p, cost.consumedPermanentFilter()));
            if (gameQueryService.isCreature(gameData, permanent)) {
                validateCanSacrificeCreatureForCost(gameData, card);
            }
            chosen.add(permanent);
        }
        return chosen;
    }

    /** Validates an escalate or entwine cost paid by tapping permanents, once per payment owed. */
    public List<Permanent> validateEscalateTapCost(GameData gameData, Player player, Card card,
                                                    EscalateCost cost, int modesChosen,
                                                    List<UUID> tapPermanentIds) {
        int required = cost.permanentsPerPayment() * escalatePayments(card, cost, modesChosen);
        List<UUID> ids = tapPermanentIds != null ? tapPermanentIds : List.of();
        if (ids.size() != required) {
            throw new IllegalStateException("Must tap " + required + " permanents to " + cost.verb() + " "
                    + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate " + cost.verb() + " tap targets for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            chosen.add(validateSingleTapCost(gameData, player, card, cost.consumedPermanentFilter(), id));
        }
        return chosen;
    }

    /**
     * Validates the "sacrifice any number of permanents you control" additional cast cost (Devouring
     * Greed) without mutating anything. Any count is legal, including zero, but every chosen
     * permanent must be distinct, controlled by the caster, and match the cost's filter. Returns
     * them in selection order so payment cannot re-resolve a different set.
     */
    public List<Permanent> validateSacrificeAnyNumberOfPermanentsCost(GameData gameData, Player player, Card card,
                                                                      SacrificePermanentCost cost,
                                                                      List<UUID> sacrificePermanentIds) {
        List<UUID> ids = sacrificePermanentIds != null ? sacrificePermanentIds : List.of();
        if (ids.size() > cost.count()) {
            throw new IllegalStateException("Too many permanents chosen to sacrifice for " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen to sacrifice for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = validateSingleSacrificeCost(gameData, player, card, id, "a matching permanent",
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, cost.filter()));
            if (gameQueryService.isCreature(gameData, permanent)) {
                validateCanSacrificeCreatureForCost(gameData, card);
            }
            chosen.add(permanent);
        }
        return chosen;
    }

    /**
     * Validates the "tap any number of untapped permanents you control" additional cast cost (Burn
     * at the Stake) without mutating anything. Any count is legal, including zero, but every chosen
     * permanent must be distinct, controlled by the caster, untapped, and match the cost's filter.
     * Returns them in selection order so payment cannot re-resolve a different set.
     */
    public List<Permanent> validateTapAnyNumberOfPermanentsCost(GameData gameData, Player player, Card card,
                                                                TapAnyNumberOfPermanentsCost cost,
                                                                List<UUID> tapPermanentIds) {
        List<UUID> ids = tapPermanentIds != null ? tapPermanentIds : List.of();
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen to tap for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Permanent to tap not found on battlefield");
            }
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, id))) {
                throw new IllegalStateException("Can only tap permanents you control to cast " + card.getName());
            }
            if (permanent.isTapped()) {
                throw new IllegalStateException("Cannot tap an already tapped permanent to cast " + card.getName());
            }
            validateCanBecomeTapped(gameData, permanent, card);
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter())) {
                throw new IllegalStateException("Permanent does not match the tap cost of " + card.getName());
            }
            rejectUnchoosable(gameData, permanent);
            chosen.add(permanent);
        }
        return chosen;
    }

    /** Validates the creatures selected to reduce a spell's generic mana cost. */
    public List<Permanent> validateTapCreaturesForManaCost(GameData gameData, Player player, Card card,
                                                           List<UUID> tapPermanentIds) {
        return validateTapAnyNumberOfPermanentsCost(gameData, player, card,
                new TapAnyNumberOfPermanentsCost(new PermanentIsCreaturePredicate()), tapPermanentIds);
    }

    /** Validates a spell cost that taps untapped permanents the caster controls. */
    public List<Permanent> validateTapMultiplePermanentsCost(GameData gameData, Player player, Card card,
                                                             TapMultiplePermanentsCost cost,
                                                             List<UUID> tapPermanentIds) {
        return validateTapMultiplePermanentsCost(gameData, player, card, cost, tapPermanentIds, 0);
    }

    public List<Permanent> validateTapMultiplePermanentsCost(GameData gameData, Player player, Card card,
                                                             TapMultiplePermanentsCost cost,
                                                             List<UUID> tapPermanentIds,
                                                             int announcedXValue) {
        List<UUID> ids = tapPermanentIds != null ? tapPermanentIds : List.of();
        int requiredCount = fixedTapCount(cost, announcedXValue);
        if (ids.size() != requiredCount) {
            throw new IllegalStateException("Must tap " + requiredCount + " permanents to cast " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen to tap for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Permanent to tap not found on battlefield");
            }
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, id))) {
                throw new IllegalStateException("Can only tap permanents you control to cast " + card.getName());
            }
            if (permanent.isTapped()) {
                throw new IllegalStateException("Cannot tap an already tapped permanent to cast " + card.getName());
            }
            validateCanBecomeTapped(gameData, permanent, card);
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter())) {
                throw new IllegalStateException("Permanent does not match the tap cost of " + card.getName());
            }
            rejectUnchoosable(gameData, permanent);
            chosen.add(permanent);
        }
        return chosen;
    }

    /** Validates the creatures selected for an optional teamwork additional cast cost. */
    public List<Permanent> validateTeamworkCost(GameData gameData, Player player, Card card,
                                                 TeamworkCost cost, List<UUID> teamworkPermanentIds) {
        List<UUID> ids = teamworkPermanentIds != null ? teamworkPermanentIds : List.of();
        if (ids.isEmpty()) {
            return List.of();
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate creatures chosen for teamwork for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        int totalPower = 0;
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Creature to tap for teamwork not found on battlefield");
            }
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, id))) {
                throw new IllegalStateException("Can only tap creatures you control for teamwork on "
                        + card.getName());
            }
            if (permanent.isTapped()) {
                throw new IllegalStateException("Cannot tap an already tapped creature for teamwork on "
                        + card.getName());
            }
            validateCanBecomeTapped(gameData, permanent, card);
            if (!gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Teamwork can tap only creatures");
            }
            rejectUnchoosable(gameData, permanent);
            totalPower += gameQueryService.getEffectivePower(gameData, permanent);
            chosen.add(permanent);
        }
        if (totalPower < cost.requiredPower()) {
            throw new IllegalStateException("The creatures tapped for teamwork must have total power at least "
                    + cost.requiredPower() + " for " + card.getName());
        }
        return chosen;
    }

    /** Validates the selected artifacts and creatures paying a spell's Waterbend cost. */
    public List<Permanent> validateWaterbendCost(GameData gameData, Player player, Card card,
                                                  WaterbendCost cost, List<UUID> waterbendPermanentIds) {
        return validateWaterbendCost(gameData, player, card, cost, waterbendPermanentIds, 0);
    }

    /** Validates a Waterbend cost using the spell's announced X value when it scales with X. */
    public List<Permanent> validateWaterbendCost(GameData gameData, Player player, Card card,
                                                  WaterbendCost cost, List<UUID> waterbendPermanentIds,
                                                  int announcedXValue) {
        List<UUID> ids = waterbendPermanentIds != null ? waterbendPermanentIds : List.of();
        int amount = cost.effectiveAmount(announcedXValue);
        if (ids.size() > amount) {
            throw new IllegalStateException("Cannot tap more than " + amount
                    + " permanents for the waterbend cost of " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen for the waterbend cost of " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Permanent to tap for waterbend not found on battlefield");
            }
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, id))) {
                throw new IllegalStateException("Can only tap permanents you control for the waterbend cost of "
                        + card.getName());
            }
            if (permanent.isTapped()) {
                throw new IllegalStateException("Cannot tap an already tapped permanent for the waterbend cost of "
                        + card.getName());
            }
            validateCanBecomeTapped(gameData, permanent, card);
            if (!gameQueryService.isArtifact(gameData, permanent)
                    && !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Waterbend can tap only artifacts or creatures");
            }
            rejectUnchoosable(gameData, permanent);
            chosen.add(permanent);
        }
        return chosen;
    }

    private int fixedTapCount(TapMultiplePermanentsCost cost) {
        return fixedTapCount(cost, 0);
    }

    /**
     * The permanents {@code playerId} could each name to pay {@code cost}, one of a spell's additional costs that
     * takes permanents they control, as its validator would take them: those they may choose to sacrifice for a
     * sacrifice (CR 118.3), untapped ones that may become tapped for a tap, creatures that may get its counters for
     * a counter cost, and those matching its filter for a return or an exile; the creatures of the power it names
     * for casualty (CR 702.153a), untapped creatures for teamwork, untapped artifacts and creatures for a waterbend
     * (CR 701.67a), the permanents of a behold's subtype (CR 701.4a), and creatures for a cost that chooses one; none
     * can be chosen when an effect says it can't. Empty for any other cost.
     */
    public List<UUID> costPermanentCandidates(GameData gameData, UUID playerId, CostEffect cost) {
        Predicate<Permanent> fits = switch (cost) {
            case SacrificePermanentCost sacrifice -> permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, sacrifice.filter())
                    && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent);
            case TapMultiplePermanentsCost tap -> permanent -> tappable(gameData, permanent, tap.filter());
            case TapAnyNumberOfPermanentsCost tap -> permanent -> tappable(gameData, permanent, tap.filter());
            case TapCreaturesForManaCost tap -> permanent -> tappable(gameData, permanent,
                    tap.consumedPermanentFilter());
            case ReturnPermanentToHandCost returned -> permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, returned.filter())
                    && !gameQueryService.cantBeChosen(gameData, permanent);
            case ExilePermanentCost exile -> permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, exile.filter())
                    && !gameQueryService.cantBeChosen(gameData, permanent);
            case PutCounterOnControlledCreatureCost counters -> permanent -> isChoosableCreature(gameData, permanent)
                    && canReceiveCounters(gameData, permanent, counters.counterType());
            case CasualtyCost casualty -> permanent -> gameQueryService.canSacrificeCreaturesForCosts(gameData)
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                    casualty.consumedPermanentFilter())
                    && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent);
            case TeamworkCost teamwork -> permanent -> tappable(gameData, permanent,
                    teamwork.consumedPermanentFilter());
            case WaterbendCost ignored -> permanent -> !permanent.isTapped()
                    && !permanent.isTapRestrictedUnlessAttacking()
                    && (gameQueryService.isArtifact(gameData, permanent)
                    || gameQueryService.isCreature(gameData, permanent))
                    && !gameQueryService.cantBeChosen(gameData, permanent);
            case BeholdCost behold when !behold.chosenCreatureType() -> permanent -> predicateEvaluationService
                    .matchesPermanentPredicate(gameData, permanent, new PermanentHasSubtypePredicate(behold.subtype()))
                    && !gameQueryService.cantBeChosen(gameData, permanent);
            case ChooseCreatureOrRevealCreatureCardCost ignored -> permanent -> isChoosableCreature(gameData,
                    permanent);
            case ChooseCreatureOrWarpedCardCost ignored -> permanent -> isChoosableCreature(gameData, permanent);
            default -> null;
        };
        if (fits == null) {
            return List.of();
        }
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream().filter(fits)
                .map(Permanent::getId).toList();
    }

    /**
     * The objects {@code playerId} could behold for a behold of creatures of {@code subtype} (CR 701.4a), the quality
     * of an optional "choose a creature type and behold two creatures of that type" cost: the creatures of that type
     * they control that can be chosen, and then the creature cards of that type in their hand, without the card cast,
     * {@code castCardId}.
     */
    public List<UUID> creatureBeholdCandidates(GameData gameData, UUID playerId, UUID castCardId,
                                               CardSubtype subtype) {
        List<UUID> candidates = new ArrayList<>(gameData.playerBattlefields.getOrDefault(playerId, List.of())
                .stream().filter(permanent -> isChoosableCreature(gameData, permanent)
                        && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                        new PermanentHasSubtypePredicate(subtype)))
                .map(Permanent::getId).toList());
        gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(castCardId) && card.hasType(CardType.CREATURE)
                        && predicateEvaluationService.matchesCardPredicate(card, new CardSubtypePredicate(subtype),
                        card.getId(), gameData))
                .map(Card::getId).forEach(candidates::add);
        return candidates;
    }

    /**
     * The cards in exile {@code playerId} could choose for {@code cost}, a spell's additional cost that chooses a card
     * in exile: a warped creature card they own, face up, for "choose a creature you control or a warped creature
     * card you own in exile", or a card an opponent owns for "put a card an opponent owns from exile into that
     * player's graveyard". Empty for any other cost.
     */
    public List<UUID> costExiledCardCandidates(GameData gameData, UUID playerId, CostEffect cost) {
        return switch (cost) {
            case ChooseCreatureOrWarpedCardCost ignored -> gameData.exiledCards.stream()
                    .filter(entry -> playerId.equals(entry.ownerId()) && !entry.faceDown()
                            && entry.card().hasType(CardType.CREATURE)
                            && gameData.isWarpedExileStay(entry.card().getId()))
                    .map(entry -> entry.card().getId()).toList();
            case PutOpponentOwnedExiledCardIntoGraveyardCost ignored -> gameData.exiledCards.stream()
                    .filter(entry -> gameData.playerIds.contains(entry.ownerId())
                            && !playerId.equals(entry.ownerId()))
                    .map(entry -> entry.card().getId()).toList();
            default -> List.of();
        };
    }

    /**
     * The cards {@code playerId} could each name to pay {@code cost}, one of a spell's additional costs that takes cards
     * of their graveyard or hand, without the card cast, {@code castCardId}, which is out of its zone as the cast pays
     * (CR 601.2a): the graveyard cards of an exile's type and filter, or that may be collected as evidence
     * (CR 701.59a), every graveyard card for a forage (CR 701.61a), the hand cards a discard's or a hand exile's
     * filter matches, the hand cards of a behold's subtype (CR 701.4a), and the creature cards a cost may reveal
     * instead of choosing a creature. Empty for any other cost.
     */
    public List<Card> costCardCandidates(GameData gameData, UUID playerId, UUID castCardId, CostEffect cost) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        Predicate<Card> notCast = card -> !card.getId().equals(castCardId);
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile -> graveyard.stream().filter(notCast)
                    .filter(card -> (exile.requiredType() == null || card.hasType(exile.requiredType()))
                            && (exile.predicate() == null || predicateEvaluationService.matchesCardPredicate(card,
                            exile.predicate(), null, gameData))).toList();
            case CollectEvidenceCost evidence -> graveyard.stream().filter(notCast)
                    .filter(card -> matchesCollectEvidenceCard(gameData, card, evidence)).toList();
            case ForageCost ignored -> graveyard.stream().filter(notCast).toList();
            case DiscardCardTypeCost discard -> handMatching(gameData, hand, notCast, discard.predicate());
            case DiscardXCardsCost discard -> handMatching(gameData, hand, notCast, discard.predicate());
            case ExileCardFromHandCost exile -> handMatching(gameData, hand, notCast, exile.predicate());
            case BeholdCost behold when !behold.chosenCreatureType() -> hand.stream().filter(notCast)
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(card,
                            new CardSubtypePredicate(behold.subtype()), card.getId(), gameData)).toList();
            case ChooseCreatureOrRevealCreatureCardCost ignored -> hand.stream().filter(notCast)
                    .filter(card -> card.hasType(CardType.CREATURE)).toList();
            default -> List.of();
        };
    }

    private List<Card> handMatching(GameData gameData, List<Card> hand, Predicate<Card> notCast,
                                    CardPredicate predicate) {
        return hand.stream().filter(notCast).filter(card -> predicate == null
                || predicateEvaluationService.matchesCardPredicate(card, predicate, card.getId(), gameData)).toList();
    }

    /**
     * Whether {@code permanent} could be tapped to pay a spell's tap cost of {@code filter}: untapped, matching, able to
     * become tapped for it and choosable ({@link #validateTapMultiplePermanentsCost}).
     */
    private boolean tappable(GameData gameData, Permanent permanent, PermanentPredicate filter) {
        return !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)
                && !gameQueryService.cantBeChosen(gameData, permanent);
    }

    private int fixedTapCount(TapMultiplePermanentsCost cost, int announcedXValue) {
        if (cost.count() instanceof Fixed fixed) {
            return fixed.value();
        }
        if (cost.count() instanceof com.github.laxika.magicalvibes.model.amount.XValue) {
            return announcedXValue;
        }
        throw new IllegalStateException("Spell tap costs must use a fixed count or X");
    }

    /**
     * Validates a single "tap an untapped permanent you control" cost (the non-mana splice cost of
     * Hundred-Talon Strike) without mutating anything. The permanent must exist, be controlled by
     * the caster, be untapped, and match {@code filter}. Tapping as a cost is not a {@code {T}}
     * activation cost, so summoning sickness does not matter (CR 302.6 applies to {@code {T}} in
     * activation costs only).
     */
    public Permanent validateSingleTapCost(GameData gameData, Player player, Card card,
                                           PermanentPredicate filter, UUID tapPermanentId) {
        if (tapPermanentId == null) {
            throw new IllegalStateException("A permanent must be chosen to tap for " + card.getName());
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, tapPermanentId);
        if (permanent == null) {
            throw new IllegalStateException("Permanent to tap not found on battlefield");
        }
        if (!player.getId().equals(gameQueryService.findPermanentController(gameData, tapPermanentId))) {
            throw new IllegalStateException("Can only tap permanents you control to cast " + card.getName());
        }
        if (permanent.isTapped()) {
            throw new IllegalStateException("Cannot tap an already tapped permanent to cast " + card.getName());
        }
        validateCanBecomeTapped(gameData, permanent, card);
        if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)) {
            throw new IllegalStateException("Permanent does not match the tap cost of " + card.getName());
        }
        rejectUnchoosable(gameData, permanent);
        return permanent;
    }

    private void validateCanBecomeTapped(GameData gameData, Permanent permanent, Card card) {
        if (permanent.isTapRestrictedUnlessAttacking()) {
            throw new GameActionException(GameText.builder().text("Cannot tap ")
                    .ref(FaceDownVisibility.ref(gameData, permanent))
                    .text(" for " + card.getName() + " unless it is attacking").build());
        }
    }

    /**
     * Validates the "return any number of permanents you control to their owner's hand" additional
     * cast cost (Infernal Harvest) without mutating anything. Any count is legal, including zero,
     * but every chosen permanent must be distinct, controlled by the caster, and match the cost's
     * filter. Returns them in selection order so payment cannot re-resolve a different set.
     */
    public List<Permanent> validateReturnAnyNumberOfPermanentsToHandCost(GameData gameData, Player player, Card card,
                                                                         ReturnPermanentToHandCost cost,
                                                                         List<UUID> returnPermanentIds) {
        List<UUID> ids = returnPermanentIds != null ? returnPermanentIds : List.of();
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen to return for " + card.getName());
        }
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Permanent to return not found on battlefield");
            }
            if (!player.getId().equals(gameQueryService.findPermanentController(gameData, id))) {
                throw new IllegalStateException("Can only return permanents you control to cast " + card.getName());
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter())) {
                throw new IllegalStateException("Permanent does not match the return cost of " + card.getName());
            }
            rejectUnchoosable(gameData, permanent);
            chosen.add(permanent);
        }
        return chosen;
    }

    /**
     * Validates the "return a permanent you control to its owner's hand" additional cast cost
     * without mutating anything.
     */
    public Permanent validateReturnPermanentToHandCost(GameData gameData, Player player, Card card,
                                                       ReturnPermanentToHandCost cost, UUID returnPermanentId) {
        if (cost.multiple()) {
            throw new IllegalStateException("A spell's return cost returns one permanent: " + card.getName());
        }
        if (returnPermanentId == null) {
            throw new IllegalStateException("Must return a permanent you control to cast " + card.getName());
        }
        Permanent toReturn = gameQueryService.findPermanentById(gameData, returnPermanentId);
        if (toReturn == null) {
            throw new IllegalStateException("Return target not found on battlefield");
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, returnPermanentId);
        if (!player.getId().equals(controllerId)) {
            throw new IllegalStateException("Can only return permanents you control");
        }
        if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toReturn, cost.filter())) {
            throw new IllegalStateException("Return target does not match the return cost");
        }
        rejectUnchoosable(gameData, toReturn);
        return toReturn;
    }

    /**
     * Validates the "put a counter on a creature you control" cost (e.g. Scarscale Ritual)
     * without mutating anything. Returns the creature that would receive the counter.
     */
    public Permanent validatePutCounterOnControlledCreatureCost(GameData gameData, Player player, Card card,
                                                                PutCounterOnControlledCreatureCost cost, UUID creatureId) {
        return validateControlledCreatureForCounterCost(gameData, player, card, creatureId, cost.counterType());
    }

    private Permanent validateControlledCreatureForCounterCost(GameData gameData, Player player, Card card,
                                                               UUID creatureId, CounterType counterType) {
        if (creatureId == null) {
            throw new IllegalStateException("Must put a counter on a creature you control to cast " + card.getName());
        }
        Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
        if (creature == null) {
            throw new IllegalStateException("Counter target not found on battlefield");
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, creatureId);
        if (!player.getId().equals(controllerId)) {
            throw new IllegalStateException("Can only put a counter on a creature you control");
        }
        if (!gameQueryService.isCreature(gameData, creature)) {
            throw new IllegalStateException("Counter target must be a creature");
        }
        if (!canReceiveCounters(gameData, creature, counterType)) {
            throw new IllegalStateException("Creature cannot have " + counterType + " counters put on it to cast "
                    + card.getName());
        }
        rejectUnchoosable(gameData, creature);
        return creature;
    }

    /** Refuses a permanent chosen to pay a cost that {@link GameQueryService#cantBeChosen can't be chosen}. */
    private void rejectUnchoosable(GameData gameData, Permanent permanent) {
        if (gameQueryService.cantBeChosen(gameData, permanent)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, permanent), " can't be chosen"));
        }
    }

    /** Whether {@code permanent} is a creature a player can choose to put counters on to pay a cost. */
    private boolean isChoosableCreature(GameData gameData, Permanent permanent) {
        return gameQueryService.isCreature(gameData, permanent) && !gameQueryService.cantBeChosen(gameData, permanent);
    }

    private boolean canReceiveCounters(GameData gameData, Permanent creature, CounterType counterType) {
        return !gameQueryService.cantHaveCounters(gameData, creature)
                && (counterType != CounterType.PLUS_ONE_PLUS_ONE
                || !gameQueryService.cantHavePlusOnePlusOneCounters(gameData, creature))
                && (counterType != CounterType.MINUS_ONE_MINUS_ONE
                || !gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, creature));
    }

    /** Validates the selected opponent-owned exiled card without mutating anything. */
    public ExiledCardEntry validatePutOpponentOwnedExiledCardIntoGraveyardCost(
            GameData gameData, Player player, Card card, UUID exiledCardId) {
        if (exiledCardId == null) {
            throw new IllegalStateException("Must put a card an opponent owns from exile into its owner's graveyard to cast "
                    + card.getName());
        }
        ExiledCardEntry exiledCard = gameData.findExiledCard(exiledCardId);
        if (exiledCard == null || !gameData.playerIds.contains(exiledCard.ownerId())
                || player.getId().equals(exiledCard.ownerId())) {
            throw new IllegalStateException("Must put a card an opponent owns from exile into its owner's graveyard to cast "
                    + card.getName());
        }
        return exiledCard;
    }

    /** Validates the "exile X cards from your graveyard" cost without mutating anything. */
    public void validateExileXCardsFromGraveyardCost(GameData gameData, Player player, Card card,
                                                     ExileCardsFromGraveyardCost cost, List<Integer> exileGraveyardCardIndices) {
        validateExileXCardsFromGraveyardCost(gameData, player, card, cost, exileGraveyardCardIndices, null);
    }

    private void validateExileXCardsFromGraveyardCost(GameData gameData, Player player, Card card,
                                                      ExileCardsFromGraveyardCost cost,
                                                      List<Integer> selectedIndices,
                                                      Integer announcedXValue) {
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        // A cast naming no card for the cost exiles none: X is then 0, a legal payment
        List<Integer> exileGraveyardCardIndices = selectedIndices == null ? List.of() : selectedIndices;
        if (announcedXValue != null && gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX()
                && exileGraveyardCardIndices.size() != announcedXValue) {
            throw new IllegalStateException("Must exile exactly " + announcedXValue
                    + " cards from your graveyard to cast " + card.getName());
        }
        if (graveyard == null && !exileGraveyardCardIndices.isEmpty()) {
            throw new IllegalStateException("No cards in graveyard to exile");
        }
        if (exileGraveyardCardIndices.stream().distinct().count() != exileGraveyardCardIndices.size()) {
            throw new IllegalStateException("Duplicate graveyard card indices");
        }
        for (int idx : exileGraveyardCardIndices) {
            if (idx < 0 || idx >= graveyard.size()) {
                throw new IllegalStateException("Invalid graveyard card index: " + idx);
            }
            if (cost.requiredType() != null && !graveyard.get(idx).hasType(cost.requiredType())) {
                throw new IllegalStateException("Must exile " + cost.requiredType().name().toLowerCase()
                        + " cards from your graveyard to cast " + card.getName());
            }
        }
    }

    /** Validates the selected cards for a collect-evidence additional cast cost. */
    public void validateCollectEvidenceCost(GameData gameData, Player player, Card card,
                                            CollectEvidenceCost cost,
                                            List<Integer> exileGraveyardCardIndices) {
        validateCollectEvidenceCost(gameData, player, card, cost, exileGraveyardCardIndices,
                cost.minimumManaValue());
    }

    /** Validates evidence against a threshold already fixed during spell announcement. */
    public void validateCollectEvidenceCost(GameData gameData, Player player, Card card,
                                            CollectEvidenceCost cost,
                                            List<Integer> exileGraveyardCardIndices,
                                            int minimumManaValue) {
        List<Integer> indices = exileGraveyardCardIndices == null
                ? List.of() : exileGraveyardCardIndices;
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate graveyard card indices for " + card.getName());
        }
        int totalManaValue = 0;
        for (int idx : indices) {
            if (idx < 0 || idx >= graveyard.size()) {
                throw new IllegalStateException("Invalid graveyard card index: " + idx);
            }
            Card selected = graveyard.get(idx);
            if (!matchesCollectEvidenceCard(gameData, selected, cost)) {
                throw new IllegalStateException("Selected card cannot be used to collect evidence for "
                        + card.getName());
            }
            totalManaValue += collectEvidenceValue(gameData, selected, cost);
        }
        if (totalManaValue < minimumManaValue) {
            throw new IllegalStateException("Must collect evidence " + minimumManaValue
                    + " to cast " + card.getName());
        }
    }

    private boolean matchesCollectEvidenceCard(GameData gameData, Card card, CollectEvidenceCost cost) {
        return cost.cardFilter() == null
                || predicateEvaluationService.matchesCardPredicate(card, cost.cardFilter(), null, gameData);
    }

    private int collectEvidenceValue(GameData gameData, Card card, CollectEvidenceCost cost) {
        if (cost.manaSymbolColor() == null) {
            return gameData.manaValueOf(card);
        }
        ManaCost manaCost = gameData.manaCostOf(card);
        return manaCost == null ? 0 : manaCost.countColorSymbols(cost.manaSymbolColor());
    }

    public int resolveCollectEvidenceMinimumManaValue(GameData gameData, CollectEvidenceCost cost,
                                                      UUID targetId, List<UUID> targetIds) {
        if (cost == null) {
            return 0;
        }
        if (!cost.usesTargetManaValue()) {
            return cost.minimumManaValue();
        }
        List<UUID> allTargetIds = new ArrayList<>();
        if (targetIds != null) {
            allTargetIds.addAll(targetIds);
        }
        if (targetId != null) {
            allTargetIds.add(targetId);
        }
        return allTargetIds.stream()
                .distinct()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p))
                .sum();
    }

    private int requireResolvedCollectEvidenceMinimum(Integer resolvedMinimum, Card card) {
        if (resolvedMinimum == null) {
            throw new IllegalStateException("Target-based evidence threshold was not resolved for " + card.getName());
        }
        return resolvedMinimum;
    }

    /**
     * Validates the "exile exactly N cards from your graveyard" cost without mutating anything.
     * {@code excludedGraveyardIndex} handles graveyard casts (e.g. Skaab Ruinator): the spell
     * itself still sits in the caster's graveyard at validation time but will have been removed
     * by payment time, so the caller's post-removal indices are shifted past it — pass the
     * spell's own graveyard index, or a negative value when the spell is not in this graveyard.
     */
    public void validateExileNCardsFromGraveyardCost(GameData gameData, Player player, Card card,
                                                     ExileCardsFromGraveyardCost cost, List<Integer> exileGraveyardCardIndices,
                                                     int excludedGraveyardIndex) {
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        int effectiveSize = graveyard == null ? 0 : graveyard.size() - (excludedGraveyardIndex >= 0 ? 1 : 0);
        if (exileGraveyardCardIndices == null || exileGraveyardCardIndices.size() != cost.count()) {
            throw new IllegalStateException("Must exile exactly " + cost.count() + " "
                    + (cost.requiredType() != null ? cost.requiredType().name().toLowerCase() + " " : "")
                    + "cards from your graveyard to cast " + card.getName());
        }
        if (graveyard == null || effectiveSize < cost.count()) {
            throw new IllegalStateException("Not enough cards in graveyard to exile");
        }
        if (exileGraveyardCardIndices.stream().distinct().count() != exileGraveyardCardIndices.size()) {
            throw new IllegalStateException("Duplicate graveyard card indices");
        }
        for (int idx : exileGraveyardCardIndices) {
            if (idx < 0 || idx >= effectiveSize) {
                throw new IllegalStateException("Invalid graveyard card index: " + idx);
            }
            int actualIdx = excludedGraveyardIndex >= 0 && idx >= excludedGraveyardIndex ? idx + 1 : idx;
            Card selected = graveyard.get(actualIdx);
            if ((cost.requiredType() != null && !selected.hasType(cost.requiredType()))
                    || (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(selected, cost.predicate(), null, gameData))) {
                String typeName = cost.requiredType() != null
                        ? cost.requiredType().name().toLowerCase()
                        : "matching";
                throw new IllegalStateException("Must exile a " + typeName + " card from your graveyard");
            }
        }
    }

    /**
     * Validates a repeatable graveyard-exile payment such as Squad. The request carries one
     * flattened list of indices, so the individual payment groups are validated as one exact
     * total; uniqueness makes the grouping immaterial.
     */
    public void validateRepeatableGraveyardExileCost(
            GameData gameData, Player player, Card card, RepeatableAdditionalManaCost repeatableCost,
            List<String> repeatedAdditionalCosts, List<Integer> exileGraveyardCardIndices) {
        if (repeatableCost == null || repeatableCost.repeatedGraveyardCardCount() == 0
                || repeatedAdditionalCosts == null || repeatedAdditionalCosts.isEmpty()) {
            return;
        }
        ExileCardsFromGraveyardCost expandedCost = new ExileCardsFromGraveyardCost(
                Math.multiplyExact(repeatableCost.repeatedGraveyardCardCount(), repeatedAdditionalCosts.size()), null);
        validateExileNCardsFromGraveyardCost(
                gameData, player, card, expandedCost, exileGraveyardCardIndices, -1);
    }

    /** Validates the hand cards discarded once per selected repeatable additional payment. */
    public void validateRepeatableHandDiscardCost(
            GameData gameData, Player player, Card card, RepeatableAdditionalManaCost repeatableCost,
            List<String> repeatedAdditionalCosts, List<Integer> discardHandCardIndices,
            int spellCardIndex) {
        if (repeatableCost == null || repeatableCost.repeatedHandCardCount() == 0) {
            return;
        }
        int paymentCount = repeatedAdditionalCosts == null ? 0 : repeatedAdditionalCosts.size();
        int discardCount = Math.multiplyExact(repeatableCost.repeatedHandCardCount(), paymentCount);
        if (discardCount == 0) {
            if (discardHandCardIndices != null && !discardHandCardIndices.isEmpty()) {
                throw new IllegalStateException("No repeatable additional payment was made for "
                        + card.getName());
            }
            return;
        }
        validateDiscardCardsCost(gameData, player, card, new DiscardCardTypeCost(null, null, discardCount),
                discardHandCardIndices, spellCardIndex);
    }

    /** Validates the selected cards for a delve cost; the spell's generic mana limit is supplied by the cast path. */
    public void validateDelveCost(GameData gameData, Player player, Card card, DelveCost cost,
                                  List<Integer> exileGraveyardCardIndices) {
        List<Integer> indices = exileGraveyardCardIndices != null ? exileGraveyardCardIndices : List.of();
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate graveyard card indices for " + card.getName());
        }
        for (int idx : indices) {
            if (idx < 0 || idx >= graveyard.size()) {
                throw new IllegalStateException("Invalid graveyard card index: " + idx);
            }
        }
    }

    /** Validates delve after the cast path determines how much generic mana the spell needs. */
    public void validateDelveCost(GameData gameData, Player player, Card card, DelveCost cost,
                                  List<Integer> exileGraveyardCardIndices, int maximumReduction) {
        validateDelveCost(gameData, player, card, cost, exileGraveyardCardIndices);
        int selectedCount = exileGraveyardCardIndices == null ? 0 : exileGraveyardCardIndices.size();
        if (selectedCount > maximumReduction) {
            throw new IllegalStateException("Cannot exile more cards for delve than the spell's generic cost");
        }
    }

    /** Returns the number of graveyard cards selected for delve. */
    public int delveReduction(ExtractedCosts costs, List<Integer> exileGraveyardCardIndices) {
        if (costs.delveCost() == null || exileGraveyardCardIndices == null) {
            return 0;
        }
        return exileGraveyardCardIndices.size();
    }

    /**
     * Validates the "discard a card" cost (e.g. Seize the Spoils) without mutating anything.
     * {@code cost} must be non-null. Returns the index into the current hand (spell already
     * removed) of the card that would be discarded.
     */
    public int validateDiscardCost(GameData gameData, Player player, Card card, DiscardCardTypeCost cost,
                                   Integer discardHandCardIndex, int spellCardIndex) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        String label = cost.label() != null ? cost.label() + " card" : "a card";
        if (discardHandCardIndex == null || discardHandCardIndex == spellCardIndex || hand == null) {
            throw new IllegalStateException("Must discard " + label + " to cast " + card.getName());
        }
        // The spell has already been removed from hand at spellCardIndex, so shift indices past it down.
        int effectiveIndex = spellCardIndex >= 0 && discardHandCardIndex > spellCardIndex
                ? discardHandCardIndex - 1 : discardHandCardIndex;
        if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
            throw new IllegalStateException("Must discard " + label + " to cast " + card.getName());
        }
        Card toDiscard = hand.get(effectiveIndex);
        if (cost.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(toDiscard, cost.predicate(), toDiscard.getId(), gameData)) {
            throw new IllegalStateException("Discarded card must be " + label);
        }
        return effectiveIndex;
    }

    /** Validates the revealed hand card for an additional cast cost without moving it. */
    public int validateRevealCardCost(GameData gameData, Player player, Card card,
                                      RevealCardFromHandCost cost, Integer handCardIndex,
                                      int spellCardIndex) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        String label = cost.label() != null ? cost.label() + " card" : "a card";
        if (cost.optional() && handCardIndex == null) {
            return -1;
        }
        if (handCardIndex == null || handCardIndex == spellCardIndex || hand == null) {
            throw new IllegalStateException("Must reveal " + label + " to cast " + card.getName());
        }
        int effectiveIndex = spellCardIndex >= 0 && handCardIndex > spellCardIndex
                ? handCardIndex - 1 : handCardIndex;
        if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
            throw new IllegalStateException("Must reveal " + label + " to cast " + card.getName());
        }
        Card toReveal = hand.get(effectiveIndex);
        if (toReveal.getId().equals(card.getId())
                || (cost.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(toReveal, cost.predicate(), toReveal.getId(), gameData))) {
            throw new IllegalStateException("Revealed card must be " + label);
        }
        return effectiveIndex;
    }

    /** The object chosen for a creature-or-revealed-card additional cast cost. */
    public record CreatureOrRevealedCardChoice(UUID permanentId, Card card) {
    }

    /** Validates and returns the object chosen for a creature-or-revealed-card cast cost. */
    public CreatureOrRevealedCardChoice validateChooseCreatureOrRevealCreatureCardCost(
            GameData gameData, Player player, Card card, CostSelection selection) {
        UUID permanentId = selection.beholdPermanentId();
        List<UUID> permanentIds = selection.beholdPermanentIds() == null
                ? List.of() : selection.beholdPermanentIds();
        if (permanentId != null && !permanentIds.isEmpty()) {
            throw new IllegalStateException("Choose only one creature to cast " + card.getName());
        }
        if (permanentId == null && permanentIds.size() > 1) {
            throw new IllegalStateException("Choose only one creature to cast " + card.getName());
        }
        if (permanentId == null && permanentIds.size() == 1) {
            permanentId = permanentIds.getFirst();
        }

        Integer handCardIndex = selection.beholdHandCardIndex();
        List<Integer> handCardIndices = selection.beholdHandCardIndices() == null
                ? List.of() : selection.beholdHandCardIndices();
        if (handCardIndex != null && !handCardIndices.isEmpty()) {
            throw new IllegalStateException("Choose only one creature to cast " + card.getName());
        }
        if (handCardIndex == null && handCardIndices.size() > 1) {
            throw new IllegalStateException("Choose only one creature card to cast " + card.getName());
        }
        if (handCardIndex == null && handCardIndices.size() == 1) {
            handCardIndex = handCardIndices.getFirst();
        }

        if ((permanentId == null) == (handCardIndex == null)) {
            throw new IllegalStateException("Must choose a creature or reveal a creature card to cast "
                    + card.getName());
        }
        if (permanentId != null) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, permanentId);
            if (chosen == null
                    || !player.getId().equals(gameQueryService.findPermanentController(gameData, permanentId))
                    || !gameQueryService.isCreature(gameData, chosen)) {
                throw new IllegalStateException("Must choose a creature you control to cast " + card.getName());
            }
            rejectUnchoosable(gameData, chosen);
            return new CreatureOrRevealedCardChoice(permanentId, chosen.getCard());
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        if (hand == null || handCardIndex == selection.spellCardIndex()) {
            throw new IllegalStateException("Must reveal a creature card to cast " + card.getName());
        }
        int effectiveIndex = selection.spellCardIndex() >= 0 && handCardIndex > selection.spellCardIndex()
                ? handCardIndex - 1 : handCardIndex;
        if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
            throw new IllegalStateException("Must reveal a creature card to cast " + card.getName());
        }
        Card toReveal = hand.get(effectiveIndex);
        if (toReveal.getId().equals(card.getId()) || !toReveal.hasType(CardType.CREATURE)) {
            throw new IllegalStateException("Revealed card must be a creature to cast " + card.getName());
        }
        return new CreatureOrRevealedCardChoice(null, toReveal);
    }

    /** Validates a fixed-count discard additional cast cost without mutating anything. */
    public List<Integer> validateDiscardCardsCost(GameData gameData, Player player, Card card,
                                                   DiscardCardTypeCost cost,
                                                   List<Integer> discardHandCardIndices,
                                                   int spellCardIndex) {
        List<Integer> indices = discardHandCardIndices != null ? discardHandCardIndices : List.of();
        String label = cost.label() != null ? cost.label() + " card" : "card";
        if (indices.size() != cost.count()) {
            throw new IllegalStateException("Must discard " + cost.count() + " " + label
                    + (cost.count() == 1 ? "" : "s") + " to cast " + card.getName());
        }
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate discard indices for " + card.getName());
        }
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (hand == null) {
            throw new IllegalStateException("Must discard " + cost.count() + " " + label
                    + (cost.count() == 1 ? "" : "s") + " to cast " + card.getName());
        }
        List<Integer> effectiveIndices = new ArrayList<>();
        for (int discardHandCardIndex : indices) {
            if (discardHandCardIndex == spellCardIndex) {
                throw new IllegalStateException("Cannot discard the spell itself to pay for " + card.getName());
            }
            int effectiveIndex = spellCardIndex >= 0 && discardHandCardIndex > spellCardIndex
                    ? discardHandCardIndex - 1 : discardHandCardIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Must discard " + cost.count() + " " + label
                        + (cost.count() == 1 ? "" : "s") + " to cast " + card.getName());
            }
            Card toDiscard = hand.get(effectiveIndex);
            if (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(toDiscard, cost.predicate(), toDiscard.getId(), gameData)) {
                throw new IllegalStateException("Discarded cards must be " + label);
            }
            effectiveIndices.add(effectiveIndex);
        }
        return effectiveIndices;
    }

    /** Validates the optional hand-card exile cost without mutating the hand. */
    public List<Integer> validateExileAnyNumberOfCardsFromHandCost(
            GameData gameData, Player player, Card card, ExileCardFromHandCost cost,
            List<Integer> exileHandCardIndices, int spellCardIndex) {
        List<Integer> indices = exileHandCardIndices != null ? exileHandCardIndices : List.of();
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate exile indices for " + card.getName());
        }
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (hand == null && !indices.isEmpty()) {
            throw new IllegalStateException("Cannot exile cards from hand to cast " + card.getName());
        }
        List<Integer> effectiveIndices = new ArrayList<>();
        for (int exileHandCardIndex : indices) {
            if (exileHandCardIndex == spellCardIndex) {
                throw new IllegalStateException("Cannot exile the spell itself to pay for " + card.getName());
            }
            int effectiveIndex = spellCardIndex >= 0 && exileHandCardIndex > spellCardIndex
                    ? exileHandCardIndex - 1 : exileHandCardIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Cannot exile that card from hand to cast " + card.getName());
            }
            Card toExile = hand.get(effectiveIndex);
            if (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(toExile, cost.predicate(), toExile.getId(), gameData)) {
                throw new IllegalStateException("Exiled cards must match the additional cost for " + card.getName());
            }
            effectiveIndices.add(effectiveIndex);
        }
        return effectiveIndices;
    }

    /** Validates the optional graveyard-card exile cost without mutating the graveyard. */
    public List<Integer> validateExileAnyNumberOfCardsFromGraveyardCost(
            GameData gameData, Player player, Card card, ExileCardsFromGraveyardCost cost,
            List<Integer> exileGraveyardCardIndices) {
        List<Integer> indices = exileGraveyardCardIndices != null ? exileGraveyardCardIndices : List.of();
        if (indices.size() > cost.maxCards()) {
            throw new IllegalStateException("Cannot exile more than " + cost.maxCards()
                    + " card(s) for the additional cost of " + card.getName());
        }
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate graveyard exile indices for " + card.getName());
        }
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        if (graveyard == null && !indices.isEmpty()) {
            throw new IllegalStateException("Cannot exile cards from graveyard to cast " + card.getName());
        }
        List<Integer> effectiveIndices = new ArrayList<>();
        for (int index : indices) {
            if (index < 0 || index >= graveyard.size()) {
                throw new IllegalStateException("Cannot exile that card from graveyard to cast " + card.getName());
            }
            Card toExile = graveyard.get(index);
            if (toExile.getId().equals(card.getId())) {
                throw new IllegalStateException("Cannot exile the spell itself to pay for " + card.getName());
            }
            if (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(toExile, cost.predicate(), toExile.getId(), gameData)) {
                throw new IllegalStateException("Exiled cards must match the additional cost for " + card.getName());
            }
            effectiveIndices.add(index);
        }
        return effectiveIndices;
    }

    /** Validates a random-discard additional cast cost without mutating the hand. */
    public void validateRandomDiscardCost(GameData gameData, Player player, Card card) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (hand == null || hand.stream().noneMatch(candidate -> !candidate.getId().equals(card.getId()))) {
            throw new IllegalStateException("Must discard a card at random to cast " + card.getName());
        }
    }

    /**
     * Validates the "discard X cards" additional cast cost (Abandon Hope) against the announced X,
     * without mutating anything. Returns the post-spell-removal hand indices that would be
     * discarded. Kept out of {@link #validateAll} because only the cast path knows the announced X.
     * When the cost carries a predicate ("discard X land cards" — Scorched Earth), every chosen
     * card must match it.
     */
    public List<Integer> validateDiscardXCardsCost(GameData gameData, Player player, Card card, int announcedX,
                                                   List<Integer> discardHandCardIndices, int spellCardIndex) {
        return validateDiscardXCardsCost(gameData, player, card, peek(card).discardXCardsCost(), announcedX,
                discardHandCardIndices, spellCardIndex);
    }

    /** As {@link #validateDiscardXCardsCost}, for callers that already extracted the cost. */
    public List<Integer> validateDiscardXCardsCost(GameData gameData, Player player, Card card, DiscardXCardsCost cost,
                                                   int announcedX, List<Integer> discardHandCardIndices,
                                                   int spellCardIndex) {
        if (announcedX < 0) {
            throw new IllegalStateException("X cannot be negative for " + card.getName());
        }
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (cost != null && cost.randomSelection()) {
            if (announcedX == 0) {
                return List.of();
            }
            if (hand == null) {
                throw new IllegalStateException("Must discard cards at random to cast " + card.getName());
            }
            long eligibleCount = hand.stream()
                    .filter(candidate -> !candidate.getId().equals(card.getId()))
                    .filter(candidate -> cost.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            candidate, cost.predicate(), candidate.getId(), gameData))
                    .count();
            if (eligibleCount < announcedX) {
                throw new IllegalStateException("Must discard " + announcedX + " card"
                        + (announcedX == 1 ? "" : "s") + " at random to cast " + card.getName());
            }
            return List.of();
        }
        List<Integer> indices = discardHandCardIndices != null ? discardHandCardIndices : List.of();
        if (indices.size() != announcedX) {
            throw new IllegalStateException("Must discard " + announcedX + " card"
                    + (announcedX == 1 ? "" : "s") + " to cast " + card.getName());
        }
        if (announcedX == 0) {
            return List.of();
        }
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate discard indices for " + card.getName());
        }
        if (hand == null) {
            throw new IllegalStateException("Must discard cards to cast " + card.getName());
        }
        List<Integer> effectiveIndices = new ArrayList<>();
        for (int discardHandCardIndex : indices) {
            if (discardHandCardIndex == spellCardIndex) {
                throw new IllegalStateException("Cannot discard " + card.getName() + " to pay for itself");
            }
            int effectiveIndex = spellCardIndex >= 0 && discardHandCardIndex > spellCardIndex
                    ? discardHandCardIndex - 1 : discardHandCardIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Must discard cards to cast " + card.getName());
            }
            Card toDiscard = hand.get(effectiveIndex);
            if (cost != null && cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(toDiscard, cost.predicate(), toDiscard.getId(), gameData)) {
                throw new IllegalStateException("Discarded cards must be " + cost.label());
            }
            effectiveIndices.add(effectiveIndex);
        }
        return effectiveIndices;
    }

    /**
     * Validates an escalate or entwine "discard a card" cost, once per payment owed, without mutating.
     * Returns the post-spell-removal hand indices that would be discarded (descending order ready
     * for payment). {@code modesChosen} must be &gt;= 1.
     */
    public List<Integer> validateEscalateDiscardCost(GameData gameData, Player player, Card card,
                                                     EscalateCost cost, int modesChosen,
                                                     List<Integer> discardHandCardIndices, int spellCardIndex) {
        int required = escalatePayments(card, cost, modesChosen);
        if (required == 0) {
            if (discardHandCardIndices != null && !discardHandCardIndices.isEmpty()) {
                throw new IllegalStateException("No escalate discard required for a single mode of " + card.getName());
            }
            return List.of();
        }
        if (discardHandCardIndices == null || discardHandCardIndices.size() != required) {
            throw new IllegalStateException("Must discard " + required + " card"
                    + (required == 1 ? "" : "s") + " to escalate " + card.getName());
        }
        if (discardHandCardIndices.stream().distinct().count() != discardHandCardIndices.size()) {
            throw new IllegalStateException("Duplicate escalate discard indices");
        }
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (hand == null) {
            throw new IllegalStateException("Must discard cards to escalate " + card.getName());
        }
        List<Integer> effectiveIndices = new ArrayList<>();
        for (int discardHandCardIndex : discardHandCardIndices) {
            if (discardHandCardIndex == spellCardIndex) {
                throw new IllegalStateException("Cannot discard the spell itself to escalate " + card.getName());
            }
            int effectiveIndex = spellCardIndex >= 0 && discardHandCardIndex > spellCardIndex
                    ? discardHandCardIndex - 1 : discardHandCardIndex;
            if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
                throw new IllegalStateException("Must discard cards to escalate " + card.getName());
            }
            effectiveIndices.add(effectiveIndex);
        }
        if (effectiveIndices.stream().distinct().count() != effectiveIndices.size()) {
            throw new IllegalStateException("Duplicate escalate discard indices");
        }
        return effectiveIndices;
    }

    /**
     * Counts how many modes a modal encoding selects for an escalate payment. Returns 0 when the
     * card has no {@link ChooseOneEffect} (caller should not have an escalate cost in that case).
     */
    public int countChosenModes(Card card, int modeEncoding) {
        return card.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .map(coe -> coe.decodeModeIndices(modeEncoding).size())
                .orElse(0);
    }

    /**
     * Validates retrace's additional cost (CR 702.81, discard a land card) without mutating
     * anything. {@code discardHandCardIndex} indexes directly into the caster's hand — the
     * retraced spell is in the graveyard, so no index adjustment applies.
     */
    public void validateRetraceDiscardCost(GameData gameData, Player player, Card card, Integer discardHandCardIndex) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (discardHandCardIndex == null || hand == null
                || discardHandCardIndex < 0 || discardHandCardIndex >= hand.size()) {
            throw new IllegalStateException("Must discard a land card to retrace " + card.getName());
        }
        if (!hand.get(discardHandCardIndex).hasType(CardType.LAND)) {
            throw new IllegalStateException("Must discard a land card to retrace " + card.getName());
        }
    }
}
