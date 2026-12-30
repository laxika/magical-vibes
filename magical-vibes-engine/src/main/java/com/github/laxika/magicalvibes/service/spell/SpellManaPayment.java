package com.github.laxika.magicalvibes.service.spell;

import java.util.Collections;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastCostScope;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AlternativeSpellCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * The mana of a spell's total cost (CR 601.2f to 601.2h): prices it, says what convoke, improvise and delve may pay of
 * it, and pays it from its caster's pool, the Phyrexian symbols with life when they are, together with the life or
 * energy an alternative cost takes in its place. Everything is checked before any of it is paid.
 */
@Service
@RequiredArgsConstructor
public class SpellManaPayment {

    private final CastSources castSources;
    private final GameQueryService gameQueryService;
    private final ManaSpendRules manaSpendRules;
    private final GameLogService gameLogService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final LifeSupport lifeSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private CastCostQuestions castCostQuestions;

    List<ManaColor> appendManaContributions(List<ManaColor> existing, List<ManaColor> additions) {
        if (additions.isEmpty()) {
            return existing;
        }
        List<ManaColor> combined = new ArrayList<>(existing);
        combined.addAll(additions);
        return java.util.Collections.unmodifiableList(combined);
    }

    /**
     * How many separate life payments {@code charge}'s mana payment makes: the Phyrexian symbols of its total cost paid
     * with life ({@link #phyrexianLifePayment}), and the life equal to its mana value a permanent or a permission has it
     * pay rather than its mana cost.
     */
    int manaLifePayments(GameData gameData, UUID playerId, SpellManaCharge charge) {
        PricedMana priced = priceMana(gameData, playerId, charge);
        if (priced == null) {
            return 0;
        }
        int symbolsLeft = charge.phyrexianLifeCount() == null ? 0
                : charge.phyrexianLifeCount() - priced.symbolsPaidByLife();
        int phyrexianLife = 2 * priced.symbolsPaidByLife() + phyrexianLifePayment(gameData, playerId,
                new ManaPaidFor.Spell(charge.spell()), priced.cost(),
                charge.phyrexianLifeCount() == null ? null : symbolsLeft, priced.xValue(),
                priced.genericChange().getAsInt());
        boolean paysManaValue = priced.alternative() != null
                && priced.alternative().nonManaCost() instanceof PayLifeEqualToSpellManaValueCost
                && gameData.manaValueOf(charge.castFace()) > 0;
        return (phyrexianLife > 0 ? 1 : 0) + (paysManaValue ? 1 : 0);
    }

    /**
     * The life the Phyrexian symbols of {@code manaCost} (with black mana payable with life, K'rrik) would be paid
     * with now: twice {@code phyrexianLifeCount} when the player chose it, or what the automatic payment
     * ({@link ManaCost#payPhyrexianManaAuto}) takes from life on a copy of the pool, which keeps the mana the rest of
     * the cost and {@code additionalGenericCost} need. Leaving out cost reductions the payment applies later only
     * makes this pay more with life, so a Lich's Duel Mastery question it predicts may go unused, never unasked.
     */
    private int phyrexianLifePayment(GameData gameData, UUID playerId, ManaPaidFor paidFor, ManaCost manaCost,
                                     Integer phyrexianLifeCount, int xValue, int additionalGenericCost) {
        ManaCost cost = manaCost;
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        if (!cost.hasPhyrexianMana()) {
            return 0;
        }
        if (phyrexianLifeCount != null) {
            return 2 * Math.max(0, Math.min(phyrexianLifeCount, cost.getPhyrexianManaCount()));
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) {
            return 2 * cost.getPhyrexianManaCount();
        }
        int restDemand = Math.max(0, (cost.hasX() ? xValue : 0) + additionalGenericCost);
        return cost.payPhyrexianManaAuto(pool.copy(), paymentContext(gameData, playerId, paidFor), restDemand);
    }

    /**
     * The generic mana the effect letting {@code playerId} cast a graveyard card makes the spell cost more unless it
     * targets a creature its caster controls (Mavinda), a part of its total cost (CR 601.2f).
     */
    private int graveyardGrantCostIncrease(GameData gameData, UUID playerId, List<UUID> castTargetIds) {
        return gameData.castSourceOf(playerId) instanceof CastSource.Graveyard cardGrant
                && cardGrant.grant() instanceof GameData.GraveyardCardCastPermission grant
                && grant.additionalGenericCost() > 0
                && !targetsCreatureControlledBy(gameData, playerId, null, castTargetIds)
                ? grant.additionalGenericCost() : 0;
    }

    /**
     * Pays the mana {@code charge} describes, from the caster's pool or from the only mana of it the cast may spend
     * ({@link #restrictedPool}). Nothing is spent when it can't be paid. Returns how many Phyrexian symbols it paid with
     * life.
     */
    int paySpellManaCost(GameData gameData, UUID playerId, SpellManaCharge charge) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaPool restricted = restrictedPool(gameData, playerId, charge, pool);
        if (restricted == null) {
            return payManaCostFromPool(gameData, playerId, charge);
        }
        int paid;
        ManaPayment spent;
        gameData.playerManaPools.put(playerId, restricted);
        restricted.beginSpendLog();
        try {
            paid = payManaCostFromPool(gameData, playerId, charge);
        } finally {
            spent = restricted.endSpendLog();
            gameData.playerManaPools.put(playerId, pool);
        }
        pool.spendUnits(spent, spellContext(gameData, playerId, charge.spell()));
        return paid;
    }

    /**
     * The only mana of {@code pool} the cast may spend, to be taken out of it once spent, or {@code null} when it may
     * spend any: mana from abilities that made its caster lose life for a cast from a graveyard through a permission
     * that accepts no other (Yawgmoth's Day Planner), and mana from Treasures for an alternative cost that does.
     */
    private static ManaPool restrictedPool(GameData gameData, UUID playerId, SpellManaCharge charge, ManaPool pool) {
        if (charge.price() != null && charge.price().treasureManaOnly()) {
            return pool.treasureManaPool();
        }
        return gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && graveyard.permissionKind() == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                && graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission
                && permission.requiresLifeLossAbilityMana() ? pool.lifeLossAbilityManaPool() : null;
    }

    /** {@link #paySpellManaCost}'s payment from the caster's mana pool as it is. */
    private int payManaCostFromPool(GameData gameData, UUID playerId, SpellManaCharge charge) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        Card castFace = charge.castFace();
        Spent payment;
        ManaPayment unitsSpent;
        pool.beginSpendLog();
        try {
            payment = payPricedMana(gameData, playerId, charge);
        } finally {
            unitsSpent = pool.endSpendLog();
        }
        notifyTaxPayment(gameData, playerId, charge.spell(), charge.xValue(),
                castSources.costChangeZone(gameData.castSourceOf(playerId), castFace), charge.kicked(),
                charge.collectEvidenceCostPaid(),
                charge.castTargetIds());
        gameData.addSpellCastManaSpent(castFace.getId(), payment.manaSpent());
        recordSpentManaSources(gameData, castFace, unitsSpent);
        return payment.phyrexianManaPaidWithLife();
    }

    /** Whether the spell's mana cost has a {C} symbol, the one symbol the two any-mana wordings treat apart. */
    private static boolean hasColorlessSymbol(GameData gameData, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost != null && cost.getColoredCosts().containsKey(ManaColor.COLORLESS);
    }

    void notifyTaxPayment(GameData gameData, UUID payingPlayerId, Card card, int xValue,
                                  Zone sourceZone, boolean kicked, boolean collectEvidenceCostPaid) {
        notifyTaxPayment(gameData, payingPlayerId, card, xValue, sourceZone, kicked, collectEvidenceCostPaid,
                List.of());
    }

    /**
     * Fires "opponent pays a tax" triggers for each opponent whose spell-cost increase was paid, including
     * targeting taxes ("spells your opponents cast that target ~ cost {N} more", Icefall Regent) for the
     * announced targets.
     */
    void notifyTaxPayment(GameData gameData, UUID payingPlayerId, Card card, int xValue,
                                  Zone sourceZone, boolean kicked, boolean collectEvidenceCostPaid,
                                  List<UUID> castTargetIds) {
        Map<UUID, Integer> taxes = new HashMap<>(castingCostService.getOpponentSpellTaxByController(
                gameData, payingPlayerId, card, xValue, sourceZone, kicked, collectEvidenceCostPaid));
        castingCostService.getTargetingSubtypeTaxByController(
                        gameData, payingPlayerId, null, castTargetIds, false)
                .forEach((taxingPlayerId, amount) -> taxes.merge(taxingPlayerId, amount, Integer::sum));
        taxes.forEach((taxingPlayerId, amount) -> ActionEvents.taxPaid(
                gameData, payingPlayerId, taxingPlayerId, amount));
    }

    /**
     * Notes what produced the mana a spell's cost spent: how much came from creatures, snow sources (per
     * color), Treasures, other artifacts, Caves and Deserts, and which watched permanents produced some.
     *
     * @param unitsSpent the units the payment spent from the caster's pool
     */
    private void recordSpentManaSources(GameData gameData, Card card, ManaPayment unitsSpent) {
        UUID cardId = card.getId();
        gameData.setSpellCastCreatureManaSpent(cardId, unitsSpent.count(ManaSourceTrait.CREATURE));
        EnumMap<ManaColor, Integer> snowSpent = unitsSpent.countByColor(ManaSourceTrait.SNOW);
        gameData.setSpellCastSnowManaSpent(cardId, unitsSpent.count(ManaSourceTrait.SNOW));
        gameData.setSpellCastSnowManaSpentByColor(cardId, snowSpent);
        int treasureSpent = unitsSpent.count(ManaSourceTrait.TREASURE);
        gameData.addSpellCastTreasureManaSpent(cardId, treasureSpent);
        gameData.setSpellCastCaveManaSpent(cardId, unitsSpent.count(ManaSourceTrait.CAVE));
        gameData.setSpellCastDesertManaSpent(cardId, unitsSpent.count(ManaSourceTrait.DESERT));
        if (treasureSpent > 0) {
            gameData.markSpellCastUsedTreasureMana(cardId);
        }
        gameData.addSpellCastArtifactManaSpent(cardId,
                treasureSpent + unitsSpent.count(ManaSourceTrait.ARTIFACT));
        unitsSpent.spellCastTriggerSources().forEach((sourceId, spent) -> {
            gameData.addSpellCastManaSource(cardId, sourceId);
            gameData.addSpellCastManaSourceAmount(cardId, sourceId, spent);
        });
    }

    String repeatAdditionalTargetManaCost(Card card, int extraTargetCount) {
        String perTargetCost = card.getAdditionalManaCostPerExtraTarget();
        if (perTargetCost == null || perTargetCost.isEmpty() || extraTargetCount == 0) {
            return "";
        }
        return perTargetCost.repeat(extraTargetCount);
    }

    /**
     * The mana contributions the selected permanents would make via convoke or improvise. Convoke
     * sources contribute their color when possible; improvise-only artifacts contribute generic
     * mana. They are chosen to pay {@code cost}, the mana of the spell's total cost, with
     * {@code additionalGeneric} more generic mana (CR 702.51a), beside the player's mana pool, or beside what
     * their mana abilities could still add to it when it falls short (CR 601.2g). Throws if a source is
     * missing, not a legal source, or already tapped.
     */
    List<ManaColor> collectConvokeContributions(GameData gameData, UUID playerId, Card card,
                                                         List<UUID> convokeCreatureIds,
                                                         boolean hasConvoke, boolean hasImprovise,
                                                         ManaCost cost, int additionalGeneric) {
        if (new HashSet<>(convokeCreatureIds).size() != convokeCreatureIds.size()) {
            throw new IllegalStateException("A permanent cannot be tapped twice to pay for convoke or improvise");
        }
        List<ManaColor> contributions = new ArrayList<>();
        List<Set<ManaColor>> convokeColors = new ArrayList<>();
        Map<ManaColor, Integer> remainingColored = new EnumMap<>(ManaColor.class);
        if (cost != null) {
            remainingColored.putAll(cost.getColoredCosts());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        for (UUID creatureId : convokeCreatureIds) {
            Permanent creature = battlefield.stream()
                    .filter(p -> p.getId().equals(creatureId))
                    .findFirst()
                    .orElse(null);
            if (creature == null) {
                throw new IllegalStateException(hasConvoke
                        ? "Convoke creature not found on your battlefield"
                        : "Improvise artifact not found on your battlefield");
            }
            boolean isCreature = gameQueryService.isCreature(gameData, creature);
            boolean isArtifact = gameQueryService.isArtifact(gameData, creature);
            if ((!hasConvoke || !isCreature) && (!hasImprovise || !isArtifact)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        (hasConvoke && !hasImprovise ? " is not a creature" : " is not an artifact")));
            }
            if (creature.isTapped()) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " is already tapped"));
            }
            if (creature.isTapRestrictedUnlessAttacking()) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " can't become tapped unless it is attacking"));
            }
            if (gameQueryService.cantBeChosen(gameData, creature)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " can't be chosen"));
            }
            if (hasImprovise && isArtifact && (!hasConvoke || !isCreature)) {
                contributions.add(null);
                convokeColors.add(Set.of());
                continue;
            }
            Set<CardColor> creatureColors = gameQueryService.getEffectiveColors(gameData, creature);
            convokeColors.add(creatureColors.stream()
                    .map(color -> ManaColor.fromCode(color.getCode()))
                    .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
            ManaColor contribution = creatureColors == null || creatureColors.isEmpty()
                    ? null
                    : creatureColors.stream()
                            .map(color -> ManaColor.fromCode(color.getCode()))
                            .filter(java.util.Objects::nonNull)
                            .filter(color -> remainingColored.getOrDefault(color, 0) > 0)
                            .findFirst()
                            .orElse(null);
            if (contribution != null) {
                remainingColored.merge(contribution, -1, Integer::sum);
            }
            if (contribution == null) {
                CardColor creatureColor = gameQueryService.getEffectiveColor(gameData, creature);
                contribution = creatureColor != null ? ManaColor.fromCode(creatureColor.getCode()) : null;
                if (contribution == null && creatureColors != null) {
                    contribution = creatureColors.stream()
                            .map(color -> ManaColor.fromCode(color.getCode()))
                            .filter(java.util.Objects::nonNull)
                            .findFirst().orElse(null);
                }
            }
            contributions.add(contribution);
        }
        // A spell that can't be paid with mana (Hogaak) can only be paid by convoke and delve, so
        // floating mana never counts toward the convoke payment.
        ManaPool pool = card.isRequiresNoMana() ? new ManaPool() : gameData.playerManaPools.get(playerId);
        List<ManaColor> chosen = cost == null ? null
                : com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport.choose(
                        cost, pool, spellContext(gameData, playerId, card), additionalGeneric, convokeColors);
        if (chosen == null && cost != null && !card.isRequiresNoMana()) {
            chosen = castCostQuestions.convokeBesideManaAbilities(gameData, playerId, card, cost, additionalGeneric,
                    convokeColors);
        }
        return chosen == null ? contributions : chosen;
    }

    /**
     * The mana part of a spell's total cost, which convoke, improvise and delve may pay (CR 702.51a, 702.66a):
     * {@code cost}, {@code null} for a spell with no mana cost and nothing else to pay, with {@code additionalGeneric}
     * more generic mana, its X among it, less when negative.
     */
    record TotalManaCost(ManaCost cost, int additionalGeneric) {
    }

    /**
     * The mana of the total cost of {@code charge}, which convoke, improvise and delve help pay (CR 702.51a, 702.66a):
     * the same total its payment pays ({@link #priceMana}).
     */
    TotalManaCost totalManaCost(GameData gameData, UUID playerId, SpellManaCharge charge) {
        PricedMana priced = priceMana(gameData, playerId, charge);
        if (priced == null || !priced.payable() && charge.additionalCostsMana().isEmpty()) {
            return new TotalManaCost(null, 0);
        }
        return new TotalManaCost(priced.cost(), priced.genericChange().getAsInt()
                + priced.xValue() * priced.cost().getXSymbolCount());
    }

    /**
     * The mana of a spell's total cost (CR 601.2f).
     *
     * @param cost              its price with the mana of its additional costs, after the changes to colored mana and
     *                          without the Phyrexian symbols its caster pays with life
     * @param genericChange     the generic mana added to it, less when negative: every cost change, then a minimum total
     *                          cost judged against what it has come to
     * @param price             the mana it pays rather than the spell's mana cost, or {@code null} for the mana cost
     * @param payable           whether there is a cost to pay: a spell without a mana cost has none but an alternative one
     * @param freeCast          whether a permanent or a permission lets it be cast for {0}
     * @param alternative       the permanent's or permission's alternative cost the cast names, or {@code null}
     * @param xValue            the X to pay for each {X} of {@code cost}, 0 when it has none
     * @param symbolsPaidByLife the Phyrexian symbols its caster chose to pay with life
     */
    private record PricedMana(ManaCost cost, IntSupplier genericChange, String price, boolean payable, boolean freeCast,
                              CastingCostService.AlternativeCostSelection alternative, int xValue,
                              int symbolsPaidByLife) {
    }

    /**
     * Prices {@code charge} (CR 601.2f): starts from the cost the cast pays, its mana cost or the alternative cost, adds
     * every additional cost and cost increase and takes the reductions off that one total. Returns {@code null} when no
     * mana is owed at all.
     */
    private PricedMana priceMana(GameData gameData, UUID playerId, SpellManaCharge charge) {
        Card castFace = charge.castFace();
        Card spell = charge.spell();
        SpellManaCharge.AlternativePrice alternativePrice = charge.price();
        Zone sourceZone = castSources.costChangeZone(gameData.castSourceOf(playerId), castFace);
        String additionalCostsMana = charge.additionalCostsMana();
        String ownManaCost = gameData.baseManaCostOf(castFace);
        String price = alternativePrice != null ? alternativePrice.mana()
                : exileReplacementManaCost(gameData, playerId, castFace, sourceZone);
        if (ownManaCost != null && additionalCostsMana.isEmpty()
                && (price != null ? price : ownManaCost).isEmpty()
                && !gameData.perpetualManaCostIncreases.containsKey(castFace.getId())) {
            return null;
        }
        // The mana of the price as the cost changes see it, "" for a cost without any.
        String pricedMana = price;
        boolean freeCast = false;
        CastingCostService.AlternativeCostSelection alternative = null;
        if (price == null) {
            // A {0} a permanent applies by itself, or a cost the cast names (life, energy, mana), leaves only the
            // additional costs and the cost changes to pay beside it (CR 118.9d); a cast pays one only when it names it
            // (CR 601.2b, 118.9a).
            freeCast = charge.xValue() == 0 && castingCostService.hasAlternativeZeroCostFromBattlefield(
                    gameData, playerId, castFace, sourceZone);
            if (freeCast) {
                price = "{0}";
                pricedMana = "";
            } else if (HandAlternativeCost.isFreeCastId(gameData.announcedAlternativeCostId)) {
                throw new IllegalStateException("The named permanent doesn't let this spell be cast for {0}");
            } else if (CastingCostService.announcesManaPaymentAlternativeCost(gameData)) {
                alternative = namedAlternativeCost(gameData, playerId, castFace, sourceZone);
                if (alternative == null) {
                    throw new IllegalStateException("Cannot pay the alternative cost");
                }
                price = alternative.manaCost() == null ? "{0}" : alternative.manaCost();
                pricedMana = alternative.paidManaCost();
            }
        } else if (alternativePrice != null && CastingCostService.announcesManaPaymentAlternativeCost(gameData)) {
            alternative = namedAlternativeCost(gameData, playerId, castFace, sourceZone);
        }
        String totalMana = (price != null ? price : ownManaCost != null ? ownManaCost : "") + additionalCostsMana;
        // Phyrexian symbols the player chose to pay with life are no longer mana the reductions can
        // remove (CR 601.2b fixes the choice before CR 601.2f totals the cost), so set them aside first.
        ManaCost printedCost = new ManaCost(totalMana.isEmpty() ? "{0}" : totalMana);
        int symbolsPaidByLife = charge.phyrexianLifeCount() == null ? 0
                : Math.max(0, Math.min(charge.phyrexianLifeCount(), printedCost.getPhyrexianManaCount()));
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, spell,
                printedCost.withoutPhyrexianSymbols(symbolsPaidByLife), charge.castTargetIds());
        ManaCost sacrificedCost = alternativePrice == null ? null : alternativePrice.sacrificedCost();
        if (sacrificedCost != null) {
            cost = cost.reducedBy(sacrificedCost);
        }
        int x = cost.hasX() ? charge.xValue() : 0;
        // The total starts from the cost the cast pays, an alternative cost being one (CR 601.2f, 118.9d); the chosen
        // targets' and the additional costs' changes count toward a minimum total cost, and so does a reduction by a
        // sacrificed permanent's mana cost, which the cost above has taken off already.
        int sacrificedMana = sacrificedCost == null ? 0 : sacrificedCost.getManaValue();
        int changeOutsideModifiers = charge.targetingTax() + charge.additionalGenericCost()
                + graveyardGrantCostIncrease(gameData, playerId, charge.castTargetIds()) - charge.costReduction()
                - (alternativePrice == null ? 0 : alternativePrice.genericReduction()) - sacrificedMana;
        String paidManaCost = "{0}".equals(pricedMana) ? "" : pricedMana;
        IntSupplier genericChange = () -> sacrificedMana + (charge.castFaceDown()
                ? castingCostService.getFaceDownTotalCostChange(gameData, playerId, castFace, sourceZone, paidManaCost,
                        changeOutsideModifiers)
                : castingCostService.getTotalCostChange(gameData, playerId, castFace, charge.xValue(), sourceZone,
                        charge.kicked(), charge.collectEvidenceCostPaid(), paidManaCost, changeOutsideModifiers));
        return new PricedMana(cost, genericChange, price, price != null || ownManaCost != null, freeCast, alternative, x,
                symbolsPaidByLife);
    }

    /** The mana an effect lets {@code playerId} pay to cast {@code card} from exile, or {@code null}. */
    private static String exileReplacementManaCost(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        var modifier = gameData.exilePlayCostModifier(card.getId());
        // A copy waiting in exile keeps its cast's replacement cost though it is cast from its creation zone.
        return modifier != null && playerId.equals(modifier.permittedPlayerId())
                && (sourceZone == Zone.EXILE || gameData.findExiledCard(card.getId()) != null)
                ? modifier.replacementManaCost() : null;
    }

    /** The permanent's or permission's alternative cost the cast names; what mana it takes is left to the payment. */
    CastingCostService.AlternativeCostSelection namedAlternativeCost(GameData gameData, UUID playerId, Card card,
                                                                             Zone sourceZone) {
        return castingCostService.namedAlternativeCostSelection(gameData, playerId, card, null, paid -> 0, sourceZone);
    }

    /**
     * Refuses {@code contributions} that tap more creatures or artifacts than {@code convoked} has mana for: each one
     * pays for one mana of the total cost rather than adding mana (CR 702.51a, 702.51b), so one the others leave nothing
     * for can't be tapped, whatever mana its caster has.
     */
    static void requireEachContributionNeeded(Card card, TotalManaCost convoked,
                                                      List<ManaColor> contributions) {
        if (convoked.cost() == null) {
            return;
        }
        for (int i = 0; i < contributions.size(); i++) {
            List<ManaColor> withoutCreature = new ArrayList<>(contributions);
            withoutCreature.remove(i);
            if (convoked.cost().canPayWithConvoke(new ManaPool(), convoked.additionalGeneric(), withoutCreature)) {
                throw new IllegalStateException("Cannot convoke more creatures than the spell's total cost for "
                        + card.getName());
            }
        }
    }

    private record Spent(int manaSpent, int phyrexianManaPaidWithLife) {
    }

    /** {@code playerId}'s payment from their pool for {@code paidFor} ({@link ManaSpendRules#contextFor}). */
    private ManaSpendContext paymentContext(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, paidFor);
    }

    /** {@code playerId}'s payment from their pool for {@code spell}. */
    ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPaidFor.Spell spell) {
        return paymentContext(gameData, playerId, spell);
    }

    /** {@code playerId}'s payment from their pool for casting {@code card}. */
    ManaSpendContext spellContext(GameData gameData, UUID playerId, Card card) {
        return spellContext(gameData, playerId, new ManaPaidFor.Spell(card));
    }

    /**
     * The mana cost printed on {@code card}, restored on the runtime copy after the cost of a chosen mode was set on it;
     * the perpetual stores are keyed apart from it.
     */
    static String printedManaCostOf(Card card) {
        return card.getManaCost();
    }

    /**
     * The colors an {X} may be paid with, one mana of each at most when {@code eachColorOnce}.
     */
    private record XColors(Set<ManaColor> colors, boolean eachColorOnce) {
    }

    /** The colors the {X} of {@code charge} is restricted to, the spell's own or its kicker's, or {@code null}. */
    private static XColors xColorsOf(SpellManaCharge charge, PricedMana priced) {
        if (!priced.cost().hasX()) {
            return null;
        }
        Card castFace = charge.castFace();
        if (castFace.hasXColorRestriction()) {
            return new XColors(castFace.getXColorRestrictions(), false);
        }
        KickerEffect kicker = charge.kicker();
        return kicker != null && kicker.hasXColorRestriction()
                ? new XColors(kicker.xColorRestrictions(), kicker.xUsesEachColorAtMostOnce()) : null;
    }

    /**
     * Pays the mana of {@code charge}'s total cost ({@link #priceMana}) from the caster's pool and with the creatures or
     * artifacts tapped for convoke or improvise, then the life or energy a permanent's or permission's alternative cost
     * takes, and uses up the permission it is cast with. Everything is checked before any of it is paid (CR 601.2h,
     * 734.1). Throws {@link NotEnoughManaException} when the mana falls short.
     */
    private Spent payPricedMana(GameData gameData, UUID playerId, SpellManaCharge charge) {
        PricedMana priced = priceMana(gameData, playerId, charge);
        if (priced == null) {
            return new Spent(0, 0);
        }
        Card spell = charge.spell();
        Zone sourceZone = castSources.costChangeZone(gameData.castSourceOf(playerId), charge.castFace());
        // Every payment made for this spell may spend the restricted mana units it meets, and spends first the mana
        // whose riders fire for it.
        ManaSpendContext spendContext = spellContext(gameData, playerId, paidFor(gameData, playerId, charge));
        // A spell that can't be cast with mana (Hogaak) is paid only by convoke and delve, so floating
        // mana never counts toward its cost.
        ManaPool pool = spell.isRequiresNoMana() ? new ManaPool() : gameData.playerManaPools.get(playerId);
        int before = pool.getTotalAllMana();
        int x = priced.xValue();
        if (x < 0) {
            throw new IllegalStateException("X value cannot be negative");
        }
        // Delve reduces nothing: it pays generic mana of the total cost, a minimum's included (CR 702.66a, 702.66b).
        int additionalCost = priced.genericChange().getAsInt() - charge.delvedMana();
        ManaCost cost = priced.cost();
        List<ManaColor> convoke = charge.convokeContributions();
        if (convoke.size() > cost.getManaValue() - cost.getGenericCost()
                + Math.max(0, cost.getGenericCost() - cost.getUnusedReduction() + additionalCost
                + x * cost.getXSymbolCount())) {
            throw new IllegalStateException("Cannot convoke or improvise more mana than the spell's total cost");
        }
        boolean blackManaLifePaymentPermission = gameQueryService.canPayBlackManaWithLife(gameData, playerId);
        if (blackManaLifePaymentPermission) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        int lifeInsteadOfManaCost = checkNonManaAlternative(gameData, playerId, charge, priced.alternative());

        Spent payment;
        boolean anyTypeApplies = priced.payable() && convoke.isEmpty()
                && !(blackManaLifePaymentPermission && cost.hasPhyrexianMana());
        AnyTypePayment anyType = anyTypeApplies ? anyTypePayment(gameData, playerId, charge, priced, cost) : null;
        if (priced.payable() && spell.isRequiresCreatureMana()) {
            if (!cost.canPayCreatureOnly(pool, spendContext, additionalCost)) {
                throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
            }
            cost.payCreatureOnly(pool, spendContext, additionalCost);
            payment = new Spent(before - pool.getTotalAllMana(), priced.symbolsPaidByLife());
        } else if (priced.payable() && spell.isRequiresBasicLandMana()) {
            if (!cost.canPayBasicLandOnly(pool, spendContext, x, additionalCost)) {
                throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
            }
            cost.payBasicLandOnly(pool, spendContext, x, additionalCost);
            payment = new Spent(before - pool.getTotalAllMana(), priced.symbolsPaidByLife());
        } else if (anyType == AnyTypePayment.PRICE_ONLY) {
            payPriceWithPendingAnyManaType(gameData, playerId, charge, priced, additionalCost, pool, spendContext);
            payment = new Spent(before - pool.getTotalAllMana(), priced.symbolsPaidByLife());
        } else if (anyType == AnyTypePayment.WHOLE_COST) {
            if (!cost.canPayAsGeneric(pool, x, additionalCost)) {
                throw notEnoughSpellMana(gameData, playerId, charge, priced,
                        spendContext.permissions().withAnyMana(AnyManaSpending.ANY_TYPE));
            }
            cost.payAsGeneric(pool, spendContext, x, additionalCost);
            if (gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId)) {
                gameData.markSpellPaidUsingPendingAnyManaType(spell.getId());
            }
            payment = new Spent(before - pool.getTotalAllMana(), priced.symbolsPaidByLife());
        } else {
            payment = payManaAndPhyrexianLife(gameData, playerId, charge, priced, cost, additionalCost, pool,
                    spendContext, lifeInsteadOfManaCost);
        }

        if (priced.freeCast()) {
            castingCostService.consumeFreeCastFromBattlefield(gameData, playerId, charge.castFace(), sourceZone);
        } else {
            castingCostService.discardNextSpellFreeCastPermission(gameData, playerId, charge.castFace());
        }
        payNonManaAlternative(gameData, playerId, charge.castFace(), priced.alternative(), lifeInsteadOfManaCost);
        return payment;
    }

    /** What part of a spell's mana may be paid with mana of any type. */
    private enum AnyTypePayment {
        WHOLE_COST,
        /** The cost the cast pays, but not its additional costs. */
        PRICE_ONLY
    }

    /**
     * The part of the spell's mana that may be paid with mana of any type (Vizier of the Menagerie: the whole cost, paid
     * as generic mana), or {@code null} for none.
     */
    private AnyTypePayment anyTypePayment(GameData gameData, UUID playerId, SpellManaCharge charge, PricedMana priced,
                                          ManaCost cost) {
        Card spell = charge.spell();
        if (castSources.manaSpending(gameData, playerId, gameData.castSourceOf(playerId),
                charge.castFace()) == AnyManaSpending.ANY_TYPE
                && hasColorlessSymbol(gameData, charge.castFace())
                || castingPermissionService.canSpendAnyManaTypeFromBattlefield(gameData, playerId, spell)
                || castingPermissionService.canSpendAnyManaTypeFromCard(spell)) {
            return AnyTypePayment.WHOLE_COST;
        }
        // A purely generic cost is paid with colorless mana without the any-type permission, so the
        // permission is kept for a later spell that actually needs a colored mana conversion.
        boolean ownCostEmpty = priced.price() == null && gameData.baseManaCostOf(charge.castFace()).isEmpty();
        if (!gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId) || ownCostEmpty
                || cost.getColoredCosts().isEmpty()) {
            return null;
        }
        return charge.additionalCostsMana().isEmpty() ? AnyTypePayment.WHOLE_COST : AnyTypePayment.PRICE_ONLY;
    }

    /** What the mana of {@code charge} is paid for, as restricted mana judges it (CR 106.6). */
    private ManaPaidFor.Spell paidFor(GameData gameData, UUID playerId, SpellManaCharge charge) {
        Zone sourceZone = castSources.costChangeZone(gameData.castSourceOf(playerId), charge.castFace());
        return (charge.castFaceDown() ? ManaSpendRules.faceDownSpell(charge.castFace())
                : ManaPaidFor.Spell.of(charge.castFace(), charge.kicked(), charge.xValue()))
                .withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone));
    }

    /**
     * Refuses a payment of {@code charge} the caster hasn't the mana for, spent as {@code permissions} let it, naming
     * what makes it cost more and the mana it takes, with the life it takes besides ({@link ManaDue}); none for a spell
     * no mana can be spent on.
     */
    private NotEnoughManaException notEnoughSpellMana(GameData gameData, UUID playerId, SpellManaCharge charge,
                                                      PricedMana priced, ManaSpendPermissions permissions) {
        ManaDue due = !priced.payable() || charge.spell().isRequiresNoMana() ? null
                : ManaDue.of(manaOwed(gameData, playerId, charge, priced), priced.xValue(),
                        priced.genericChange().getAsInt() - charge.delvedMana(),
                        charge.convokeContributions(), paidFor(gameData, playerId, charge), permissions)
                        .besidesLife(charge.otherLifeOwed() + announcedPhyrexianLife(gameData, playerId, charge, priced)
                                + checkNonManaAlternative(gameData, playerId, charge, priced.alternative()));
        return new NotEnoughManaException(shortOf(gameData, playerId, charge, priced), due);
    }

    /** The life its caster chose to pay for Phyrexian symbols of {@code charge} (CR 601.2b), 0 while they made no choice. */
    private int announcedPhyrexianLife(GameData gameData, UUID playerId, SpellManaCharge charge, PricedMana priced) {
        return charge.phyrexianLifeCount() == null ? 0 : 2 * priced.symbolsPaidByLife()
                + phyrexianLifePayment(gameData, playerId, new ManaPaidFor.Spell(charge.spell()), priced.cost(),
                charge.phyrexianLifeCount() - priced.symbolsPaidByLife(), priced.xValue(), 0);
    }

    /**
     * The cost of {@code priced} with each Phyrexian symbol its caster chose to pay with mana told as the mana it takes
     * (CR 601.2b, 107.4f), the black ones among them while they may pay life for those; with every such symbol still
     * open when they made no choice.
     */
    private ManaCost manaOwed(GameData gameData, UUID playerId, SpellManaCharge charge, PricedMana priced) {
        if (charge.phyrexianLifeCount() == null) {
            return priced.cost();
        }
        ManaCost cost = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                ? priced.cost().withBlackManaAsPhyrexian() : priced.cost();
        return cost.withoutPhyrexianSymbols(charge.phyrexianLifeCount() - priced.symbolsPaidByLife())
                .withPhyrexianSymbolsSettled(0).getFirst();
    }

    /** What a payment of {@code charge} falls short of. */
    private String shortOf(GameData gameData, UUID playerId, SpellManaCharge charge, PricedMana priced) {
        if (charge.spell().isRequiresCreatureMana()) {
            return "Can only spend mana produced by creatures to cast this spell";
        }
        if (charge.spell().isRequiresBasicLandMana()) {
            return "Can only spend mana produced by basic lands to cast this spell";
        }
        if (priced.xValue() > 0) {
            return "Not enough mana to pay for X=" + priced.xValue();
        }
        if (priced.price() == null) {
            if (charge.targetingTax() > 0) {
                return "Not enough mana to pay targeting tax";
            }
            if (charge.additionalGenericCost()
                    + graveyardGrantCostIncrease(gameData, playerId, charge.castTargetIds()) > 0) {
                return "Not enough mana to pay additional generic cost";
            }
            if (!charge.additionalManaCost().isEmpty()) {
                return "Not enough mana to pay additional mana cost";
            }
            if (!charge.escalateManaSuffix().isEmpty()) {
                return "Not enough mana to pay escalate cost";
            }
        }
        return "Not enough mana to pay spell";
    }

    /**
     * Pays {@code cost} with {@code additionalCost} more generic mana, its Phyrexian symbols with mana or life. They are
     * settled first, so colored mana is kept for them before generic costs consume it: without a choice of the player's,
     * mana pays them only where the rest of the cost stays payable, and life does otherwise (playability assumes life is
     * always an option). The whole payment is made on a copy of the pool before any of it is made.
     */
    private Spent payManaAndPhyrexianLife(GameData gameData, UUID playerId, SpellManaCharge charge,
                                                     PricedMana priced, ManaCost cost, int additionalCost, ManaPool pool,
                                                     ManaSpendContext spendContext, int lifeInsteadOfManaCost) {
        XColors xColors = xColorsOf(charge, priced);
        int x = priced.xValue();
        List<ManaColor> convoke = charge.convokeContributions();
        if (!priced.payable() || !canPayBesidesPhyrexian(cost, pool, spendContext, x, additionalCost, xColors, convoke)
                || cost.hasPhyrexianMana() && charge.phyrexianLifeCount() != null
                && !canPayBesidesPhyrexian(manaOwed(gameData, playerId, charge, priced), pool, spendContext, x,
                additionalCost, xColors, convoke)) {
            throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
        }
        // A payment made outside a cast opens a scope of its own for the passes below to price through.
        boolean ownCostScope = gameData.castInProgress == null;
        if (ownCostScope) {
            gameData.castInProgress = new CastCostScope();
        }
        int costModifierOffset = gameData.castInProgress.minimumManaOffset;
        ManaPool preview = pool;
        int lifeCost = 0;
        try {
            for (int pass = 0; pass < 3; pass++) {
                preview = pool.copy();
                lifeCost = payPhyrexianSymbols(cost, preview, spendContext, charge, priced, additionalCost);
                // Life paid for Phyrexian mana isn't mana, so a minimum-total-cost effect (Trinisphere) must be
                // satisfied by other mana: re-derive the cost modifier with those symbols removed and settle
                // any change in how many symbols the player pays with life.
                int lifeOffset = costModifierOffset - lifeCost / 2;
                if (lifeOffset == gameData.castInProgress.minimumManaOffset) {
                    break;
                }
                gameData.castInProgress.minimumManaOffset = lifeOffset;
                additionalCost = priced.genericChange().getAsInt() - charge.delvedMana();
            }
        } finally {
            gameData.castInProgress.minimumManaOffset = costModifierOffset;
            if (ownCostScope) {
                gameData.castInProgress = null;
            }
        }
        if (lifeCost > 0 && (gameData.getLife(playerId) < lifeCost + charge.otherLifeOwed() + lifeInsteadOfManaCost
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Cannot pay life for Phyrexian mana");
        }
        if (cost.hasPhyrexianMana()
                && !canPayBesidesPhyrexian(cost, preview, spendContext, x, additionalCost, xColors, convoke)) {
            throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
        }

        int before = pool.getTotalAllMana();
        lifeCost = payPhyrexianSymbols(cost, pool, spendContext, charge, priced, additionalCost);
        if (xColors != null) {
            EnumMap<ManaColor, Integer> spentOnX = payWithRestrictedX(cost, pool, spendContext, x, additionalCost,
                    xColors, convoke);
            if (charge.castFace().hasXColorRestriction()) {
                gameData.setSpellCastManaSpentOnX(charge.castFace().getId(), spentOnX);
            }
        } else if (!convoke.isEmpty()) {
            // X is part of the generic demand convoke can help pay (Chord of Calling).
            cost.payWithConvoke(pool, spendContext, additionalCost + x * cost.getXSymbolCount(), convoke);
        } else {
            cost.pay(pool, spendContext, x, additionalCost);
        }
        if (lifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, lifeCost, "Phyrexian mana");
        }
        // A creature tapped for convoke pays for the spell rather than mana being paid, so it adds no mana spent
        // (CR 702.51a).
        return new Spent(before - pool.getTotalAllMana(), lifeCost / 2);
    }

    /**
     * Settles the Phyrexian symbols of {@code cost} with mana of {@code pool} and returns the life the rest of them and
     * those set aside take.
     */
    private static int payPhyrexianSymbols(ManaCost cost, ManaPool pool, ManaSpendContext spendContext,
                                           SpellManaCharge charge, PricedMana priced, int additionalCost) {
        int life = 2 * priced.symbolsPaidByLife();
        if (!cost.hasPhyrexianMana()) {
            return life;
        }
        return life + (charge.phyrexianLifeCount() != null
                ? cost.payPhyrexianMana(pool, spendContext, charge.phyrexianLifeCount() - priced.symbolsPaidByLife())
                : cost.payPhyrexianManaAuto(pool, spendContext, priced.xValue() + additionalCost));
    }

    /** Whether {@code pool} and {@code convoke} pay {@code cost}, its Phyrexian symbols left out. */
    private static boolean canPayBesidesPhyrexian(ManaCost cost, ManaPool pool, ManaSpendContext spendContext, int x,
                                                  int additionalCost, XColors xColors, List<ManaColor> convoke) {
        if (xColors != null) {
            return convoke.isEmpty()
                    ? cost.canPay(pool, spendContext, x, xColors.colors(), additionalCost, xColors.eachColorOnce())
                    : restrictedXMana(cost, pool, spendContext, x, additionalCost, xColors, convoke) >= 0;
        }
        return convoke.isEmpty() ? cost.canPay(pool, spendContext, x, additionalCost)
                : cost.canPayWithConvoke(pool, spendContext, additionalCost + x * cost.getXSymbolCount(), convoke);
    }

    /** Pays {@code cost}, whose {X} takes only mana of {@code xColors}, and returns the mana spent on X by color. */
    private static EnumMap<ManaColor, Integer> payWithRestrictedX(ManaCost cost, ManaPool pool,
                                                                  ManaSpendContext spendContext, int x,
                                                                  int additionalCost, XColors xColors,
                                                                  List<ManaColor> convoke) {
        if (convoke.isEmpty()) {
            return cost.pay(pool, spendContext, x, xColors.colors(), additionalCost, xColors.eachColorOnce());
        }
        int xMana = restrictedXMana(cost, pool, spendContext, x, additionalCost, xColors, convoke);
        EnumMap<ManaColor, Integer> spentOnX = xMana == 0 ? new EnumMap<>(ManaColor.class)
                : new ManaCost("{X}").pay(pool, spendContext, xMana, xColors.colors(), 0, xColors.eachColorOnce());
        cost.payWithConvoke(pool, spendContext, additionalCost + xManaOwed(cost, x, additionalCost) - xMana, convoke);
        return spentOnX;
    }

    /**
     * How much of the {X} of {@code cost} mana of {@code xColors} pays beside {@code convoke}, whose creatures and
     * artifacts pay its generic mana, the {X}'s included, without any mana being spent (CR 702.51a): as much as can be,
     * or -1 when {@code pool} can't pay the cost with them.
     */
    private static int restrictedXMana(ManaCost cost, ManaPool pool, ManaSpendContext spendContext, int x,
                                       int additionalCost, XColors xColors, List<ManaColor> convoke) {
        int owed = xManaOwed(cost, x, additionalCost);
        int besidesX = cost.getManaValue() - cost.getGenericCost()
                + Math.max(0, cost.getGenericCost() - cost.getUnusedReduction() + additionalCost);
        ManaCost xCost = new ManaCost("{X}");
        for (int tapped = Math.max(0, convoke.size() - besidesX); tapped <= Math.min(owed, convoke.size()); tapped++) {
            ManaPool preview = pool.copy();
            int xMana = owed - tapped;
            if (xMana > 0) {
                if (!xCost.canPay(preview, spendContext, xMana, xColors.colors(), 0, xColors.eachColorOnce())) {
                    continue;
                }
                xCost.pay(preview, spendContext, xMana, xColors.colors(), 0, xColors.eachColorOnce());
            }
            if (cost.canPayWithConvoke(preview, spendContext, additionalCost + tapped, convoke)) {
                return xMana;
            }
        }
        return -1;
    }

    /** The generic mana the {X} of {@code cost} comes to, less the reductions the rest of its generic mana leaves. */
    private static int xManaOwed(ManaCost cost, int x, int additionalCost) {
        return Math.max(0, x * cost.getXSymbolCount()
                - Math.max(0, cost.getUnusedReduction() - cost.getGenericCost() - additionalCost));
    }

    /**
     * Pays a spell whose caster may spend mana of any type on the cost it is cast for but not on its additional costs
     * ({@link AnyTypePayment#PRICE_ONLY}).
     */
    private void payPriceWithPendingAnyManaType(GameData gameData, UUID playerId, SpellManaCharge charge,
                                                PricedMana priced, int additionalCost, ManaPool pool,
                                                ManaSpendContext spendContext) {
        Card spell = charge.spell();
        String price = priced.price() != null ? priced.price() : gameData.baseManaCostOf(charge.castFace());
        ManaCost priceCost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, spell, new ManaCost(price));
        if (charge.price() != null) {
            priceCost = priceCost.reducedBy(charge.price().sacrificedCost());
        }
        ManaCost additionalCosts = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, spell, new ManaCost(charge.additionalCostsMana()));
        int priceX = priceCost.hasX() ? priced.xValue() : 0;
        // A reduction the price's generic mana has no room for comes off the additional costs' (CR 601.2f).
        int unusedReduction = Math.max(0, priceCost.getUnusedReduction() - priceCost.getGenericCost()
                - priceX * priceCost.getXSymbolCount() - additionalCost);
        ManaPool preview = pool.copy();
        if (!additionalCosts.canPay(preview, spendContext, priced.xValue(), -unusedReduction)) {
            throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
        }
        additionalCosts.pay(preview, spendContext, priced.xValue(), -unusedReduction);
        if (!priceCost.canPayAsGeneric(preview, priceX, additionalCost)) {
            throw notEnoughSpellMana(gameData, playerId, charge, priced, spendContext.permissions());
        }
        additionalCosts.pay(pool, spendContext, priced.xValue(), -unusedReduction);
        priceCost.payAsGeneric(pool, spendContext, priceX, additionalCost);
        gameData.markSpellPaidUsingPendingAnyManaType(spell.getId());
    }

    /**
     * Checks the life or energy {@code alternative}, a permanent's or permission's alternative cost, takes rather than
     * mana, and returns that life, 0 for none.
     */
    private int checkNonManaAlternative(GameData gameData, UUID playerId, SpellManaCharge charge,
                                        CastingCostService.AlternativeCostSelection alternative) {
        if (alternative == null || !(alternative.nonManaCost() instanceof AlternativeSpellCost cost)) {
            return 0;
        }
        return switch (cost.kind()) {
            case PAY_ENERGY -> {
                if (gameData.playerEnergyCounters.getOrDefault(playerId, 0) < cost.fixedAmount()) {
                    throw new IllegalStateException("Not enough energy to pay alternative spell cost");
                }
                yield 0;
            }
            case PAY_LIFE_EQUAL_TO_SPELL_MANA_VALUE -> {
                int life = gameData.manaValueOf(charge.castFace());
                if (life > 0 && gameData.getLife(playerId) < life + charge.otherLifeOwed()) {
                    throw new IllegalStateException("Not enough life to pay the spell's costs");
                }
                yield life;
            }
        };
    }

    /** Pays the life or energy of {@code alternative} and uses it up for the turn when it applies once each turn. */
    private void payNonManaAlternative(GameData gameData, UUID playerId, Card card,
                                       CastingCostService.AlternativeCostSelection alternative, int life) {
        if (alternative == null) {
            return;
        }
        if (life > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, life, card.getName());
        }
        if (alternative.nonManaCost() instanceof AlternativeSpellCost cost
                && cost.kind() == AlternativeSpellCost.Kind.PAY_ENERGY) {
            gameData.setPlayerEnergyCounters(playerId,
                    gameData.playerEnergyCounters.getOrDefault(playerId, 0) - cost.fixedAmount());
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName
                    .getOrDefault(playerId, "Player") + " pays " + cost.fixedAmount()
                    + " energy counter(s) to cast " + card.getName() + "."));
        }
        castingCostService.consumeAlternativeCost(alternative, gameData);
    }

    private boolean targetsCreatureControlledBy(GameData gameData, UUID controllerId,
                                                 UUID targetId, List<UUID> targetIds) {
        List<UUID> allTargets = new ArrayList<>();
        if (targetId != null) {
            allTargets.add(targetId);
        }
        if (targetIds != null) {
            allTargets.addAll(targetIds);
        }
        return allTargets.stream().anyMatch(candidateId -> {
            Permanent target = gameQueryService.findPermanentById(gameData, candidateId);
            return target != null
                    && gameQueryService.isCreature(gameData, target)
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, candidateId));
        });
    }
}
