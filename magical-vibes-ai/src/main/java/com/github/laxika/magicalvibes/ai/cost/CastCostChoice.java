package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealHandCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whether an AI casts a card from a hand or its command zone, and which cost it pays: the mana cost whenever the engine
 * lets a cast that names no cost be made and paid, else the first alternative cost it is willing to name, as a cast pays
 * one only when it names it as it begins (CR 601.2b, 118.9a). The live AI and the search share it, so the search never
 * counts on a cast the AI doesn't make. Legality and every price are the engine's answers, but how an AI pays is its own
 * to know: a pool holds the mana of each option of its sources and of the permanents convoke and improvise tap, so a
 * cost only mana counted twice, a mana source tapped or given up both for its mana and for another cost, or the AI's last life would pay is none it pays ({@link AiCostPlanner#onlySeemsPayable}).
 */
public class CastCostChoice {

    /** The cost a cast pays: the alternative cost it names, or its mana cost when {@code alternativeCostId} is null. */
    public record PaidCost(String alternativeCostId) {
        private static final PaidCost MANA_COST = new PaidCost(null);
    }

    /** A cast nothing is chosen for yet, its modes open. */
    private static final CastRequest NOTHING_CHOSEN = CastRequest.builder().openSteps(EnumSet.of(CastStep.MODES))
            .build();

    private final GameQueryService gameQueryService;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final CastingCostService castingCostService;
    private final AiCostPlanner costPlanner;
    private final boolean hypothetical;

    /**
     * @param hypothetical whether this is asked with pools holding mana of sources that aren't on the battlefield yet,
     *                     where which permanents the AI taps can't be judged
     */
    public CastCostChoice(GameQueryService gameQueryService, GameActionAvailabilityService actionAvailabilityService,
                          CastingCostService castingCostService, AiCostPlanner costPlanner,
                          boolean hypothetical) {
        this.costPlanner = costPlanner;
        this.hypothetical = hypothetical;
        this.gameQueryService = gameQueryService;
        this.actionAvailabilityService = actionAvailabilityService;
        this.castingCostService = castingCostService;
    }

    /**
     * The cost the AI would cast {@code candidate}'s card for now, {@code additionalGeneric} more generic mana included,
     * its targets and modes not chosen yet; empty when it doesn't cast it. A spell with X is only worth casting for an
     * X of at least 1.
     */
    public Optional<PaidCost> beforeChoices(GameData gameData, CastCandidate candidate, ManaPool pool,
                                            int additionalGeneric) {
        int extra = additionalGeneric + (hasX(gameData, candidate.face()) ? 1 : 0);
        return actionAvailabilityService.isCastableAsItself(gameData, candidate, pool, extra)
                ? ofPlayable(gameData, candidate, pool, extra) : Optional.empty();
    }

    /** {@link #beforeChoices} for a card the engine is known to let its player cast as itself with {@code pool}. */
    public Optional<PaidCost> ofPlayable(GameData gameData, CastCandidate candidate, ManaPool pool,
                                         int additionalGeneric) {
        UUID playerId = candidate.playerId();
        if (!canPayAdditionalCosts(gameData, candidate, pool)) {
            return Optional.empty();
        }
        CastRequest sparingLife = sparingLastLife(gameData, candidate, NOTHING_CHOSEN);
        if (sparingLife != NOTHING_CHOSEN) {
            return ofAnnounced(gameData, candidate, sparingLife, pool);
        }
        List<HandAlternativeCost> alternatives = alternatives(gameData, candidate);
        return needsNoName(gameData, candidate, alternatives, pool, additionalGeneric)
                && !onlySeemsPayable(gameData, candidate, NOTHING_CHOSEN, null, additionalGeneric, pool)
                ? Optional.of(PaidCost.MANA_COST)
                : named(gameData, candidate, alternatives, cost -> castingCostService.canPayHandAlternativeCost(
                        gameData, playerId, candidate.face(), cost, additionalGeneric, pool, candidate.zone())
                        && !onlySeemsPayable(gameData, candidate, NOTHING_CHOSEN, cost, additionalGeneric, pool));
    }

    /**
     * Whether the additional costs of {@code candidate}'s card can be paid: of a modal double-faced card, those of
     * either face, as only the face cast is evaluated (CR 712.8c) and which one it is isn't chosen yet.
     */
    private boolean canPayAdditionalCosts(GameData gameData, CastCandidate candidate, ManaPool pool) {
        Card card = candidate.face();
        return castingCostService.canPayAdditionalSpellCosts(gameData, candidate.playerId(), card, pool,
                candidate.zone())
                || CastAnnouncer.selectsFace(card) && castingCostService.canPayAdditionalSpellCosts(gameData,
                candidate.playerId(), card.createRuntimeCopyWithFace(card.getBackFaceCard()), pool, candidate.zone());
    }

    /**
     * The cost {@code pool} pays for the cast of {@code candidate}'s card with the modes, X and targets
     * {@code choices} names; empty when it pays none the AI is willing to.
     */
    public Optional<PaidCost> ofAnnounced(GameData gameData, CastCandidate candidate, CastRequest choices,
                                          ManaPool pool) {
        UUID playerId = candidate.playerId();
        CastRequest announced = sparingLastLife(gameData, candidate, choices);
        List<HandAlternativeCost> alternatives = alternatives(gameData, candidate);
        if (castingCostService.castPayable(gameData, playerId, candidate.face(), candidate.zone(), announced, null, pool)
                && needsNoName(gameData, candidate, alternatives, pool, 0)
                && !onlySeemsPayable(gameData, candidate, announced, null, 0, pool)) {
            return Optional.of(PaidCost.MANA_COST);
        }
        return named(gameData, candidate, alternatives, cost ->
                castingCostService.canPayHandAlternativeCost(gameData, playerId, candidate.face(), cost, 0, pool,
                        candidate.zone())
                        && castingCostService.castPayable(gameData, playerId, candidate.face(), candidate.zone(),
                        announced, cost, pool)
                        && !onlySeemsPayable(gameData, candidate, announced, cost, 0, pool));
    }

    /**
     * The greatest X {@code pool} pays for in the cast of {@code candidate}'s card with the modes and targets
     * {@code choices} names, in a payment the AI makes ({@link CastingCostService#greatestX}).
     */
    public OptionalInt greatestX(GameData gameData, CastCandidate candidate, CastRequest choices, ManaPool pool) {
        OptionalInt greatest = castingCostService.greatestX(gameData, candidate.playerId(), candidate.face(),
                candidate.zone(), choices, pool);
        if (greatest.isEmpty()) {
            return greatest;
        }
        int x = greatest.getAsInt();
        // A modal spell's request names its modes as its xValue.
        boolean modal = candidate.face().getCastingCostsAndSpellEffects().stream()
                .anyMatch(ChooseOneEffect::isCastersModal);
        while (x > 0 && onlySeemsPayable(gameData, candidate, (modal ? choices.toBuilder().modalXValue(x)
                : choices.toBuilder().xValue(x)).build(), null, 0, pool)) {
            x--;
        }
        if (x < greatest.getAsInt()
                && castingCostService.definedX(gameData, candidate.playerId(), candidate.face()).isPresent()) {
            // An X the spell's text defines can't be lowered to what is payable (CR 107.3c).
            return OptionalInt.of(-1);
        }
        return OptionalInt.of(x);
    }

    /**
     * Whether the cast {@code request} announces, paying {@code alternative} or its mana cost when that is
     * {@code null}, only seems payable from {@code pool} ({@link AiCostPlanner#onlySeemsPayable}). Not judged where
     * something else may pay for it: a free cast, a face or half not chosen yet, or a reduction for targets it may have but
     * doesn't have yet.
     */
    private boolean onlySeemsPayable(GameData gameData, CastCandidate candidate, CastRequest request,
                                     HandAlternativeCost alternative, int additionalGeneric, ManaPool pool) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        if (!mayOnlySeemPayable(gameData, candidate, request, pool)
                || request.isOpen(CastStep.MODES) && CastAnnouncer.modesChooseCharacteristics(card)
                || alternative == null && castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId,
                card, candidate.zone())) {
            return false;
        }
        boolean untargeted = request.targetId() == null && request.targetIds().isEmpty()
                && request.damageAssignments() == null;
        if (untargeted && mayTarget(card, request) && (castingCostService.hasTargetBasedCastCostReduction(card)
                || castingCostService.hasTargetingSpellCostReduction(gameData, playerId, card))) {
            return false;
        }
        CastCostQuestions.LeastPayment owed = castingCostService.leastPayment(gameData, playerId, card,
                candidate.zone(), request, alternative);
        return owed != null && (costPlanner.onlySeemsPayable(gameData, playerId, owed, additionalGeneric, pool,
                hypothetical) || !hypothetical && costPlanner.takesNeededMana(gameData, playerId, card,
                candidate.zone(), request, alternative, owed, additionalGeneric));
    }

    /**
     * Whether the spell {@code card} may choose targets as it is cast (CR 601.2c): in any of its modes while they are
     * open, else in those {@code request} chose, as a mode not chosen gives it no targets (CR 700.2c).
     */
    private static boolean mayTarget(Card card, CastRequest request) {
        if (EffectResolution.isTargetlessPermanentSpell(card)) {
            return false;
        }
        List<ChooseOneEffect.ChooseOneOption> chosen = AiCostPlanner.chosenModes(card, request);
        if (!chosen.isEmpty()) {
            return chosen.stream().anyMatch(CastCostChoice::mayTarget)
                    || mayTargetBesides(card, card.getCastingCostsAndSpellEffects().stream()
                    .filter(effect -> !ChooseOneEffect.isCastersModal(effect)).toList());
        }
        return card.isAura() || card.getKeywords().contains(Keyword.MUTATE) || !card.getTargetGroups().isEmpty()
                || card.getCastTimeTargetFilter() != null || EffectResolution.needsSpellCastTarget(card)
                || EffectResolution.needsSpellTarget(card) || EffectResolution.needsDamageDistribution(card)
                || card.getCastingCostsAndSpellEffects().stream().anyMatch(ChooseOneEffect.class::isInstance);
    }

    private static boolean mayTarget(ChooseOneEffect.ChooseOneOption mode) {
        return mode.targetFilter() != null || mode.targetFilters() != null
                || mayTarget(mode.effectsForSelection(), false, false);
    }

    /** Whether {@code card} may choose targets for what isn't one of its modes, {@code effects} being its other ones. */
    private static boolean mayTargetBesides(Card card, List<CardEffect> effects) {
        return card.isAura() || card.getKeywords().contains(Keyword.MUTATE) || !card.getTargetGroups().isEmpty()
                || card.getCastTimeTargetFilter() != null
                || mayTarget(effects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
    }

    private static boolean mayTarget(List<CardEffect> effects, boolean aura, boolean enchantPlayer) {
        return EffectResolution.needsSpellCastTarget(effects, aura, enchantPlayer)
                || EffectResolution.needsSpellTarget(effects) || EffectResolution.needsDamageDistribution(effects);
    }

    /** Whether anything of {@code candidate}'s cast could be counted that the AI doesn't pay with, before it is priced. */
    private boolean mayOnlySeemPayable(GameData gameData, CastCandidate candidate, CastRequest request,
                                       ManaPool pool) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        ManaCost cost = gameData.manaCostOf(card);
        return !hypothetical && (pool.isUpperBound() || !card.getCastingCosts().isEmpty()
                || !AiCostPlanner.chosenModeCosts(card, request).isEmpty()
                || AiCostPlanner.sacrificesToReduceCost(card))
                || cost != null && cost.hasPhyrexianMana()
                || gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                || castingCostService.hasCastKeyword(gameData, playerId, card, Keyword.CONVOKE, candidate.zone())
                || castingCostService.hasCastKeyword(gameData, playerId, card, Keyword.IMPROVISE, candidate.zone());
    }

    /**
     * {@code request} announcing the mana side of each cost a permanent adds that takes life or mana, when the AI would
     * pay its last life for them: the engine lets it, the AI never does.
     */
    private CastRequest sparingLastLife(GameData gameData, CastCandidate candidate, CastRequest request) {
        List<CostKey> manaSides = AiCostPlanner.manaForLastLife(gameData, candidate.playerId(), candidate.face(),
                castingCostService.additionalCostParts(gameData, candidate.playerId(), candidate.face()));
        if (manaSides.isEmpty()) {
            return request;
        }
        CastRequest.Builder announcing = request.toBuilder();
        manaSides.forEach(announcing::announce);
        return announcing.build();
    }

    private List<HandAlternativeCost> alternatives(GameData gameData, CastCandidate candidate) {
        return gameQueryService.castGrants().handAlternativeCosts(gameData, candidate.playerId(), candidate.face(), null,
                candidate.zone());
    }

    /** Whether a card castable as itself is when its cast names no cost: always when it has no other cost to name. */
    private boolean needsNoName(GameData gameData, CastCandidate candidate, List<HandAlternativeCost> alternatives,
                                ManaPool pool, int additionalGeneric) {
        return alternatives.isEmpty()
                || actionAvailabilityService.castLegality().castableNamingNoCost(gameData, candidate, pool,
                additionalGeneric);
    }

    /**
     * The first cost of {@code alternatives} the AI is willing to pay and {@code payable} accepts, the card's own before
     * a permanent's or a permission's and mana before anything else. None for a spell with X, which it would make 0
     * (CR 107.3b).
     */
    private static Optional<PaidCost> named(GameData gameData, CastCandidate candidate,
                                            List<HandAlternativeCost> alternatives,
                                            Predicate<HandAlternativeCost> payable) {
        if (alternatives.isEmpty() || hasX(gameData, candidate.face())) {
            return Optional.empty();
        }
        return alternatives.stream().filter(CastCostChoice::isWillingToPay)
                .sorted(Comparator.comparing(HandAlternativeCost::paidAsManaPayment)
                        .thenComparing(cost -> cost.cast().mana() == null))
                .filter(payable).findFirst().map(cost -> new PaidCost(cost.id()));
    }

    /**
     * Whether the AI names {@code cost} when it can't pay the mana cost: a permanent's or a "next spell" permission's, a
     * spectacle, prowl or freerunning cost of mana, and a printed one that exiles or reveals one card from hand and may
     * take life besides. It declines those for mana that change what it gets for it (evoke, dash, warp, blitz, mutate,
     * bestow, morph, overload, cleave) and whatever takes its permanents (emerge, sneak).
     */
    private static boolean isWillingToPay(HandAlternativeCost cost) {
        if (cost.paidAsManaPayment()) {
            return true;
        }
        AlternateHandCast cast = cost.cast();
        List<CostEffect> parts = cast.costs();
        boolean onlyMana = parts.isEmpty();
        if (onlyMana && (cast.spectacle() || !cast.prowlDamageSubtypes().isEmpty()
                || cost.source() == HandAlternativeCost.Source.GRANTED_PROWL
                || cost.source() == HandAlternativeCost.Source.GRANTED_FREERUNNING)) {
            return true;
        }
        return cost.isPrinted() && cast.mana() == null && parts.stream().anyMatch(CastCostChoice::takesOneHandCard)
                && parts.stream().allMatch(part -> takesOneHandCard(part) || part instanceof PayLifeCost);
    }

    private static boolean takesOneHandCard(CostEffect part) {
        return part instanceof ExileCardFromHandCost exile && exile.count() == 1 && !exile.anyNumberForm()
                && !exile.manaValueEqualsX() || part instanceof RevealHandCost;
    }

    private static boolean hasX(GameData gameData, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost != null && cost.hasX();
    }
}
