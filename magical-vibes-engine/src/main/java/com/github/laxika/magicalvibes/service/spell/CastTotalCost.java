package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;

/**
 * Determines a cast's total cost (CR 601.2f) and that it can be paid, taps what helps to pay it by convoke, improvise
 * and conspire, and takes the last steps before the payment, up to the card leaving where it was cast from.
 */
@Service
@RequiredArgsConstructor
public class CastTotalCost {

    private final LandPlayService landPlayService;
    private final CastSources castSources;
    private final SpellManaPayment spellManaPayment;
    private final CastCostPayment castCostPayment;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CastingCostService castingCostService;
    private final com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    private final OptionCosts optionCosts;
    private final CastCosts castCosts;

    /**
     * Whether an effect grants {@code ability} to {@code card} as {@code playerId} casts it from the zone the cast in
     * progress takes it from (a hand, the top of a library or exile).
     */
    private boolean hasSpellCastingAbilityGrantForCard(GameData gameData, UUID playerId, Card card, Keyword ability) {
        return hasSpellCastingAbilityGrantForCard(gameData, playerId, card, ability,
                gameData.castingSourceZone(playerId));
    }

    private boolean hasSpellCastingAbilityGrantForCard(GameData gameData, UUID playerId, Card card,
                                                        Keyword ability, Zone sourceZone) {
        return gameQueryService.castGrants().hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }

    /**
     * Whether the alternative cost {@code altCast} includes X (CR 107.3b): an {X} in its mana, or a part counted by X
     * (a Shoal's exiled card of mana value X, X sacrificed permanents, removed counters or exiled graveyard cards).
     */
    private static boolean alternativeCostIncludesX(AlternateHandCast altCast) {
        if (altCast.mana() != null && new ManaCost(altCast.mana().manaCost()).hasX()) {
            return true;
        }
        return altCast.costs().stream().anyMatch(cost -> cost.paidWith().includesX());
    }

    /**
     * The X a cast of {@code face} pays with. A modal double-faced card's face choice rides in the X field, so its back
     * face ({@code modalBackFace}) is cast with X 0 unless that face's own mana cost has {X}.
     */
    static int castFaceXValue(GameData gameData, Card face, boolean modalBackFace, int xValue) {
        ManaCost cost = gameData.manaCostOf(face);
        return modalBackFace && (cost == null || !cost.hasX()) ? 0 : xValue;
    }

    /**
     * Whether the spell's total cost can be paid, checked once its targets are shaped and before their legality is
     * checked (CR 601.2f, 601.2g): checks a hand alternative cost's non-mana parts (X, opponents gaining life,
     * prowl, its availability condition, sacrifices, life, taps, returns, sneak, cards exiled, discarded or revealed
     * and graveyard exiles) and whether its mana can be paid; works out the targeting life tax and the reductions
     * delve, exiling cards and tapping creatures give; checks a bestow cost; and checks whether the mana cost, a
     * battlefield or named alternative cost (which it picks), X, convoke and creature-only or basic-land-only mana
     * can pay the spell, or the escalate mana of a spell cast without paying its mana cost. Throws
     * {@link NotEnoughManaException} when the mana falls short and {@link IllegalStateException} for any other cost
     * that can't be paid; {@code playCardInternal} stops at the payment step only for the first.
     *
     * <p>The pricing values the target phase works out ({@code targetingTax}, the targets a cost change reads and
     * what a hand alternative cost adds for them) stay on {@link CastTargets}: the target phase computes them before
     * this check runs.
     *
     * @param castTargetIds                        the targets as the cast announced them, before they were shaped
     * @param chosenBattlefieldAlternativeManaCost the replacement mana cost a free-play source already set, or null
     */
    TotalCost checkTotalCost(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                                     CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
                                     CastTargets targets, List<UUID> castTargetIds,
                                     String chosenBattlefieldAlternativeManaCost) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        boolean kicked = ctx.kicked();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        Zone castSourceZone = origin.castSourceZone();
        int handCostIndex = origin.handCostIndex();
        HandAlternativeCost chosenAlternativeCost = alternative.chosenAlternativeCost();
        CastCostPayment.AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        boolean choosingBattlefieldAlternativeCost = alternative.choosingBattlefieldAlternativeCost();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        CollectEvidenceCost collectEvidenceAlternativeCost = alternative.collectEvidenceAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        Integer alternativeCostDiscardHandCardIndex = alternative.alternativeCostDiscardHandCardIndex();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean usingWarpAlternativeCost = alternative.usingWarpAlternativeCost();
        SourceCastUse sourceUse = face.sourceUse();
        boolean sourceFreePlay = face.sourceFreePlay();
        boolean castingFaceDown = face.castingFaceDown();
        final Card card = prepared.card();
        AlternateHandCast alternateHandCast = prepared.alternateHandCast();
        int perTargetCost = choices.perTargetCost();
        boolean hasXCost = choices.hasXCost();
        String perTargetManaCost = choices.perTargetManaCost();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        String escalateManaSuffix = choices.escalateManaSuffix();
        boolean collectEvidenceCostPaid = choices.collectEvidenceCostPaid();
        boolean castModalBackFace = choices.castModalBackFace();
        Card castFace = choices.castFace();
        int effectiveXValue = choices.effectiveXValue();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<UUID> targetingCostTargetIds = targets.targetingCostTargetIds;
        int targetingTax = targets.targetingTax;
        UUID sneakAttackTargetId = null;
        // Validate alternate casting cost if used (e.g. Demon of Death's Gate)
        if (usingAlternateCost) {
            if (usingBestowCost) {
                // Bestow's mana cost and required Aura target are validated below.
            } else if (usingGrantedDiscardAlternativeCost) {
                GameActionException.throwIfPresent(optionCosts.check(
                        CostContext.spellCast(gameData, player, castFace), alternativeObjects.costs(), 0));
            } else if (usingCollectEvidenceAlternativeCost) {
                GameActionException.throwIfPresent(optionCosts.check(
                        CostContext.spellCast(gameData, player, card), alternativeObjects.costs(), 0));
            } else {
            AlternateHandCast altCast = Optional.ofNullable(alternateHandCast)
                    .orElseThrow(() -> new IllegalStateException("Card does not have an alternate casting cost"));

            // CR 107.3b: an alternative cost without X leaves 0 the only legal X.
            ManaCost castFaceManaCost = gameData.manaCostOf(castFace);
            if (!alternativeCostIncludesX(altCast)
                    && castFaceManaCost != null && castFaceManaCost.hasX()
                    && castFaceXValue(gameData, castFace, castModalBackFace, effectiveXValue) != 0) {
                throw new IllegalStateException("X must be 0 when paying an alternative cost without X");
            }

            // Prowl: the alternate cost may only be used if the caster dealt combat damage to a
            // player this turn with a source of one of the spell's creature types.
            if (!altCast.prowlDamageSubtypes().isEmpty()
                    && !castingCostService.prowlConditionMet(gameData, playerId, card)) {
                throw new IllegalStateException("Prowl cost is not available — no combat damage dealt this turn by a source with one of the spell's creature types");
            }

            // General availability gate (e.g. Qasali Ambusher's "if a creature is attacking you and
            // you control a Forest and a Plains").
            if (altCast.availabilityCondition() != null
                    && !conditionEvaluationService.isMet(gameData, altCast.availabilityCondition(),
                            com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(playerId))) {
                throw new IllegalStateException("Alternate casting cost is not available — its condition is not met");
            }

            GameActionException.throwIfPresent(optionCosts.check(
                    CostContext.spellCast(gameData, player, card), alternativeObjects.costs(), effectiveXValue));

            if (altCast.sneak()) {
                sneakAttackTargetId = validateSneakCast(gameData, playerId, alternativeObjects.returns());
            }

            }
        }

        int targetingLifeTax = castingCostService.getTargetingLifeTax(
                gameData, playerId, targetId, targetingCostTargetIds);
        if (targetingLifeTax > 0 && targetingLifeTax > gameData.getLife(playerId)) {
            throw new IllegalStateException("Not enough life to pay the targeting life cost");
        }
        int exileFromHandCostReduction = additionalCosts.objectsOf(ExileCardFromHandCost.class).handCards().size()
                * additionalCosts.find(ExileCardFromHandCost.class)
                .map(ExileCardFromHandCost::genericReductionPerCard).orElse(0);
        int exileFromGraveyardCostReduction = additionalCosts.parts().stream()
                .filter(part -> part.cost() instanceof ExileCardsFromGraveyardCost)
                .mapToInt(part -> part.objects().graveyardCards().size()
                        * ((ExileCardsFromGraveyardCost) part.cost()).genericReductionPerCard()).sum();
        // A creature tapped for harmonize reduces the total cost by its power as a tapped creature for a spell's own
        // "tap creatures" cost does (CR 702.180a).
        int tapCreaturesCostReduction = additionalCosts.objectsOf(TapCreaturesForManaCost.class).permanentIds().size()
                + castSources.rulesOf(gameData.castSourceOf(playerId)).costReduction(gameData, sourceUse);

        // The face being cast is the one whose cost is checked (CR 712.8c).
        int castFaceXValue = castFaceXValue(gameData, castFace, castModalBackFace, effectiveXValue);
        if (choosingBattlefieldAlternativeCost && !usingAlternateCost && !sourceFreePlay) {
            // The permanent's or "next spell" permission's cost the cast names, never one it doesn't (CR 601.2b, 118.9a).
            // A cast from exile's foretell, flashforward or waterbend cost is its mana, which the spell's mana payment
            // pays as it pays a replacement mana cost (CR 118.9d). That payment tells whether the mana can be paid.
            CastingCostService.AlternativeCostSelection alternativeCost = chosenAlternativeCost.exileManaCost() != null
                    ? new CastingCostService.AlternativeCostSelection(
                            sourceUse.alternativeManaCost(chosenAlternativeCost), false)
                    : spellManaPayment.namedAlternativeCost(gameData, playerId, castFace, castSourceZone);
            if (alternativeCost == null) {
                throw new IllegalStateException("Cannot pay the alternative cost");
            }
            chosenBattlefieldAlternativeManaCost = alternativeCost.manaCost();
            usingWarpAlternativeCost = alternativeCost.castsWithWarp();
            boolean announcesPrintedX = castFaceXValue != 0 && gameData.manaCostOf(castFace) != null
                    && gameData.manaCostOf(castFace).hasX();
            // CR 107.3b: a mana alternative cost without {X} forces X to be 0, unless the rest of it
            // includes X (a flashback cost's discard X cards).
            if (announcesPrintedX && alternativeCost.manaCost() != null
                    && !sourceUse.costsIncludeX()
                    && !new ManaCost(alternativeCost.manaCost()).hasX()) {
                throw new IllegalStateException("X must be 0 when paying the alternative cost");
            }
            // CR 107.3b: a life-for-mana-value alternative cost doesn't include {X}, so X must be 0.
            if (announcesPrintedX && alternativeCost.nonManaCost() instanceof PayLifeEqualToSpellManaValueCost) {
                throw new IllegalStateException("X must be 0 when paying life instead of the mana cost");
            }
        }
        return new TotalCost(targetingLifeTax, exileFromHandCostReduction,
                exileFromGraveyardCostReduction, tapCreaturesCostReduction, sneakAttackTargetId,
                chosenBattlefieldAlternativeManaCost, usingWarpAlternativeCost);
    }

    /**
     * The mana the announced additional costs add to the spell's total cost beside the cost the cast pays, which is what
     * a minimum total cost (Trinisphere) is judged against (CR 601.2f): the kicker with its X, the buyback, splice, an
     * additional cost paid with mana, and what the targets and modes beyond the first cost.
     */
    int additionalManaTotal(CastContext ctx, PreparedSpell prepared, SpellChoices choices) {
        KickerEffect kicker = ctx.kicked() ? CastCostPayment.findKickerEffect(ctx.gameData(), prepared.card()) : null;
        int kickerX = kicker != null && kicker.hasManaCost()
                ? Math.max(0, choices.effectiveXValue()) * new ManaCost(kicker.cost()).getXSymbolCount() : 0;
        return kickerX + new ManaCost(additionalCostsMana(ctx, prepared.card(), choices, kicker)
                + choices.escalateManaSuffix()).getManaValue();
    }

    /**
     * The mana of the additional costs announced for the cast, {@code kicker} among them ({@code null} when it isn't
     * kicked), but for that of its modes and repeated costs ({@link SpellChoices#escalateManaSuffix}): the targets
     * beyond the first, the mana side of its "[A] or [B]" costs, the kicker, the buyback and splice. They are parts of
     * the one total cost whichever cost the spell is cast for (CR 601.2f, 118.9d).
     */
    private String additionalCostsMana(CastContext ctx, Card card, SpellChoices choices, KickerEffect kicker) {
        BuybackEffect buyback = ctx.buyback() ? CastCosts.buybackOf(card) : null;
        return choices.perTargetManaCost()
                + choices.additionalCosts().mana()
                + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "")
                + (buyback != null && buyback.hasManaCost() ? castingCostService.buybackManaCost(
                        ctx.gameData(), ctx.player().getId(), card, buyback) : "")
                + castCostPayment.spliceManaCostSuffix(choices.splicedCards().abilities());
    }

    /**
     * What the cast's mana payment is charged for as its costs are announced, before any of them is paid: what its
     * targets and the objects chosen for its reductions take off it is locked in here (CR 601.2f). The mana convoke,
     * delve and a reduction paid for with a sacrifice or counters give is added once each is checked.
     */
    SpellManaCharge manaCharge(CastContext ctx, AlternativeCostChoice alternative, CastFaceChoice face,
                                       PreparedSpell prepared, SpellChoices choices, CastTargets targets,
                                       TotalCost totalCost, List<UUID> castTargetIds) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Card castFace = choices.castFace();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        KickerEffect kicker = ctx.kicked() ? CastCostPayment.kickerPaidByCaster(ctx, prepared.card()) : null;
        int waterbend = CastCostPayment.paidWaterbendCost(additionalCosts, ctx.waterbendPaid())
                .map(cost -> cost.effectiveAmount(choices.effectiveXValue())).orElse(0);
        int targetReduction = castingCostService.computeTargetBasedCostReduction(gameData, playerId, castFace,
                !targets.targetingCostTargetIds.isEmpty() ? targets.targetingCostTargetIds
                        : targets.targetId != null ? List.of(targets.targetId) : List.of());
        SpellManaCharge.AlternativePrice price = alternative.usingAlternateCost()
                ? handAlternativePrice(gameData, playerId, alternative, face, prepared, castFace)
                : SpellManaCharge.AlternativePrice.of(totalCost.chosenBattlefieldAlternativeManaCost());
        return new SpellManaCharge(castFace, face.castingFaceDown(),
                castFaceXValue(gameData, castFace, choices.castModalBackFace(), choices.effectiveXValue()), List.of(),
                ctx.phyrexianLifeCount(), ctx.kicked(), kicker,
                targetReduction + totalCost.exileFromHandCostReduction() + totalCost.exileFromGraveyardCostReduction()
                        + totalCost.tapCreaturesCostReduction(),
                0, targets.targetingTax, choices.perTargetCost() + waterbend,
                additionalCostsMana(ctx, prepared.card(), choices, kicker), choices.escalateManaSuffix(),
                choices.collectEvidenceCostPaid(), castTargetIds, price, 0);
    }

    /**
     * The mana a hand alternative cost pays rather than {@code castFace}'s mana cost, read while the permanents it
     * sacrifices are still on the battlefield (CR 601.2f): bestow's, the card's own alternative cost's with the
     * reductions its sacrifice gives, or none for a discard, collecting evidence or another cost without mana.
     */
    private SpellManaCharge.AlternativePrice handAlternativePrice(GameData gameData, UUID playerId,
                                                                  AlternativeCostChoice alternative,
                                                                  CastFaceChoice face, PreparedSpell prepared,
                                                                  Card castFace) {
        if (alternative.usingBestowCost()) {
            return SpellManaCharge.AlternativePrice.of(castFace.getCastingOption(BestowCast.class)
                    .orElseThrow(() -> new IllegalStateException("Card does not have a bestow cost"))
                    .manaCostString());
        }
        AlternateHandCast cast = prepared.alternateHandCast();
        if (cast == null || alternative.usingGrantedDiscardAlternativeCost()
                || alternative.usingCollectEvidenceAlternativeCost()) {
            return SpellManaCharge.AlternativePrice.of("{0}");
        }
        List<UUID> sacrifices = alternative.alternativeObjects().sacrifices();
        ManaCastingCost mana = cast.mana();
        // A face-down spell is priced by its face-down characteristics alone (CR 708.4).
        int changeToThisKindOfCost = face.castingFaceDown() || mana == null ? 0
                : castingCostService.getAlternateHandCastCostModifier(gameData, playerId, castFace, cast.blitz());
        return new SpellManaCharge.AlternativePrice(mana == null ? "{0}" : mana.manaCost(),
                computeEmergeManaReduction(gameData, cast, sacrifices) - changeToThisKindOfCost,
                castCostPayment.computeSacrificedManaCost(gameData, cast, sacrifices),
                mana != null && mana.treasureManaOnly());
    }

    /**
     * Pays the parts of the spell's cost that tapping its caster's permanents pays before any mana is paid
     * (CR 601.2h): checks the convoke or improvise sources against the total cost {@code charge} describes, locked in
     * before any part of it is paid (CR 601.2f), and taps them, working out the mana they pay, then checks the conspire
     * creatures and taps them.
     */
    Assistance assist(CastContext ctx, CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
                              SpellManaCharge charge) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        CastCostPayment.CastAssistanceTaps assistanceTaps = ctx.assistanceTaps();
        CastRequest castRequest = ctx.request();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        List<UUID> conspireCreatureIds = ctx.conspireCreatureIds() == null ? List.of() : ctx.conspireCreatureIds();
        // A face-down spell has neither its card's keywords nor anything it is given for them (CR 708.4).
        final Card card = face.castingFaceDown() ? charge.spell() : prepared.card();
        // Validate and apply convoke or improvise
        SpellManaCharge charged = charge;
        boolean hasConvoke = card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.CONVOKE);
        boolean hasImprovise = card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.IMPROVISE);
        if (!convokeCreatureIds.isEmpty() && !hasConvoke && !hasImprovise) {
            throw new IllegalStateException(card.getName() + " doesn't have convoke");
        }
        if (!convokeCreatureIds.isEmpty() && (hasConvoke || hasImprovise)) {
            SpellManaPayment.TotalManaCost convoked = spellManaPayment.totalManaCost(gameData, playerId, charge);
            List<ManaColor> contributions = spellManaPayment.collectConvokeContributions(gameData, playerId, card,
                    convokeCreatureIds,
                    hasConvoke, hasImprovise, convoked.cost(), convoked.additionalGeneric());
            SpellManaPayment.requireEachContributionNeeded(card, convoked, contributions);
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            List<Permanent> validatedSources = convokeCreatureIds.stream()
                    .map(creatureId -> battlefield.stream().filter(p -> p.getId().equals(creatureId)).findFirst().orElseThrow())
                    .toList();
            assistanceTaps.tap(validatedSources);
            charged = charge.withConvoke(contributions);
        }

        // Validate and apply conspire (CR 702.78a, 702.78b): each instance of conspire is paid separately,
        // under its own CONSPIRE part, by tapping two untapped creatures you control that each share a
        // color with this spell. Conspire is an additional cost, so the normal mana cost is still paid
        // below. The spell is stamped with how many instances were paid (StackEntry.conspireCopies), and as it
        // becomes cast a "copy it, you may choose a new target for the copy" trigger per instance goes above it.
        if (!conspireCreatureIds.isEmpty()) {
            int conspireInstances = (card.getKeywords().contains(Keyword.CONSPIRE) ? 1 : 0)
                    + castingCostService.spellCastingAbilityGrantValues(gameData, playerId, card, Keyword.CONSPIRE,
                    gameData.castingSourceZone(playerId)).size();
            if (conspireInstances == 0) {
                throw new IllegalStateException(card.getName() + " doesn't have conspire");
            }
            List<List<UUID>> conspirePayments = CastCosts.conspirePayments(castRequest.costPayments()).stream()
                    .filter(paid -> !paid.isEmpty()).toList();
            if (conspirePayments.stream().anyMatch(paid -> paid.size() != 2)
                    || conspireCreatureIds.stream().distinct().count() != conspireCreatureIds.size()) {
                throw new IllegalStateException("Conspire requires two different untapped creatures you control");
            }
            Set<CardColor> spellColors = gameQueryService.getEffectiveCardColors(gameData, card);
            if (spellColors.isEmpty()) {
                throw new IllegalStateException(card.getName() + " is colorless and can't be cast with conspire");
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            List<Permanent> conspireCreatures = new ArrayList<>();
            for (UUID creatureId : conspireCreatureIds) {
                Permanent creature = battlefield.stream()
                        .filter(p -> p.getId().equals(creatureId))
                        .findFirst()
                        .orElse(null);
                if (creature == null) {
                    throw new IllegalStateException("Conspire creature not found on your battlefield");
                }
                if (!gameQueryService.isCreature(gameData, creature)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                            " is not a creature"));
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
                if (spellColors != null && !spellColors.isEmpty()) {
                    Set<CardColor> creatureColors = gameQueryService.getEffectiveColors(gameData, creature);
                    if (spellColors.stream().noneMatch(creatureColors::contains)) {
                        throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                                " does not share a color with " + card.getName()));
                    }
                }
                conspireCreatures.add(creature);
            }
            assistanceTaps.tap(conspireCreatures);
        }
        return new Assistance(charged);
    }

    /**
     * The costs and checks of a cast that come before its mana is paid (CR 601.2h): checks a granted discard
     * alternative cost against the additional costs, checks buyback life, pays a land's play cost, checks and
     * asks about a commander tax paid with life (which {@link CastCostPayment#payTotalCost} pays once the mana is),
     * removes the card from its source list (the first change a normal cast can't undo), reads the optional cost
     * objects, notes a command-zone cast, notes the stack size before the casting costs and checks a buyback discard.
     */
    Prepayment prepay(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                              CastFaceChoice face, PreparedSpell prepared, SpellChoices choices) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        int cardIndex = ctx.cardIndex();
        boolean kicked = ctx.kicked();
        boolean buyback = ctx.buyback();
        CastRequest castRequest = ctx.request();
        CastCostPayment.CastStartState castStart = origin.castStart();
        boolean commandCast = origin.commandCast();
        int handCostIndex = origin.handCostIndex();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        Integer alternativeCostDiscardHandCardIndex = alternative.alternativeCostDiscardHandCardIndex();
        boolean castingFaceDown = face.castingFaceDown();
        List<Card> hand = prepared.hand();
        final Card card = prepared.card();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        Card castFace = choices.castFace();
        if (card.hasType(CardType.LAND) && !castingFaceDown) {
            landPlayService.payPlayCost(gameData, playerId, card);
        }
        if (commandCast) {
            castCostPayment.validateCommanderTaxLifePayment(gameData, playerId, card);
            // The tax paid with life is paid before the other costs are validated, so its Lich's Duel Mastery
            // sacrifice is asked here, before anything is paid (CR 601.2h, CR 119.4).
            castCostPayment.askCastCostSacrificesFirst(gameData, player, castStart, Set.of(),
                    castCostPayment.commanderTaxLife(gameData, playerId, card) > 0 ? 1 : 0);
        }
        // A payment's hand index counts the card being cast from there, which no cost may take (CR 601.2a).
        List<Card> countedHand = List.copyOf(gameData.playerHands.getOrDefault(playerId, List.of()));
        hand.remove(cardIndex);
        CastCosts.OptionalCosts optionalCosts = castCosts.chosenOptionalCosts(gameData, card, kicked, buyback,
                repeatedAdditionalCosts, castRequest == null ? List.of() : castRequest.costPayments(), countedHand,
                gameData.playerGraveyards.getOrDefault(playerId, List.of()));
        if (origin.castSource() instanceof CastSource.Command command) {
            gameData.pendingCommandCasts.put(card.getId(), command.cardId());
        }
        int stackBeforeCastingCosts = gameData.stack.size();
        // The spell is the physical card with the face being cast up (CR 712.8c): what the payment records and what the
        // stack holds keep the card's identity.
        Card castCharacteristics = castFace;
        return new Prepayment(optionalCosts, stackBeforeCastingCosts, castCharacteristics);
    }

    /**
     * Checks a sneak cast (CR 702.190a), whose alternative cost returns {@code returnedPermanentIds}' first permanent,
     * an unblocked attacker of {@code playerId}'s, during the declare blockers step of their turn, and returns the
     * player or planeswalker that attacker is attacking.
     */
    private UUID validateSneakCast(GameData gameData, UUID playerId, List<UUID> returnedPermanentIds) {
        if (gameData.currentStep != TurnStep.DECLARE_BLOCKERS
                || !playerId.equals(gameData.activePlayerId)) {
            throw new IllegalStateException("Sneak may only be used during declare blockers on your turn");
        }
        if (returnedPermanentIds.isEmpty()) {
            throw new IllegalStateException("Sneak requires an unblocked attacker to return");
        }

        UUID returnedPermanentId = returnedPermanentIds.getFirst();
        Permanent attacker = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(returnedPermanentId))
                .findFirst()
                .orElse(null);
        if (attacker == null || !predicateEvaluationService.matchesPermanentPredicate(
                gameData, attacker, new PermanentIsUnblockedAttackingPredicate())) {
            throw new IllegalStateException("Sneak requires an unblocked attacker you control");
        }
        if (attacker.getAttackTarget() == null) {
            throw new IllegalStateException("Sneak requires an attacking creature with a legal attack target");
        }
        return attacker.getAttackTarget();
    }

    /** The alternative costs {@code playerId} may pay for {@code card} from where they cast it (CR 118.9). */
    List<HandAlternativeCost> castAlternativeCosts(GameData gameData, UUID playerId, Card card, int xValue) {
        CastSource source = gameData.castSourceOf(playerId);
        return castSources.rulesOf(source).alternativeCosts(gameData, playerId, source, card, xValue);
    }

    boolean isSneakAlternateCost(Card card) {
        return card.getKeywords().contains(Keyword.SNEAK)
                && card.getCastingOption(AlternateHandCast.class)
                .map(AlternateHandCast::sneak)
                .orElse(false);
    }

    /** Emerge (CR 702.119a): total cost reduced by generic mana equal to sacrificed permanents' mana values. */
    private int computeEmergeManaReduction(GameData gameData, AlternateHandCast altCast, List<UUID> sacrificePermanentIds) {
        if (!altCast.reduceManaBySacrificedManaValue()) {
            return 0;
        }
        int reduction = 0;
        for (UUID sacId : sacrificePermanentIds) {
            Permanent toSacrifice = gameQueryService.findPermanentById(gameData, sacId);
            if (toSacrifice != null) {
                reduction += gameQueryService.getPermanentManaValue(gameData, toSacrifice);
            }
        }
        return reduction;
    }
}
