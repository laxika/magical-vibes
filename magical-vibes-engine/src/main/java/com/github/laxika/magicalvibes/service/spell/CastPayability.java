package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * What the caster of a spell an effect casts while it resolves could pay (CR 118.3, 601.2g, 601.2h), judged before the
 * cast session asks for it ({@link CastAnnouncer}): mana from their pool or with the mana their untapped sources
 * could make, a spell's cost increases when its mana cost isn't paid (CR 118.9d, 601.2f), its kicker, and the ways of
 * paying an "[A] or [B]" additional cost.
 */
@Component
public class CastPayability {

    /** The forage way that sacrifices a Food (CR 701.61a). */
    public static final String FORAGE_FOOD = "Forage: sacrifice a Food";

    private final AdditionalSpellCostService additionalSpellCostService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CastingCostService castingCostService;
    private final PotentialManaService potentialManaService;
    @Autowired
    @Lazy
    private SpellCastingService spellCastingService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    public CastPayability(AdditionalSpellCostService additionalSpellCostService, GameQueryService gameQueryService,
                          PredicateEvaluationService predicateEvaluationService,
                          CastingCostService castingCostService, PotentialManaService potentialManaService) {
        this.additionalSpellCostService = additionalSpellCostService;
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.castingCostService = castingCostService;
        this.potentialManaService = potentialManaService;
    }

    /**
     * One way to pay an "[A] or [B]" additional cost: {@code alternative}, offered as {@code label}. A forage is two
     * ways, sacrificing a Food or exiling cards from the graveyard, both with the {@link ForageCost} as alternative.
     */
    public record CostWay(CostEffect alternative, String label) {
    }

    /**
     * The ways a caster could pay {@code anyOf}, {@code card}'s "[A] or [B]" additional cost, now without the spell's
     * mana cost (CR 118.3), in the cost's order.
     */
    public List<CostWay> payableWays(GameData gameData, UUID playerId, Card card, AnyOfCost anyOf) {
        List<CostWay> ways = new ArrayList<>();
        for (CostEffect alternative : anyOf.alternatives()) {
            if (alternative instanceof ForageCost forage) {
                ways.addAll(payableForageWays(gameData, playerId, card, forage));
            } else if (additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, alternative, true)) {
                ways.add(new CostWay(alternative, AdditionalSpellCostService.alternativeLabel(alternative)));
            }
        }
        return ways;
    }

    /** The ways of paying {@code forage} for {@code card}'s cast its caster could take now (CR 701.61a). */
    public List<CostWay> payableForageWays(GameData gameData, UUID playerId, Card card, ForageCost forage) {
        List<CostWay> ways = new ArrayList<>();
        if (!foodCandidates(gameData, playerId, forage).isEmpty()) {
            ways.add(new CostWay(forage, FORAGE_FOOD));
        }
        if (graveyardCandidates(gameData, playerId, card).size() >= forage.consumedGraveyardCardCount()) {
            ways.add(new CostWay(forage, forageGraveyardLabel(forage)));
        }
        return ways;
    }

    /** The label of the forage way that exiles graveyard cards. */
    public static String forageGraveyardLabel(ForageCost forage) {
        return "Forage: exile " + forage.consumedGraveyardCardCount() + " cards from your graveyard";
    }

    /** The Foods {@code playerId} could sacrifice to forage. */
    public List<UUID> foodCandidates(GameData gameData, UUID playerId, ForageCost forage) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, forage.consumedPermanentFilter())
                        && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .map(Permanent::getId).toList();
    }

    /** The cards of {@code playerId}'s graveyard a cost of {@code card}'s cast could exile: every one but the card. */
    public List<Card> graveyardCandidates(GameData gameData, UUID playerId, Card card) {
        return gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(candidate -> !candidate.getId().equals(card.getId())).toList();
    }

    /**
     * {@code card}'s optional additional cost whose payment makes the spell choose every mode (Pyrrhic Strike's
     * blight), or null.
     */
    public static PutCounterOnControlledCreatureCost optionalAllModesCost(Card card) {
        boolean allModesWhenPaid = card.getSpellEffects().stream().filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast).anyMatch(ChooseOneEffect::allModesWhenOptionalCostPaid);
        if (!allModesWhenPaid) {
            return null;
        }
        return card.getCastingCosts().stream()
                .filter(cost -> cost instanceof PutCounterOnControlledCreatureCost put && put.optional())
                .map(PutCounterOnControlledCreatureCost.class::cast).findFirst().orElse(null);
    }

    /** {@code kicker}'s costs other than its mana, as the additional costs a kicked spell pays (CR 702.33a). */
    public static List<CostEffect> nonManaKickerCosts(KickerEffect kicker) {
        List<CostEffect> costs = new ArrayList<>();
        if (kicker.hasSacrificeCost()) {
            costs.add(kicker.sacrificeCount() > 1
                    ? SacrificePermanentCost.of(kicker.sacrificeCount(), kicker.sacrificePredicate(),
                    kicker.sacrificeDescription())
                    : new SacrificePermanentCost(kicker.sacrificePredicate(), kicker.sacrificeDescription()));
        }
        if (kicker.hasTapCost()) {
            costs.add(new TapMultiplePermanentsCost(1, kicker.tapPredicate()));
        }
        if (kicker.hasReturnCost()) {
            costs.add(ReturnPermanentToHandCost.youControl(kicker.returnPredicate(), kicker.returnDescription()));
        }
        if (kicker.hasDiscardCost()) {
            costs.add(new DiscardCardTypeCost(kicker.discardPredicate(), kicker.discardDescription()));
        }
        if (kicker.hasLifeCost()) {
            costs.add(kicker.lifeCost());
        }
        if (kicker.hasForageCost()) {
            costs.add(kicker.forageCost());
        }
        return costs;
    }

    /**
     * {@code buyback}'s costs other than its mana, as the additional costs a spell cast with buyback pays (CR 702.27a):
     * its sacrifice, its discards (a random discard needs as many cards) and its life.
     */
    public static List<CostEffect> nonManaBuybackCosts(BuybackEffect buyback) {
        List<CostEffect> costs = new ArrayList<>();
        if (buyback.hasSacrificeCost()) {
            costs.add(buyback.sacrificeCount() > 1
                    ? SacrificePermanentCost.of(buyback.sacrificeCount(), buyback.sacrificePredicate(),
                    buyback.sacrificeDescription())
                    : new SacrificePermanentCost(buyback.sacrificePredicate(), buyback.sacrificeDescription()));
        }
        if (buyback.hasDiscardCost()) {
            costs.add(new DiscardCardTypeCost(null, "card", buyback.discardCount()));
        }
        if (buyback.hasLifeCost()) {
            costs.add(buyback.lifeCost());
        }
        return costs;
    }

    /**
     * {@code buyback}'s costs in words, as a buyback offer names them: its mana, then each of its other costs
     * ("{3}", "sacrifice a land", "pay 3 life, discard a card at random").
     */
    public static String buybackWords(BuybackEffect buyback) {
        List<String> parts = new ArrayList<>();
        if (buyback.hasManaCost()) {
            parts.add(buyback.cost());
        }
        if (buyback.hasLifeCost()) {
            parts.add(AdditionalSpellCostService.alternativeWords(buyback.lifeCost()));
        }
        if (buyback.hasSacrificeCost()) {
            parts.add("sacrifice " + buyback.sacrificeDescription());
        }
        if (buyback.hasDiscardCost()) {
            int count = buyback.discardCount();
            parts.add((count == 1 ? "discard a card" : "discard " + count + " cards")
                    + (buyback.hasRandomDiscardCost() ? " at random" : ""));
        }
        return String.join(", ", parts);
    }

    /**
     * Whether {@code card} is a modal spell whose number of modes depends on a condition such as being kicked
     * ("If this spell was kicked, choose any number instead"), so its kicker is announced before its modes (CR 601.2b).
     */
    public static boolean kickerChangesModeCount(Card card) {
        return card.getSpellEffects().stream().filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .anyMatch(modal -> modal.choicesMaxCondition() != null || modal.anyNumberWhenConditionMet());
    }

    /**
     * {@code kicker}'s costs in words, as a kicker offer names them: {@code mana}, its mana as announced, then each of
     * its other costs ("{2}{R}, sacrifice a land").
     */
    public static String kickerWords(KickerEffect kicker, String mana) {
        List<String> parts = new ArrayList<>();
        if (kicker.hasManaCost()) {
            parts.add(mana);
        }
        for (CostEffect cost : nonManaKickerCosts(kicker)) {
            parts.add(switch (cost) {
                case SacrificePermanentCost sacrifice -> "sacrifice " + sacrifice.description();
                case TapMultiplePermanentsCost ignored -> "tap " + kicker.tapDescription();
                case ReturnPermanentToHandCost toHand -> "return " + toHand.description() + " to its owner's hand";
                case DiscardCardTypeCost ignored -> "discard a " + kicker.discardDescription() + " card";
                default -> AdditionalSpellCostService.alternativeWords(cost);
            });
        }
        return String.join(", ", parts);
    }

    /**
     * Whether the pool, or the pool and the mana the caster's untapped sources could make, covers the spell's cost
     * increases (nothing to pay counts as covered).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone) {
        return payableWithManaAbilities(gameData, casterId, card, zone, 0);
    }

    /**
     * As {@link #payableWithManaAbilities(GameData, UUID, Card, Zone)}, for a spell cast for {@code baseGenericCost}
     * generic mana rather than its mana cost (CR 118.9): that mana with its cost increases, less its reductions
     * (CR 601.2f, 118.9d).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone,
                                            int baseGenericCost) {
        return payableWithManaAbilities(gameData, casterId, card, zone, baseGenericCost, List.of());
    }

    /**
     * As {@link #payableWithManaAbilities(GameData, UUID, Card, Zone, int)}, for a spell whose targets
     * {@code targetIds} are chosen, their targeting cost changes included (CR 601.2f).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone,
                                            int baseGenericCost, List<UUID> targetIds) {
        if (spellCastingService.canPayFreeCastCostIncreases(gameData, casterId, card, zone, baseGenericCost,
                targetIds)) {
            return true;
        }
        int total = totalCost(gameData, casterId, card, zone, baseGenericCost, targetIds);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, casterId);
        return castingCostService.costWithoutOwnMana(gameData, casterId, card, "").canPay(potential, spellContext(
                gameData, casterId, potential,
                freeCast(gameData, casterId, card, false, 0, zone)), 0, total);
    }

    /**
     * The generic mana a free cast's total cost is (CR 601.2f, 118.9d): {@code baseGenericCost} with the spell's cost
     * increases, less its reductions, those of its chosen targets {@code targetIds} included.
     */
    private int totalCost(GameData gameData, UUID casterId, Card card, Zone zone, int baseGenericCost,
                          List<UUID> targetIds) {
        return baseGenericCost + castingCostService.getTotalCostChange(gameData, casterId, card, 0, zone,
                baseGenericCost > 0 ? "{" + baseGenericCost + "}" : "", targetIds.isEmpty() ? 0
                        : castingCostService.getTargetingSpellCostModifier(gameData, casterId, card, null, targetIds));
    }

    /**
     * Whether the caster can pay {@code cost}, mana for {@code spell}, the spell they are casting, from the pool or
     * with the mana their untapped sources could make while it is asked (CR 601.2g).
     */
    public boolean manaPayableWithManaAbilities(GameData gameData, UUID casterId, ManaPaidFor.Spell spell,
                                                ManaCost cost) {
        return manaPayableWithManaAbilities(gameData, casterId, spell, cost, 0);
    }

    private boolean manaPayableWithManaAbilities(GameData gameData, UUID casterId, ManaPaidFor.Spell spell,
                                                 ManaCost cost, int additionalGeneric) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        if (pool != null && cost.canPay(pool, spellContext(gameData, casterId, pool, spell), 0, additionalGeneric)) {
            return true;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, casterId);
        return cost.canPay(potential, spellContext(gameData, casterId, potential, spell), 0, additionalGeneric);
    }

    /**
     * Whether the caster of {@code card} (the face being cast) from {@code zone} could pay {@code additionalMana}, the
     * mana its modes add to its cost (spree, tiered, escalate, entwine), from the pool or with mana abilities
     * (CR 601.2g). {@code paidMana} is the mana cost or price the cast pays beside it, "" when it pays none.
     *
     * <p>The cost changes apply once, to the total cost both are part of (CR 601.2f): a generic reduction comes off
     * {@code additionalMana} only as far as the generic mana of {@code paidMana} can't absorb it. Whether
     * {@code paidMana} itself can be paid isn't judged, as convoke, delve or a reduction its targets give may pay it.
     */
    public boolean additionalManaPayable(GameData gameData, UUID casterId, Card card, Zone zone, String paidMana,
                                         String additionalMana) {
        if (additionalMana.isEmpty()) {
            return true;
        }
        int change = castingCostService.getTotalCostChange(gameData, casterId, card, 0, zone,
                paidMana + additionalMana, 0);
        ManaCost cost;
        if (paidMana.isEmpty()) {
            cost = castingCostService.costWithoutOwnMana(gameData, casterId, card, additionalMana);
        } else {
            cost = new ManaCost(additionalMana);
            if (change < 0) {
                change = Math.min(0, change + new ManaCost(paidMana).getGenericCost());
            }
        }
        return manaPayableWithManaAbilities(gameData, casterId, freeCast(gameData, casterId, card, false, 0, zone),
                cost, change);
    }

    /**
     * {@code casterId}'s free cast of {@code card} (the face or half being cast) from {@code zone}, kicked or not,
     * with {@code xValue} announced for its X, as restricted mana judges a payment for it: from the zone of a cast in
     * progress when one is recorded ({@link ManaSpendRules#castFacts}).
     */
    public static ManaPaidFor.Spell freeCast(GameData gameData, UUID casterId, Card card, boolean kicked, int xValue,
                                             Zone zone) {
        return ManaPaidFor.Spell.of(card, kicked, xValue).withCast(ManaSpendRules.castFacts(gameData, casterId, zone));
    }

    /** {@code casterId}'s payment from {@code pool} for {@code spell}. */
    private ManaSpendContext spellContext(GameData gameData, UUID casterId, ManaPool pool, ManaPaidFor.Spell spell) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, casterId, pool, spell);
    }
}
