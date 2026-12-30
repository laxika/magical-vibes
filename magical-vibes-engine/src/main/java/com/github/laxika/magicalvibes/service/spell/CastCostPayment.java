package com.github.laxika.magicalvibes.service.spell;

import java.util.Collections;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.SacrificedPermanent;
import com.github.laxika.magicalvibes.service.cost.CasualtyCostHandler;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastAssist;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeInsteadOfCommanderTaxEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;

/**
 * Pays a validated cast's total cost (CR 601.2h): asks what has to be answered before anything is paid, then pays the
 * mana, the alternative and additional costs, the kicker, buyback and splices, and last the costs with random elements
 * or library cards, and records what they left for the spell.
 */
@Service
@RequiredArgsConstructor
public class CastCostPayment {

    private final CastSources castSources;
    private final SpellManaPayment spellManaPayment;
    private final PrePaymentQuestions prePaymentQuestions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final CostHandlerRegistry costHandlerRegistry;
    private final OptionCosts optionCosts;
    private final LifeSupport lifeSupport;
    /** The sacrifice costs' payment action, which sacrifices the permanents a spell's costs name. */
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private PermanentSacrificePaymentSupport permanentSacrificePaymentSupport;
    /** The counter costs' payment action, which removes the counters a casting cost or cost reduction names. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private CounterPaymentSupport counterPaymentSupport;

    void validateCasualtyPayments(GameData gameData, Player player, Card card,
                                          List<Integer> casualtyValues, List<UUID> casualtyCreatureIds,
                                          List<UUID> convokeCreatureIds,
                                          List<UUID> conspireCreatureIds,
                                          List<UUID> alternateCostSacrificePermanentIds,
                                          List<UUID> imposedSacrificePermanentIds,
                                          List<UUID> additionalCostPermanentIds) {
        if (casualtyCreatureIds.isEmpty()) return;
        if (casualtyValues.isEmpty() || casualtyCreatureIds.size() > casualtyValues.size()) {
            throw new IllegalStateException("This spell has no matching casualty cost");
        }
        if (casualtyCreatureIds.stream().anyMatch(Objects::isNull)
                || casualtyCreatureIds.stream().distinct().count() != casualtyCreatureIds.size()) {
            throw new IllegalStateException("Casualty requires different creatures");
        }
        Set<UUID> alreadyUsed = new HashSet<>();
        alreadyUsed.addAll(convokeCreatureIds);
        alreadyUsed.addAll(conspireCreatureIds);
        alreadyUsed.addAll(alternateCostSacrificePermanentIds);
        alreadyUsed.addAll(imposedSacrificePermanentIds);
        alreadyUsed.addAll(additionalCostPermanentIds);
        if (casualtyCreatureIds.stream().anyMatch(alreadyUsed::contains)) {
            throw new IllegalStateException("A casualty creature cannot pay another cast cost");
        }
        if (!gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
            throw new IllegalStateException("You can't sacrifice creatures to pay costs");
        }
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            int requiredPower = casualtyValues.get(i);
            UUID creatureId = casualtyCreatureIds.get(i);
            additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card, creatureId,
                    "a creature with power " + requiredPower,
                    permanent -> gameQueryService.isCreature(gameData, permanent)
                            && gameQueryService.getEffectivePower(gameData, permanent) >= requiredPower);
        }
    }

    private void payCasualtyCosts(GameData gameData, Player player, Card card,
                                  List<Integer> casualtyValues, List<UUID> casualtyCreatureIds) {
        CostContext context = CostContext.spellCast(gameData, player, card);
        CasualtyCostHandler handler = (CasualtyCostHandler) costHandlerRegistry.handlerFor(
                new CasualtyCost(0, true));
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            int requiredPower = casualtyValues.get(i);
            GameActionException.throwIfPresent(handler.check(context, new CasualtyCost(0, true), requiredPower,
                    CostObjects.permanents(List.of(casualtyCreatureIds.get(i)))));
        }
        sacrificeIdsForSpellCost(gameData, player, card, casualtyCreatureIds);
    }

    /**
     * Once a cast's costs are validated and before any is paid, stops it to ask for the order of the replacements of the
     * counters its additional cost puts on a creature, when the order changes how many are put (CR 616.1, 601.2h); it is
     * cast again with the counters the order leaves ({@link CastRequest#costCounters()}). Not asked by a cast that has
     * already paid something, which can't be made again.
     */
    private void askCostCounterOrderFirst(GameData gameData, Player player, Card card, CastStartState castStart,
                                          CastRequest request,
                                          List<AdditionalCosts.Owed> owedCosts) {
        if (request.costCounters() != null || !castStart.equals(CastStartState.of(gameData, player.getId()))) {
            return;
        }
        CostContext context = CostContext.spellCast(gameData, player, card);
        List<ChoiceContext.PlannedCounters> counters = owedCosts.stream()
                .flatMap(owed -> costHandlerRegistry.handlerFor(owed.chosen().cost()).countersPut(context,
                        owed.chosen().cost(), owed.xValue(), owed.chosen().objects()).stream()).toList();
        if (counterPaymentSupport.orderMatters(gameData, counters)) {
            throw new CastStepStop(request, cast -> counterPaymentSupport.askOrder(gameData, counters,
                    new ChoiceContext.AfterPlannedCounters.CastCost(cast)));
        }
    }

    /** Logs the mana paid with the spell's total cost for each of its "[A] or [B]" additional costs. */
    private void logAdditionalCostMana(GameData gameData, Player player, Card card, AdditionalCosts costs) {
        for (AdditionalCosts.Part part : costs.parts()) {
            if (part.chosenFrom() != null && part.cost() instanceof PayManaCost mana && !mana.manaCost().isEmpty()) {
                logAdditionalManaPayment(gameData, player, card, mana.manaCost());
            }
        }
    }

    private void logAdditionalManaPayment(GameData gameData, Player player, Card card, String manaCost) {
        gameLogService.append(gameData, GameLog.builder()
                .text(player.getUsername() + " pays " + manaCost + " for ")
                .card(card)
                .text(".")
                .build());
    }

    /**
     * Checks and pays a spell's total cost (CR 601.2f, 601.2h), for a permanent spell and an instant or sorcery alike:
     * the target-based cost reduction, then every non-mana additional, splice, kicker and buyback cost up front, so an
     * unpayable one stops the cast before anything is paid; then asks which permanents its costs sacrifice, checks and
     * prices waterbend and the sacrifice and counter cost reductions, checks delve against the total cost they leave,
     * snapshots the pool for converge, sunburst and the colors spent, pays the alternative or mana cost, then kicker,
     * buyback and splice; only then the assistance and waterbend taps, the cost reductions' sacrifices and counter
     * removals and a commander tax paid with life, so a cast its mana can't pay is reversed with none of them paid (CR
     * 734.1); then the additional costs, casualty, the repeatable costs, behold, the per-target life cost, the imposed
     * sacrifice tax, the targeting life tax and the source permission's costs, records converge and the colors spent,
     * defers the cast-cost triggers and restores a modal spell's printed mana cost.
     *
     * <p>The phyrexian life and the alternative cost's sacrificed toughness of the payment are 0, and its beheld card
     * {@code null}, for a cast that paid none.
     */
    CastPayment payTotalCost(CastContext ctx, CastOrigin origin, CostReductionChoice costReduction,
            AlternativeCostChoice alternative, CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
            CastTargets targets, TotalCost totalCost, Assistance assistance, Prepayment prepayment) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        List<UUID> imposedSacrificePermanentIds = ctx.imposedSacrificePermanentIds() == null ? List.of()
                : ctx.imposedSacrificePermanentIds();
        boolean buyback = ctx.buyback();
        boolean waterbendPaid = ctx.waterbendPaid();
        CastAssistanceTaps assistanceTaps = ctx.assistanceTaps();
        CastStartState castStart = origin.castStart();
        Zone castSourceZone = origin.castSourceZone();
        int handCostIndex = origin.handCostIndex();
        List<UUID> costReductionSacrificeIds = costReduction.costReductionSacrificeIds();
        Card sacrificeReductionFace = costReduction.sacrificeReductionFace();
        boolean hasSacrificeForCostReduction = costReduction.hasSacrificeForCostReduction();
        RemoveCountersForCostReductionEffect counterCostReductionEffect = costReduction.counterCostReductionEffect();
        boolean hasCounterRemovalForCostReduction = costReduction.hasCounterRemovalForCostReduction();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean castingFaceDown = face.castingFaceDown();
        SourceCastUse sourceUse = face.sourceUse();
        final Card card = prepared.card();
        final String printedManaCost = prepared.printedManaCost();
        AlternateHandCast alternateHandCast = prepared.alternateHandCast();
        int effectiveXValue = choices.effectiveXValue();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        List<Integer> casualtyValues = choices.casualtyValues();
        List<UUID> casualtyCreatureIds = choices.casualtyCreatureIds();
        List<SpliceEffect> pendingSpliceCosts = choices.pendingSpliceCosts();
        List<ChosenCost> spliceCosts = choices.spliceCosts();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        int targetingLifeTax = totalCost.targetingLifeTax();
        CastCosts.OptionalCosts optionalCosts = prepayment.optionalCosts();
        int stackBeforeCastingCosts = prepayment.stackBeforeCastingCosts();
        int resolvedXValue = effectiveXValue;
        List<UUID> costReductionTargetIds = !targetIds.isEmpty() ? targetIds
                : (targetId != null ? List.of(targetId) : List.of());
        int perTargetLifeCost = card.getAdditionalLifeCostPerTarget() * costReductionTargetIds.size();
        if (perTargetLifeCost > 0 && (perTargetLifeCost > gameData.getLife(playerId)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId))) {
            throw new IllegalStateException("Not enough life to pay the per-target life cost");
        }
        // CR 601.2h: a cast either completes or leaves the game state untouched — reject an
        // unpayable non-mana additional cost up front, before any cost is consumed. A throw
        // later in the pay chain would keep the mana (and costs) already paid.
        KickerEffect kickerEffect = kickerPaidByCaster(ctx, card);
        int collectEvidenceMinimumManaValue = additionalSpellCostService
                .resolveCollectEvidenceMinimumManaValue(gameData,
                        additionalCosts.find(CollectEvidenceCost.class).orElse(null), targetId, targetIds);
        requireFlashAdditionalCost(gameData, player, card, additionalCosts);
        CostContext context = CostContext.spellCast(gameData, player, card);
        List<AdditionalCosts.Owed> owedCosts = additionalSpellCostService.owedCosts(gameData, card, additionalCosts,
                effectiveXValue, choices.escalateModeCount(), collectEvidenceMinimumManaValue);
        additionalSpellCostService.validateAll(gameData, player, card, additionalCosts, owedCosts,
                additionalCosts.find(TieredManaCost.class).isPresent() ? choices.modeEncoding() : effectiveXValue,
                choices.escalateModeCount(), ctx.beholdChosenSubtype());
        GameActionException.throwIfPresent(optionCosts.checkEachPaysOnce(context,
                AdditionalCosts.Owed.chosen(owedCosts)));
        AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject =
                additionalCosts.find(ChooseCreatureOrWarpedCardCost.class).isEmpty() ? null
                        : additionalSpellCostService.chosenCreatureOrWarpedCard(gameData,
                        additionalCosts.objectsOf(ChooseCreatureOrWarpedCardCost.class));
        // CR 708.4: a cost counted from the spell's mana symbols sees only the face-down spell, which has none.
        Card imposedTaxCard = castingFaceDown ? CastingPermissionService.faceDownSpellCharacteristics(card) : card;
        Optional<SacrificePermanentCost> imposedSacrifice =
                castingCostService.imposedSacrificeForSpell(gameData, imposedTaxCard);
        CostObjects imposedSacrifices = CostObjects.permanents(
                imposedSacrificePermanentIds != null ? imposedSacrificePermanentIds : List.of());
        imposedSacrifice.ifPresent(imposed -> checkCost(context, imposed, 0, imposedSacrifices));
        GameActionException.throwIfPresent(optionCosts.check(context, spliceCosts, 0));
        GameActionException.throwIfPresent(optionCosts.check(context, optionalCosts.all(), 0));
        AlternateHandCast alternateCostPaid = usingAlternateCost && !usingBestowCost
                && !usingGrantedDiscardAlternativeCost && !usingCollectEvidenceAlternativeCost ? alternateHandCast : null;
        // The costs of its kicker, buyback and repeated payments, of the cards spliced onto it, and of the way the spell
        // is cast: its alternative cost and its permission.
        List<ChosenCost> castWayCosts = new ArrayList<>(optionalCosts.all());
        castWayCosts.addAll(spliceCosts);
        if (alternateCostPaid != null) {
            castWayCosts.addAll(alternativeObjects.costs());
        }
        castWayCosts.addAll(sourceUse.costs());
        // Every life payment but those of the mana cost, which the mana payment settles with the life they leave.
        List<Integer> lifePayments = castLifePayments(gameData, player, card, owedCosts, resolvedXValue, castWayCosts,
                perTargetLifeCost, targetingLifeTax);
        SpellManaCharge manaCharge = assistance.manaCharge().withOtherLifeOwed(
                requireLifeForPayments(gameData, playerId, card, lifePayments,
                        origin.commandCast() ? commanderTaxLife(gameData, playerId, card) : 0));
        askCostCounterOrderFirst(gameData, player, card, castStart, ctx.request(), owedCosts);

        askCastCostSacrificesFirst(gameData, player, castStart, castCostSacrificeIds(context, owedCosts,
                hasSacrificeForCostReduction ? costReductionSacrificeIds : List.of(),
                castWayCosts, casualtyCreatureIds,
                imposedSacrifice.isPresent() ? imposedSacrifices.permanentIds() : List.of()),
                lifePayments.size() + spellManaPayment.manaLifePayments(gameData, playerId, manaCharge));
        // The waterbend taps, the sacrifices and the counter removals that reduce the cost are checked and priced now
        // but paid only once the mana is: a cast its mana can't pay is reversed with none of them paid (CR 601.2h,
        // 734.1), and its total cost is locked in before any of them changes the game (CR 601.2f).
        Optional<WaterbendCost> waterbendCost = paidWaterbendCost(additionalCosts, waterbendPaid);
        CostObjects waterbendTaps = waterbendCost.isPresent() ? additionalCosts.objectsOf(WaterbendCost.class)
                : CostObjects.NONE;
        waterbendCost.ifPresent(cost -> checkCost(context, cost, effectiveXValue, waterbendTaps));
        List<ManaColor> convokeContributions = spellManaPayment.appendManaContributions(
                manaCharge.convokeContributions(),
                java.util.Collections.nCopies(waterbendTaps.permanentIds().size(), null));
        manaCharge = manaCharge.withConvoke(convokeContributions);

        List<Permanent> costReductionSacrifices = hasSacrificeForCostReduction
                ? validateSacrificeCreaturesForCostReduction(
                        gameData, player, sacrificeReductionFace, costReductionSacrificeIds)
                : List.of();
        int sacrificeCostReduction = hasSacrificeForCostReduction
                ? (int) costReductionSacrifices.stream().distinct().count()
                        * sacrificeCreaturesForCostReductionEffect(sacrificeReductionFace).reductionPerCreature()
                : 0;
        int counterCostReduction = 0;
        if (hasCounterRemovalForCostReduction) {
            counterCostReduction = removeCountersForCostReduction(
                    gameData, player, card, counterCostReductionEffect, costReductionSacrificeIds);
        }
        manaCharge = manaCharge.reducedBy(sacrificeCostReduction + counterCostReduction);
        if (additionalCosts.find(DelveCost.class).isPresent()) {
            // Checked against the total cost as every reduction leaves it, which delve pays a part of (CR 702.66b).
            SpellManaPayment.TotalManaCost totalMana = spellManaPayment.totalManaCost(gameData, playerId, manaCharge);
            manaCharge = manaCharge.withDelvedMana(checkDelve(additionalCosts.objectsOf(DelveCost.class),
                    castingCostService.maximumDelveReduction(
                            gameData, playerId, card, totalMana.cost(), totalMana.additionalGeneric())));
        }
        // Converge: the pool before payment, so the number of distinct colors spent can be counted after it and carried
        // as the stack entry's X, which the spell's effects and a permanent's enters abilities read.
        java.util.EnumMap<ManaColor, Integer> convergeSnapshot = needsConvergeValue(gameData, card)
                ? gameData.playerManaPools.get(playerId).getColoredManaTotals() : null;
        // Keep the distinct colored payment available to spell-cast triggers such as
        // Magmablood Archaic, even when the spell itself has no condition on a color spent.
        java.util.EnumMap<ManaColor, Integer> colorsSpentSnapshot =
                gameData.playerManaPools.get(playerId).getAllManaTotals();
        int alternateCostSacrificedToughness = usingAlternateCost
                ? computeAlternateCostSacrificedToughness(
                        gameData, alternateHandCast, alternativeObjects.sacrifices())
                : 0;
        Integer webSlingingReturnedCreatureManaValue = prepared.castUsingWebSlinging()
                ? returnedPermanentManaValue(gameData, playerId, alternateHandCast, alternativeObjects.returns()) : null;
        // All the mana of the total cost, whichever cost the spell is cast for, is one payment (CR 601.2f, 118.9d).
        int phyrexianManaPaidWithLife;
        try {
            phyrexianManaPaidWithLife = spellManaPayment.paySpellManaCost(gameData, playerId, manaCharge);
        } catch (NotEnoughManaException e) {
            // The mana side of an "[A] or [B]" cost is what the caster could have paid otherwise.
            throw additionalCosts.unpaidSideMessage(card)
                    .map(message -> new NotEnoughManaException(message, e.manaDue())).orElse(e);
        }
        logAdditionalCostMana(gameData, player, card, additionalCosts);
        if (usingAlternateCost) {
            payAlternativeCost(ctx, origin, alternative, face, prepared, choices, resolvedXValue);
        }
        if (kicked && kickerEffect != null) {
            if (kickerEffect.assist() && ctx.request().assist() != null) {
                // Paid already, by the player who assists (playAssisted).
                gameData.addSpellCastManaSpent(card.getId(), Math.max(0, ctx.request().assist().mana()));
            }
            payKickerCosts(context, optionalCosts.kicker());
        }
        optionCosts.pay(context, optionalCosts.buyback().stream()
                .filter(chosen -> !(chosen.cost() instanceof DiscardRandomCardCost)).toList(), 0);
        optionCosts.pay(context, spliceCosts, 0);
        // The convoke, improvise, conspire and waterbend taps and the cost reductions' sacrifices and counter removals
        // are paid once the mana is: a cast its mana can't pay is reversed with none of them paid (CR 734.1).
        assistanceTaps.complete(gameData);
        waterbendCost.ifPresent(cost -> payCost(context, cost, effectiveXValue, waterbendTaps));
        if (hasSacrificeForCostReduction) {
            sacrificeForSpellCost(gameData, player, card, costReductionSacrifices);
        }
        if (hasCounterRemovalForCostReduction) {
            payRemoveCountersForCostReduction(gameData, player, card, counterCostReductionEffect,
                    costReductionSacrificeIds);
        }
        if (origin.commandCast()) {
            payCommanderTaxWithLife(gameData, playerId, card);
        }
        AdditionalCostPayment additionalCostPayment = payAdditionalCosts(context, owedCosts, resolvedXValue);
        // An additional cost may set X (a sacrificed permanent's mana value, the number of cards exiled).
        resolvedXValue = additionalCostPayment.resolvedXValue;
        int casualtyCopies = payCasualty(gameData, player, card, casualtyValues, casualtyCreatureIds, castSourceZone);
        optionCosts.pay(context, optionalCosts.repeated(), 0);
        payPerTargetLifeCost(gameData, player, card, perTargetLifeCost);
        imposedSacrifice.ifPresent(imposed -> payCost(context, imposed, 0, imposedSacrifices));
        payTargetingLifeCost(gameData, player, card, targetingLifeTax);
        paySourcePermissionCosts(gameData, player, card, sourceUse, resolvedXValue);
        payLastCosts(context, owedCosts, optionalCosts.buyback());
        resolvedXValue = recordManaSpent(gameData, playerId, card, convergeSnapshot, colorsSpentSnapshot,
                resolvedXValue);
        deferSpellCastCostTriggers(gameData, stackBeforeCastingCosts);
        if (choices.preservePrintedModeManaCost()) card.setManaCost(printedManaCost);
        return new CastPayment(additionalCostPayment, kickerEffect, waterbendCost.isPresent(), chosenObject,
                phyrexianManaPaidWithLife, alternateCostSacrificedToughness, webSlingingReturnedCreatureManaValue,
                resolvedXValue, casualtyCopies);
    }

    /** Whether the spell's X is its converge count: it has converge and no {X} in its mana cost. */
    private static boolean needsConvergeValue(GameData gameData, Card card) {
        return EffectResolution.hasConvergeEffect(card)
                && (gameData.manaCostOf(card) == null || !gameData.manaCostOf(card).hasX());
    }

    /**
     * Pays what the alternative cost the spell is cast for takes besides mana, which the spell's one mana payment has
     * paid: a granted discard, collecting evidence or the parts of the card's own alternative cost.
     */
    private void payAlternativeCost(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
            CastFaceChoice face, PreparedSpell prepared, SpellChoices choices, int resolvedXValue) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        final Card card = prepared.card();
        if (alternative.usingGrantedDiscardAlternativeCost()) {
            optionCosts.pay(CostContext.spellCast(gameData, player, choices.castFace()), alternativeObjects.costs(), 0);
            return;
        }
        if (alternative.usingCollectEvidenceAlternativeCost()) {
            optionCosts.pay(CostContext.spellCast(gameData, player, card), alternativeObjects.costs(), 0);
            return;
        }
        CastingOption paid = alternative.usingBestowCost()
                ? choices.castFace().getCastingOption(BestowCast.class).orElse(null) : prepared.alternateHandCast();
        String mana = paid == null ? null : paid.manaCostString();
        if (mana != null) {
            String payment = player.getUsername() + " pays " + mana + " for ";
            // CR 708.4: a morph card cast for this cost is face down already, though not on the stack yet.
            gameLogService.append(gameData, face.castingFaceDown()
                    ? GameLog.text(payment + StackEntry.FACE_DOWN_SPELL + ".")
                    : GameLog.textCardText(payment, card, "."));
        }
        if (!alternative.usingBestowCost()) {
            optionCosts.pay(CostContext.spellCast(gameData, player, card), alternativeObjects.costs(), resolvedXValue);
        }
    }

    /**
     * Records the colors and mana spent on the spell, from the pool snapshots taken before its mana was paid, and
     * returns the X its stack entry carries: the converge count when it has converge and its mana cost has no {X}
     * ({@code convergeSnapshot} is then given), or the mana spent where the card deals damage equal to it, else
     * {@code resolvedXValue}.
     */
    private int recordManaSpent(GameData gameData, UUID playerId, Card card,
                                java.util.EnumMap<ManaColor, Integer> convergeSnapshot,
                                java.util.EnumMap<ManaColor, Integer> colorsSpentSnapshot, int resolvedXValue) {
        if (convergeSnapshot != null) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            resolvedXValue = ManaPool.countDistinctColoredManaSpent(convergeSnapshot, pool.getColoredManaTotals());
        }
        if (colorsSpentSnapshot != null) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            gameData.setSpellCastColorsSpent(card.getId(), ManaPool.coloredManaColorsSpent(
                    colorsSpentSnapshot, pool.getColoredManaTotals()));
            gameData.setSpellCastManaSpentByColor(card.getId(), ManaPool.manaSpentByColorIncludingColorless(
                    colorsSpentSnapshot, pool.getAllManaTotals()));
        }
        if (EffectResolution.hasManaSpentToCastDamageEffect(card)) {
            resolvedXValue = gameData.getSpellCastManaSpent(card.getId());
        }
        return resolvedXValue;
    }

    /**
     * Checks the number of cards {@code delved} exiles against {@code maximumDelveReduction}, the most generic mana
     * delve may pay (CR 702.66a), and returns the generic mana they pay.
     */
    private static int checkDelve(CostObjects delved, int maximumDelveReduction) {
        int reduction = delved.graveyardCards().size();
        if (reduction > maximumDelveReduction) {
            throw new IllegalStateException("Cannot exile more cards for delve than the spell's generic cost");
        }
        return reduction;
    }

    /**
     * Pays the spell's casualty costs and returns how many copies the paid casualty abilities still active on the spell
     * create.
     */
    private int payCasualty(GameData gameData, Player player, Card card, List<Integer> casualtyValues,
                             List<UUID> casualtyCreatureIds, Zone castSourceZone) {
        UUID playerId = player.getId();
        payCasualtyCosts(gameData, player, card, casualtyValues, casualtyCreatureIds);
        if (casualtyCreatureIds.isEmpty()) {
            return 0;
        }
        List<Integer> remainingCasualtyValues = new ArrayList<>(castingCostService.spellCastingAbilityGrantValues(
                gameData, playerId, card, Keyword.CASUALTY, castSourceZone));
        int activePaidCasualties = 0;
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            if (remainingCasualtyValues.remove(casualtyValues.get(i))) activePaidCasualties++;
        }
        return activePaidCasualties;
    }

    static void deferSpellCastCostTriggers(GameData gameData, int stackBeforeCastingCosts) {
        if (gameData.stack.size() <= stackBeforeCastingCosts) return;

        gameData.pendingSpellCastCostTriggers.addAll(
                new ArrayList<>(gameData.stack.subList(stackBeforeCastingCosts, gameData.stack.size())));
        gameData.stack.subList(stackBeforeCastingCosts, gameData.stack.size()).clear();
    }

    /** The waterbend cost among {@code costs} the cast pays, an optional one only when it says so. */
    static Optional<WaterbendCost> paidWaterbendCost(AdditionalCosts costs, boolean waterbendPaid) {
        return costs.find(WaterbendCost.class).filter(cost -> !cost.optional() || waterbendPaid);
    }

    /** Refuses a cast the card's own flash permission allows only with an additional cost it doesn't pay. */
    private void requireFlashAdditionalCost(GameData gameData, Player player, Card card, AdditionalCosts costs) {
        if (!castingPermissionService.isUsingCardFlashPermission(gameData, player.getId(), card)) {
            return;
        }
        if (card.getFlashCastCondition() instanceof TeamworkCostPaid && !costs.paidWithObjects(TeamworkCost.class)) {
            throw new IllegalStateException("Must pay teamwork to cast " + card.getName() + " at instant speed");
        }
        BeholdCost behold = costs.find(BeholdCost.class).filter(BeholdCost::optional).orElse(null);
        if (behold != null && !costs.paidWithObjects(BeholdCost.class)) {
            throw new IllegalStateException("Must behold a " + behold.subtype().name().toLowerCase()
                    + " to cast " + card.getName() + " at instant speed");
        }
    }

    /**
     * Pays the costs that involve random elements or move cards from a library to a public zone, after every other cost
     * of the cast (CR 601.2h): those of the {@code buyback} costs the cast pays, then its additional ones.
     */
    private void payLastCosts(CostContext context, List<AdditionalCosts.Owed> owedCosts, List<ChosenCost> buyback) {
        for (ChosenCost chosen : buyback) {
            if (paidLast(chosen.cost())) {
                payCost(context, chosen.cost(), 0, chosen.objects());
            }
        }
        for (AdditionalCosts.Owed owed : owedCosts) {
            if (paidLast(owed.chosen().cost())) {
                payCost(context, owed.chosen().cost(), owed.xValue(), owed.chosen().objects());
            }
        }
    }

    private boolean paidLast(CostEffect cost) {
        return costHandlerRegistry.handlerFor(cost).paidLast(cost);
    }

    /**
     * Pays the additional costs {@code owedCosts} of the spell but those paid last ({@link #payLastCosts}),
     * which were all checked before any cost of the cast was paid: first those that tap permanents, as one tapped for a
     * cost may leave for another, then the rest in the order of its text. Its sacrifices are one sacrifice: the
     * permanents leave as one event (CR 603.10a). {@code announcedX} is the spell's X unless a cost gives it another.
     */
    AdditionalCostPayment payAdditionalCosts(CostContext context, List<AdditionalCosts.Owed> owedCosts,
                                                     int announcedX) {
        AdditionalCostPayment payment = new AdditionalCostPayment(announcedX);
        List<AdditionalCosts.Owed> chosen = owedCosts.stream()
                .filter(owed -> !paidLast(owed.chosen().cost())).toList();
        Predicate<AdditionalCosts.Owed> taps = owed -> optionCosts.tapsPermanents(owed.chosen().cost());
        Predicate<AdditionalCosts.Owed> sacrifices = owed -> owed.chosen().cost() instanceof SacrificePermanentCost
                || owed.chosen().cost() instanceof CasualtyCost;
        chosen.stream().filter(taps).forEach(owed -> payAdditionalCost(context, owed, payment));
        boolean sacrificed = false;
        for (AdditionalCosts.Owed owed : chosen) {
            if (taps.test(owed)) {
                continue;
            }
            if (!sacrifices.test(owed)) {
                payAdditionalCost(context, owed, payment);
            } else if (!sacrificed) {
                sacrificed = true;
                permanentSacrificePaymentSupport.together(context.gameData(), () -> {
                    chosen.stream().filter(sacrifices).forEach(cost -> payAdditionalCost(context, cost, payment));
                    return null;
                });
            }
        }
        return payment;
    }

    /** Pays one of the spell's additional costs and notes in {@code payment} what the spell remembers of it. */
    private void payAdditionalCost(CostContext context, AdditionalCosts.Owed owed, AdditionalCostPayment payment) {
        GameData gameData = context.gameData();
        CostEffect cost = owed.chosen().cost();
        PaidCost paid = payCost(context, cost, owed.xValue(), owed.chosen().objects());
        UUID spellId = context.source().getId();
        if (paid.xValue() != null) {
            // CR 107.1b: a negative power can't make X negative.
            payment.resolvedXValue = Math.max(0, paid.xValue());
        }
        boolean one = cost instanceof CasualtyCost
                || cost instanceof SacrificePermanentCost sacrifice && !sacrifice.multiple();
        if (one && payment.sacrificed == null) {
            payment.sacrificed = paid.firstSacrificed();
        }
        switch (cost) {
            case CasualtyCost ignored -> payment.casualtyCostPaid = true;
            case SacrificePermanentCost sacrifice when one && paid.firstSacrificed() != null -> {
                if (sacrifice.recordsSacrificedPermanentSnapshot() && payment.sacrificed == paid.firstSacrificed()) {
                    payment.sacrificedPermanentSnapshot = paid.firstSacrificed().permanentSnapshot();
                }
                if (sacrifice.trackSacrificedPower()) {
                    payment.sacrificedPower = paid.firstSacrificed().power();
                }
                if (sacrifice.trackSacrificedToughness()) {
                    payment.sacrificedToughness = paid.firstSacrificed().toughness();
                }
            }
            case ExilePermanentCost ignored -> payment.exiledCard = paid.lastCard();
            case ExileCardsFromGraveyardCost exile when exile.trackExiledPower() ->
                    payment.exiledCard = paid.lastCard();
            case TapMultiplePermanentsCost ignored -> payment.tappedPermanentIds = paid.permanentIds();
            case DelveCost ignored -> payment.delvedCardIds = paid.cards().stream().map(Card::getId).toList();
            case BeholdAndExileCost ignored -> payment.beheld = paid.lastCard() == null ? null
                    : gameData.findExiledCard(paid.lastCard().getId());
            case ChooseCreatureOrRevealCreatureCardCost ignored when paid.lastCard() != null ->
                    gameData.pendingRevealedPowerCostCards.put(spellId, paid.lastCard());
            case RevealCardFromHandCost reveal when reveal.trackPower() ->
                    gameData.pendingRevealedPowerCostCards.put(spellId, paid.lastCard());
            case DiscardCardTypeCost discard when discard.count() == 1 ->
                    gameData.pendingDiscardedCostCards.put(spellId, paid.lastCard());
            default -> {
            }
        }
    }

    /** The life a commander's {@link PayLifeInsteadOfCommanderTaxEffect} charges for this cast, or zero. */
    int commanderTaxLife(GameData gameData, UUID playerId, Card card) {
        if (!(gameData.castSourceOf(playerId) instanceof CastSource.Command command)) {
            return 0;
        }
        for (CardEffect effect : card.getStaticEffects()) {
            if (effect instanceof PayLifeInsteadOfCommanderTaxEffect replacement) {
                return replacement.lifePerPreviousCast()
                        * (gameData.commanderTaxByCardId.getOrDefault(command.cardId(), 0) / 2);
            }
        }
        return 0;
    }

    void validateCommanderTaxLifePayment(GameData gameData, UUID playerId, Card card) {
        int life = commanderTaxLife(gameData, playerId, card);
        if (life > 0 && (gameData.getLife(playerId) < life
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Not enough life to pay for " + card.getName());
        }
    }

    private void payCommanderTaxWithLife(GameData gameData, UUID playerId, Card card) {
        int life = commanderTaxLife(gameData, playerId, card);
        if (life > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, life, card.getName());
        }
    }

    /**
     * Pays the "this spell costs N life more to cast for each target" cost increase (Phyrexian
     * Purge). Affordability is checked before any cost is consumed, in the cast branch that
     * computes the amount from the chosen target count.
     */
    private void payPerTargetLifeCost(GameData gameData, Player player, Card card, int amount) {
        if (amount <= 0) {
            return;
        }
        lifeSupport.applyLifePayment(gameData, player.getId(), amount, card.getName());
    }

    private void payTargetingLifeCost(GameData gameData, Player player, Card card, int amount) {
        if (amount <= 0) return;
        UUID playerId = player.getId();
        int currentLife = gameData.getLife(playerId);
        if (currentLife < amount) {
            throw new IllegalStateException("Not enough life to pay the targeting life cost");
        }
        lifeSupport.applyLifePayment(gameData, playerId, amount, card.getName());
    }

    /** Pays {@code cost} through its handler with {@code objects}, which the handler checks first. */
    private <C extends CostEffect> PaidCost payCost(CostContext context, C cost, int xValue, CostObjects objects) {
        checkCost(context, cost, xValue, objects);
        return costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }

    /** Refuses {@code objects} that {@code cost} can't be paid with, as its handler checks them. */
    private <C extends CostEffect> void checkCost(CostContext context, C cost, int xValue, CostObjects objects) {
        GameActionException.throwIfPresent(costHandlerRegistry.handlerFor(cost).check(context, cost, xValue, objects));
    }

    /** What paying a spell's additional costs left for the spell to remember, filled as each is paid. */
    static final class AdditionalCostPayment {
        /** The spell's X once they are paid: the one announced, or the one a cost gives it. */
        int resolvedXValue;
        /** The first permanent sacrificed, as it was just before, or {@code null}. */
        SacrificedPermanent sacrificed;
        Permanent sacrificedPermanentSnapshot;
        int sacrificedPower;
        int sacrificedToughness;
        boolean casualtyCostPaid;
        Card exiledCard;
        List<UUID> tappedPermanentIds = List.of();
        List<UUID> delvedCardIds = List.of();
        /** The card beheld and exiled, where it is now; {@code null} without one, or when it was moved elsewhere. */
        ExiledCardEntry beheld;

        AdditionalCostPayment(int announcedX) {
            resolvedXValue = announcedX;
        }
    }

    static void stampSacrificedCostSnapshot(StackEntry entry, AdditionalCostPayment payment) {
        if (payment.sacrificed == null) return;
        entry.setSacrificedCardId(payment.sacrificed.cardId());
        entry.setSacrificedCardSnapshot(payment.sacrificed.card());
        entry.setSacrificedCard(payment.sacrificed.card());
        entry.setSacrificedPermanentSnapshot(payment.sacrificedPermanentSnapshot);
        entry.setSacrificedPower(payment.sacrificedPower);
        entry.setSacrificedToughness(payment.sacrificedToughness);
    }

    /**
     * The creatures and artifacts a cast from hand taps for convoke, improvise or conspire (CR 702.51a, 702.126a,
     * 702.78a). They are tapped as they are validated, so no other cost of the cast can tap them too, but they become
     * tapped as a game event only once the cast can no longer stop before its costs to ask its sacrifices' death replacements ({@link #askCastCostSacrificesFirst}), since tapping them is
     * paying part of the total cost (CR 601.2h). A cast that stops or fails before then untaps them: nothing was paid.
     */
    static final class CastAssistanceTaps {
        private final List<Permanent> tapped = new ArrayList<>();
        private final Set<UUID> turnedFaceUp = new HashSet<>();

        void tap(List<Permanent> sources) {
            for (Permanent source : sources) {
                boolean faceDown = source.isFaceDown();
                source.tap();
                if (faceDown && !source.isFaceDown()) {
                    turnedFaceUp.add(source.getId());
                }
                tapped.add(source);
            }
        }

        /**
         * Lets the taps happen: each source becomes tapped (CR 603.2), any "whenever enchanted permanent becomes
         * tapped" trigger waiting to go on the stack above the spell as the spell's cast finishes (CR 603.3,
         * {@code GameData.pendingManaAbilityTriggers}).
         */
        void complete(GameData gameData) {
            if (!tapped.isEmpty()) {
                int stackBeforeTriggers = gameData.stack.size();
                gameData.beginPermanentTapTriggerBatch();
                try {
                    for (Permanent source : tapped) {
                        gameData.rulesEvents.occur(new TapEvent.BecameTapped(source, null, true));
                    }
                } finally {
                    gameData.endPermanentTapTriggerBatch();
                }
                if (gameData.stack.size() > stackBeforeTriggers) {
                    List<StackEntry> deferred = new ArrayList<>(
                            gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()));
                    gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()).clear();
                    gameData.pendingManaAbilityTriggers.addAll(deferred);
                }
            }
            clear();
        }

        /**
         * Takes back the taps of a cast that didn't pay: each source is untapped as it was, and one a masked
         * creature's tap turned face up is face down again, as {@code RulesEventPipeline} keeps a prevented one.
         */
        void reverse() {
            for (Permanent source : tapped) {
                source.reverseTap();
                if (turnedFaceUp.contains(source.getId())) {
                    source.setFaceDown(2, 2, Set.of(CardType.CREATURE));
                    source.setPendingAutomaticTurnFaceUp(false);
                }
            }
            clear();
        }

        private void clear() {
            tapped.clear();
            turnedFaceUp.clear();
        }
    }

    /** Stops a cast, before any of its costs is paid, to ask its sacrifices' death replacements first. */
    static final class CastStoppedForCostSacrificeAnswers extends RuntimeException {
        CastStoppedForCostSacrificeAnswers() {
            super(null, null, false, false);
        }
    }

    /**
     * What a cast's payments change, read as the cast starts. A cast may stop to ask its sacrifices' death
     * replacements only while none of it has changed, so stopping it changes nothing but the card's place.
     */
    record CastStartState(int logSize, int mana, int life, int stackSize) {
        static CastStartState of(GameData gameData, UUID playerId) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            return new CastStartState(gameData.gameLog.size(), pool == null ? 0 : pool.getTotalAllMana(),
                    gameData.getLife(playerId), gameData.stack.size());
        }
    }

    /**
     * CR 616.1 and CR 601.2h: once a cast's costs are validated and before any is paid, asks the death replacement
     * questions of every permanent it sacrifices as a cost. When one is asked, the cast stops
     * ({@link CastStoppedForCostSacrificeAnswers}) and is cast again with the same request once every answer is in;
     * its sacrifices then consume the answers. The caller catches the stop and stores the replay for its cast path
     * (a cast from hand or the command zone, from a graveyard, from the top of a library). Nothing is asked for a
     * cast that has already paid or logged something (a commander's tax paid with life, for instance), as it can't be
     * stopped and made again. The cast also makes {@code lifePayments} separate life payments: paying life is losing it
     * (CR 119.4), so the Lich's Duel Masteries those payments would sacrifice instead are
     * asked about with the cost's sacrifices ({@link PrePaymentQuestions}).
     */
    void askCastCostSacrificesFirst(GameData gameData, Player player, CastStartState castStart,
                                            Set<UUID> sacrificeIds, int lifePayments) {
        if (sacrificeIds.isEmpty() && lifePayments <= 0
                || !castStart.equals(CastStartState.of(gameData, player.getId()))) {
            return;
        }
        if (prePaymentQuestions.ask(gameData, player, sacrificeIds, lifePayments)) {
            throw new CastStoppedForCostSacrificeAnswers();
        }
    }

    /**
     * The separate life payments a validated cast makes as part of its total cost beside its mana payment's, read from
     * the same costs its payments read: those of its additional costs ({@code owedCosts}), those of its kicker,
     * buyback, alternative cost, permission and the cards spliced onto it ({@code castWayCosts}) and the life its
     * targets cost.
     */
    private List<Integer> castLifePayments(GameData gameData, Player player, Card card,
                                           List<AdditionalCosts.Owed> owedCosts, int xLife,
                                           List<ChosenCost> castWayCosts, int perTargetLife,
                                           int targetingLifeTax) {
        List<Integer> payments = new ArrayList<>(List.of(perTargetLife, targetingLifeTax));
        CostContext context = CostContext.spellCast(gameData, player, card);
        payments.addAll(optionCosts.lifePayments(context,
                ChosenCost.withoutObjects(resolutionPriceCosts(gameData, player.getId())), xLife));
        payments.addAll(optionCosts.lifePayments(context, castWayCosts, xLife));
        for (AdditionalCosts.Owed owed : owedCosts) {
            payments.addAll(optionCosts.lifePayments(context, List.of(owed.chosen()), owed.xValue()));
        }
        payments.removeIf(life -> life <= 0);
        return payments;
    }

    /**
     * Refuses a cast whose separate life payments together take more life than {@code playerId} has
     * ({@link OptionCosts#lifeTaken}). {@code askedLife} is the commander tax's life, whose replacement was asked for
     * already. Returns the life they take.
     */
    private int requireLifeForPayments(GameData gameData, UUID playerId, Card card, List<Integer> payments,
                                       int askedLife) {
        List<Integer> all = new ArrayList<>(payments);
        if (askedLife > 0) {
            all.add(askedLife);
        }
        int life = optionCosts.lifeTaken(gameData, playerId, all);
        if (!optionCosts.hasLife(gameData, playerId, life)) {
            throw new IllegalStateException("Not enough life to pay the costs of " + card.getName());
        }
        return life;
    }

    /**
     * The permanents a validated cast will sacrifice to pay its costs, read from the same request fields its
     * payments read: its additional costs ({@link #payAdditionalCosts}), creatures sacrificed to reduce its cost, those
     * of its kicker, buyback, alternative cost, permission and the cards spliced onto it ({@code castWayCosts}),
     * casualty and a sacrifice tax imposed by a permanent (Drought).
     */
    private Set<UUID> castCostSacrificeIds(CostContext context, List<AdditionalCosts.Owed> owedCosts,
                                           List<UUID> costReductionSacrificeIds, List<ChosenCost> castWayCosts,
                                           List<UUID> casualtyCreatureIds, List<UUID> imposedSacrificePermanentIds) {
        Set<UUID> ids = new java.util.LinkedHashSet<>(
                optionCosts.sacrificed(context, AdditionalCosts.Owed.chosen(owedCosts)));
        ids.addAll(costReductionSacrificeIds);
        ids.addAll(optionCosts.sacrificed(context, castWayCosts));
        if (casualtyCreatureIds != null) {
            ids.addAll(casualtyCreatureIds);
        }
        ids.addAll(imposedSacrificePermanentIds);
        ids.remove(null);
        return ids;
    }

    /**
     * The caster sacrifices {@code permanents} together to pay a cost of {@code sourceCard}, the spell being cast
     * ({@link PermanentSacrificePaymentSupport#sacrifice}); a death replacement answered before the payment
     * ({@link #askCastCostSacrificesFirst}) is applied as they leave.
     */
    private PaidCost sacrificeForSpellCost(GameData gameData, Player player, Card sourceCard,
                                           List<Permanent> permanents) {
        return permanentSacrificePaymentSupport.sacrifice(CostContext.spellCast(gameData, player, sourceCard),
                permanents.stream().filter(Objects::nonNull).toList());
    }

    /** {@link #sacrificeForSpellCost} of the permanents {@code permanentIds} names, those still on the battlefield. */
    private PaidCost sacrificeIdsForSpellCost(GameData gameData, Player player, Card sourceCard,
                                              List<UUID> permanentIds) {
        return sacrificeForSpellCost(gameData, player, sourceCard, permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .toList());
    }

    private static SacrificeCreaturesForCostReductionEffect sacrificeCreaturesForCostReductionEffect(
            Card reductionFace) {
        return reductionFace.getStaticEffects().stream()
                .filter(SacrificeCreaturesForCostReductionEffect.class::isInstance)
                .map(SacrificeCreaturesForCostReductionEffect.class::cast)
                .findFirst().orElseThrow();
    }

    /** The permanents chosen to reduce {@code reductionFace}'s cost, each checked to be one it may sacrifice. */
    private List<Permanent> validateSacrificeCreaturesForCostReduction(GameData gameData, Player player,
                                                                       Card reductionFace, List<UUID> sacrificeIds) {
        SacrificeCreaturesForCostReductionEffect effect = sacrificeCreaturesForCostReductionEffect(reductionFace);
        UUID playerId = player.getId();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        List<Permanent> toSacrificeAll = new ArrayList<>();

        for (UUID sacId : sacrificeIds) {
            Permanent toSacrifice = battlefield.stream()
                    .filter(p -> p.getId().equals(sacId))
                    .findFirst().orElse(null);
            if (toSacrifice == null) {
                throw new IllegalStateException("Sacrifice target not found on battlefield");
            }
            UUID controllerId = gameQueryService.findPermanentController(gameData, sacId);
            if (!playerId.equals(controllerId)) {
                throw new IllegalStateException("Can only sacrifice permanents you control");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toSacrifice, effect.filter())) {
                throw new IllegalStateException("Permanent is not eligible to reduce this spell's cost");
            }
            if (!gameQueryService.canChooseToSacrificeForCosts(gameData, toSacrifice)) {
                throw new IllegalStateException("Permanent can't be sacrificed to reduce this spell's cost");
            }
            toSacrificeAll.add(toSacrifice);
        }
        return toSacrificeAll;
    }

    /**
     * The generic mana removing a counter from each of {@code permanentIds} takes off the spell's cost, once they are
     * checked against {@code effect}; {@link #payRemoveCountersForCostReduction} removes them.
     */
    private int removeCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        List<UUID> selectedPermanentIds = permanentIds == null ? List.of() : permanentIds;
        additionalSpellCostService.validateRemoveCountersForCostReduction(
                gameData, player, card, effect, selectedPermanentIds);
        return selectedPermanentIds.size() * effect.reductionPerCounter();
    }

    /** Removes the counters {@link #removeCountersForCostReduction} priced, one from each of {@code permanentIds}. */
    private void payRemoveCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        counterPaymentSupport.removeNamed(CostContext.spellCast(gameData, player, card),
                permanentIds == null ? List.of() : permanentIds,
                List.of(), CounterPaymentSupport.castingCostKinds(effect.counterType()));
    }

    List<Card> delvedCardsOf(GameData gameData, List<UUID> delvedCardIds) {
        List<Card> delvedCards = new ArrayList<>();
        for (UUID cardId : delvedCardIds) {
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                delvedCards.add(exiled.card());
            }
        }
        return delvedCards;
    }

    /**
     * Pays what the permission a spell is cast through ({@code use}) costs beside mana, with X {@code xValue}: the
     * life a resolution cast's price includes, the permission's own costs and what it taps (CR 601.2h). The triggers
     * they make wait for the spell to become cast.
     */
    private void paySourcePermissionCosts(GameData gameData, Player player, Card card, SourceCastUse use,
                                          int xValue) {
        int stackBeforeCosts = gameData.stack.size();
        CostContext context = CostContext.spellCast(gameData, player, card);
        // The life a resolution cast's price includes besides its mana (a madness cost's, CR 702.35b, 601.2h).
        optionCosts.pay(context, ChosenCost.withoutObjects(resolutionPriceCosts(gameData, player.getId())), 0);
        optionCosts.pay(context, use.costs(), xValue);
        castSources.rulesOf(gameData.castSourceOf(player.getId())).payTaps(context, use);
        deferSpellCastCostTriggers(gameData, stackBeforeCosts);
    }

    /** The kicker {@code card} is cast with, its own or perpetually granted ({@link GameData#kickerOf}). */
    static KickerEffect findKickerEffect(GameData gameData, Card card) {
        return gameData.kickerOf(card);
    }

    /** {@code card}'s kicker as the caster pays it: less what another player pays of an assist kicker (CR 702.132a). */
    static KickerEffect kickerPaidByCaster(CastContext ctx, Card card) {
        KickerEffect kicker = findKickerEffect(ctx.gameData(), card);
        CastAssist assist = ctx.request().assist();
        return kicker == null || assist == null || !assist.pays() ? kicker : kicker.assistedWith(assist.mana());
    }

    /**
     * The splice mana costs as one mana string. They are part of the spell's total cost, so a cost
     * reduction such as Long-Forgotten Gohei's can apply to their generic mana as well.
     */
    String spliceManaCostSuffix(List<SpliceEffect> spliceCosts) {
        StringBuilder suffix = new StringBuilder();
        for (SpliceEffect splice : spliceCosts) {
            suffix.append(splice.cost());
        }
        return suffix.toString();
    }

    /**
     * Pays {@code costs}, those of the kicker other than its mana, and notes the card its discard took for the spell's
     * stack entry ({@link SpellCastingService#stampKickerDiscardedCard}).
     */
    private void payKickerCosts(CostContext context, List<ChosenCost> costs) {
        optionCosts.pay(context, costs, 0);
        costs.stream().filter(chosen -> chosen.cost() instanceof DiscardCardTypeCost)
                .forEach(chosen -> context.gameData().pendingDiscardedCostCards.put(context.source().getId(),
                        chosen.objects().handCards().getFirst()));
    }

    /**
     * The mana value of the one permanent {@code alternateHandCast} returns to its owner's hand, the first of
     * {@code returnedPermanentIds}, or {@code null} when it returns none.
     */
    private Integer returnedPermanentManaValue(GameData gameData, UUID playerId, AlternateHandCast alternateHandCast,
                                               List<UUID> returnedPermanentIds) {
        if (alternateHandCast == null) {
            return null;
        }
        ReturnPermanentToHandCost returnCost = alternateHandCast.getCost(ReturnPermanentToHandCost.class).orElse(null);
        if (returnCost == null || returnCost.count() != 1 || returnedPermanentIds.isEmpty()) {
            return null;
        }
        UUID returnedPermanentId = returnedPermanentIds.getFirst();
        Permanent returnedPermanent = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(returnedPermanentId))
                .findFirst()
                .orElse(null);
        return returnedPermanent == null ? null : gameQueryService.getPermanentManaValue(gameData, returnedPermanent);
    }

    /**
     * What the price of the cast {@code playerId} makes while an effect resolves includes besides its mana: life
     * ({@link CastSource.ResolutionCast#priceLife}: a madness cost's), or nothing.
     */
    static List<CostEffect> resolutionPriceCosts(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source.resolution() == null || source.resolution().priceLife() <= 0 ? List.of()
                : List.of(new PayLifeCost(source.resolution().priceLife()));
    }

    /** Snapshots the sacrificed creature's toughness before an alternate-cost payment removes it. */
    private int computeAlternateCostSacrificedToughness(
            GameData gameData, AlternateHandCast altCast, List<UUID> sacrificePermanentIds) {
        if (altCast == null || sacrificePermanentIds.isEmpty()
                || altCast.getCost(SacrificePermanentCost.class).isEmpty()) {
            return 0;
        }
        Permanent sacrificed = gameQueryService.findPermanentById(gameData, sacrificePermanentIds.getFirst());
        return sacrificed == null ? 0 : Math.max(0, gameQueryService.getEffectiveToughness(gameData, sacrificed));
    }

    ManaCost computeSacrificedManaCost(GameData gameData, AlternateHandCast altCast,
                                                List<UUID> sacrificePermanentIds) {
        if (!altCast.reduceManaBySacrificedManaCost() || sacrificePermanentIds.isEmpty()) {
            return null;
        }
        Permanent sacrificed = gameQueryService.findPermanentById(gameData, sacrificePermanentIds.getFirst());
        if (sacrificed == null) {
            return new ManaCost("{0}");
        }
        ManaCost sacrificedCost = gameData.manaCostOf(sacrificed);
        return sacrificedCost == null ? new ManaCost("{0}") : sacrificedCost;
    }

    /**
     * The objects a cast names for the alternative cost it pays, each read from the payments of that cost's own parts
     * ({@link CastCosts#alternativeCostParts}, CR 601.2h): its costs with the objects chosen for them ({@code costs}),
     * every permanent it names ({@code permanents}, those a waterbend taps too), and the hand cards it
     * discards, by index. Empty for a cast paying no alternative cost.
     */
    record AlternativeCostObjects(List<ChosenCost> costs, List<UUID> permanents, List<Integer> discards) {

        static AlternativeCostObjects of(HandAlternativeCost alternative, CastRequest request, List<Card> hand,
                                         List<Card> graveyard) {
            List<CastCosts.PayableCost> parts = alternative == null ? List.of()
                    : CastCosts.alternativeCostParts(alternative);
            List<CostPayment> payments = request.costPayments();
            List<CostEffect> costs = new ArrayList<>(alternative == null ? List.of() : alternative.cast().costs());
            if (alternative != null && alternative.nonManaCost() instanceof CollectEvidenceCost evidence) {
                costs.add(evidence);
            }
            return new AlternativeCostObjects(CastCosts.chosenCosts(costs, parts, payments, hand, graveyard),
                    CastCosts.objectsWhere(parts, payments, part -> true).permanents(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.DISCARD)
                            .handCards());
        }

        /** The permanents it sacrifices. */
        List<UUID> sacrifices() {
            return permanentsFor(SacrificePermanentCost.class);
        }

        /** The permanents it returns to their owners' hands. */
        List<UUID> returns() {
            return permanentsFor(ReturnPermanentToHandCost.class);
        }

        private List<UUID> permanentsFor(Class<? extends CostEffect> costType) {
            return costs.stream().filter(chosen -> costType.isInstance(chosen.cost()))
                    .flatMap(chosen -> chosen.objects().permanentIds().stream()).toList();
        }

        /** The first card it discards, or {@code null}. */
        Integer discardFirst() {
            return discards.isEmpty() ? null : discards.getFirst();
        }
    }
}
