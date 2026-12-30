package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetCardGroupEffect;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.AbilityDivision;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The targets of an activated ability, chosen as it is activated (CR 601.2c via 602.2b) and checked before any cost
 * is paid, whatever zone the ability is activated from: a permanent's, a group of targets, X targets, cards in
 * graveyards, a spell on the stack; a target an opponent chooses (Nova Pentacle, Echo Chamber) or one chosen at random
 * (Goblin Test Pilot); and the division of damage, counters or prevention among the targets (CR 601.2d). Announced
 * targets are judged as before the mana abilities activated to pay for the ability, too ({@link PaymentTaps}).
 */
@Service
public class ActivationTargets {

    private final TargetLegalityService targetLegalityService;
    private final ValidTargetService validTargetService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final GameMutationCoordinator mutationCoordinator;

    public ActivationTargets(@Lazy TargetLegalityService targetLegalityService,
                             @Lazy ValidTargetService validTargetService,
                             @Lazy GameQueryService gameQueryService,
                             @Lazy AmountEvaluationService amountEvaluationService,
                             @Lazy PlayerInputService playerInputService,
                             @Lazy GameMutationCoordinator mutationCoordinator) {
        this.targetLegalityService = targetLegalityService;
        this.validTargetService = validTargetService;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.playerInputService = playerInputService;
        this.mutationCoordinator = mutationCoordinator;
    }

    /**
     * {@code targetId} as the target a spell-targeting ability names: a spell on the stack named by its card is named
     * by its stack object.
     */
    public static UUID spellTargetId(GameData gameData, UUID targetId) {
        return StackEntry.resolveTargetableId(gameData.stack, targetId);
    }

    /** {@code targetIds} with each spell named by its card named by its stack object ({@link #spellTargetId}). */
    public static List<UUID> spellTargetIds(GameData gameData, List<UUID> targetIds) {
        return targetIds == null ? null : targetIds.stream().map(id -> spellTargetId(gameData, id)).toList();
    }

    /**
     * The target of an ability whose target is chosen at random (Goblin Test Pilot's "any target at random"): picked
     * uniformly among the legal targets as the ability is activated, so players can respond knowing it (CR 601.2c);
     * no player chooses it.
     *
     * @throws IllegalStateException when there is no legal target
     */
    public UUID randomTarget(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                             int permanentIndex, int xValue) {
        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForAbility(
                gameData, card, ability, playerId, permanentIndex, List.of(), xValue);
        List<UUID> pool = new ArrayList<>(validTargets.validPermanentIds());
        pool.addAll(validTargets.validPlayerIds());
        if (pool.isEmpty()) {
            throw new IllegalStateException("No legal target");
        }
        return gameData.random.pick(pool);
    }

    /**
     * The legal targets among which an opponent chooses the only target of {@code ability}, one that says an opponent
     * chooses it (Nova Pentacle, Echo Chamber).
     */
    public ValidTargetsResponse opponentChosenSoleTargets(GameData gameData, UUID playerId, Permanent permanent,
                                                          ActivatedAbility ability, int permanentIndex, int xValue) {
        return validTargetService.computeValidTargetsForAbility(gameData, permanent.getCard(), ability, playerId,
                permanentIndex, List.of(), xValue);
    }

    /**
     * Why the activation of an ability whose only target is chosen by an opponent can't be announced: its activating
     * player named a target of their own, or none of {@code validTargets} is there for the opponent to choose (CR
     * 601.2c via 602.2b). Empty when it can.
     */
    public static Optional<GameText> checkOpponentChosenSoleTarget(UUID targetId, List<UUID> targetIds,
                                                                   ValidTargetsResponse validTargets) {
        if (targetId != null || (targetIds != null && !targetIds.isEmpty())) {
            return Optional.of(GameText.plain("The target is chosen by an opponent"));
        }
        if (validTargets.validPermanentIds().isEmpty() && validTargets.validPlayerIds().isEmpty()) {
            return Optional.of(GameText.plain("No legal target"));
        }
        return Optional.empty();
    }

    /**
     * Asks an opponent to choose the target {@code ability} of {@code permanent} says an opponent chooses: its only
     * target (Nova Pentacle), or its second once the activating player named the first (an opponent of the
     * activating player, or the first target's controller). The activation is made again with the chosen target once
     * the answer is in ({@link PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget},
     * {@link PermanentChoiceContext.ActivatedAbilityOpponentTarget}).
     *
     * @throws IllegalStateException when the announcement is illegal or no target can be chosen
     */
    public void askOpponentForTarget(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
                                     int permanentIndex, int abilityIndex, int xValue, UUID targetId,
                                     List<UUID> targetIds, Zone targetZone) {
        if (ability.getOpponentChosenTargetIndex() == 0) {
            if (!ability.isControllerChoosesOpponentForTarget()) {
                throw new IllegalStateException("The target chooser must be selected by the ability's controller");
            }
            ValidTargetsResponse validTargets = opponentChosenSoleTargets(gameData, playerId, permanent, ability,
                    permanentIndex, xValue);
            GameActionException.throwIfPresent(checkOpponentChosenSoleTarget(targetId, targetIds, validTargets));
            UUID choosingPlayerId = firstOpponent(gameData, playerId, "No opponent can choose the target");
            beginTargetChoice(gameData, choosingPlayerId, permanent, validTargets,
                    new PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget(
                            playerId, choosingPlayerId, permanent.getId(), abilityIndex, xValue, targetZone),
                    " — choose the target.");
            return;
        }
        if (targetIds != null && !targetIds.isEmpty()) {
            throw new IllegalStateException("Choose the first target separately");
        }
        if (targetId == null || ability.getOpponentChosenTargetIndex() != 1
                || ability.getMultiTargetFilters().isEmpty()) {
            throw new IllegalStateException("Invalid first target");
        }
        ValidTargetsResponse validFirstTargets = validTargetService.computeValidTargetsForAbility(
                gameData, permanent.getCard(), ability, playerId, permanentIndex, List.of(), xValue);
        if (!validFirstTargets.validPermanentIds().contains(targetId)
                && !validFirstTargets.validPlayerIds().contains(targetId)) {
            throw new IllegalStateException("Invalid first target");
        }
        UUID choosingPlayerId;
        if (ability.isControllerChoosesOpponentForTarget()) {
            choosingPlayerId = firstOpponent(gameData, playerId, "No opponent can choose the second target");
        } else {
            choosingPlayerId = gameQueryService.findPermanentController(gameData, targetId);
            if (choosingPlayerId == null || choosingPlayerId.equals(playerId)) {
                throw new IllegalStateException("The first target must be controlled by an opponent");
            }
        }
        ValidTargetsResponse validSecondTargets = validTargetService.computeValidTargetsForAbility(
                gameData, permanent.getCard(), ability, playerId, permanentIndex, List.of(targetId), xValue);
        if (validSecondTargets.validPermanentIds().isEmpty() && validSecondTargets.validPlayerIds().isEmpty()) {
            throw new IllegalStateException("No legal second target");
        }
        beginTargetChoice(gameData, choosingPlayerId, permanent, validSecondTargets,
                new PermanentChoiceContext.ActivatedAbilityOpponentTarget(
                        playerId, choosingPlayerId, permanent.getId(), abilityIndex, xValue, targetId, targetZone),
                " — choose the second target.");
    }

    private static UUID firstOpponent(GameData gameData, UUID playerId, String refusal) {
        return gameData.orderedPlayerIds.stream()
                .filter(opponentId -> !opponentId.equals(playerId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(refusal));
    }

    private void beginTargetChoice(GameData gameData, UUID choosingPlayerId, Permanent permanent,
                                   ValidTargetsResponse validTargets, PermanentChoiceContext context,
                                   String prompt) {
        GameText text = GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent)).text(prompt).build();
        if (!validTargets.validPlayerIds().isEmpty()) {
            playerInputService.beginAnyTargetChoice(gameData, choosingPlayerId, validTargets.validPermanentIds(),
                    validTargets.validPlayerIds(), context, text);
        } else {
            List<UUID> validIds = new ArrayList<>(validTargets.validPermanentIds());
            validIds.addAll(validTargets.validPlayerIds());
            playerInputService.beginPermanentChoice(gameData, choosingPlayerId, validIds, context, text);
        }
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Checks the spell {@code ability} of {@code permanent} targets on the stack, when it counters or otherwise targets
     * a spell. An X set by the discarded card's mana value is not known until the discard is paid, so a "with mana
     * value X" target is checked permissively then and again once the discard is paid (Kozilek, the Great Distortion).
     */
    public void validateSpellTarget(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
                                    UUID targetId, Zone targetZone, Integer announcedX, int xValue) {
        if (!ability.targetsSpellOnStack(targetZone)) {
            return;
        }
        boolean xFromDiscard = announcedX == null && ability.getEffects().stream()
                .anyMatch(effect -> effect instanceof HandCardCost cost && cost.trackManaValue());
        GameActionException.throwIfPresent(
                targetLegalityService.checkSpellTargetOnStack(gameData, targetId, TargetLegalityService.stackTargetFilter(
                        ability.getTargetFilter(), ability.getEffects()), playerId,
                        permanent, xFromDiscard ? null : Integer.valueOf(xValue), null, ability.getGainLink()));
    }

    /**
     * {@code request} with the one target it names for {@code ability} among its target cards, where an ability has the
     * cards of its target groups in graveyards, one card or several. An ability that targets nothing but them has every
     * target there, and none named is none of them.
     */
    ActivationRequest targetingCards(GameData gameData, ActivatedAbility ability, ActivationRequest request) {
        if (!AbilityStackEntryFactory.hasGraveyardTargetGroups(ability)) {
            return request;
        }
        UUID targetId = request.targetId();
        boolean onlyCards = ability.getTargetFilter() == null && ability.getMultiTargetFilters().isEmpty()
                && ability.getEffects().stream().allMatch(effect -> effect.targetSpec().declaredTarget() == null);
        if (!onlyCards && (targetId == null || gameQueryService.findGraveyardOwnerById(gameData, targetId) == null)) {
            return request;
        }
        ActivationRequest.Builder cards = request.toBuilder().targetZone(Zone.GRAVEYARD);
        return (targetId == null || !request.targetIds().isEmpty() ? cards
                : cards.targetId(null).targetIds(List.of(targetId))).build();
    }

    /**
     * Checks the targets a permanent's ability announces before any cost is paid (CR 601.2c via 602.2b): an Equipment
     * can't equip itself, cards in graveyards (exactly X when it says so), X targets, a group of targets, or its one target.
     *
     * @param activationEffects the effects of the mode chosen, or the ability's effects
     * @param xValue            the X the targets are judged with (the largest an exile-artifacts cost allows)
     */
    public void validatePermanentAbilityTargets(GameData gameData, UUID playerId, Permanent permanent,
                                                ActivatedAbility ability, List<CardEffect> activationEffects,
                                                UUID targetId, Zone targetZone, List<UUID> targetIds, int xValue) {
        GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                () -> checkPermanentAbilityTargets(gameData, playerId, permanent, ability, activationEffects,
                        targetId, targetZone, targetIds, xValue)));
    }

    private Optional<GameText> checkPermanentAbilityTargets(GameData gameData, UUID playerId, Permanent permanent,
                                                            ActivatedAbility ability, List<CardEffect> activationEffects,
                                                            UUID targetId, Zone targetZone, List<UUID> targetIds,
                                                            int xValue) {
        if (targetId != null && targetId.equals(permanent.getId())
                && ability.getEffects().stream().anyMatch(EquipEffect.class::isInstance)) {
            if (!gameQueryService.isCreature(gameData, permanent)) {
                return Optional.of(GameText.plain("Target must be a creature you control"));
            }
            return Optional.of(GameText.plain("An Equipment can't equip itself"));
        }
        Card card = permanent.getCard();
        boolean targetsGraveyard = targetZone == Zone.GRAVEYARD
                && AbilityStackEntryFactory.targetsGraveyardCards(ability);
        boolean usesTargetCardGroups = activationEffects.stream()
                .anyMatch(effect -> effect instanceof TargetCardGroupEffect groupedEffect
                        && !groupedEffect.targetGroups().isEmpty());
        // What a cost will set as it is paid isn't known yet (CR 602.2b); validateTargetWithCostX judges by it.
        Integer knownX = EffectResolution.costSetsX(ability.getEffects()) ? null : (Integer) xValue;
        boolean namesTargetIds = targetIds != null && !targetIds.isEmpty();
        if (targetsGraveyard && ability.isExactXTargets() && (targetIds == null ? 0 : targetIds.size()) != xValue) {
            return Optional.of(GameText.plain("Ability requires exactly X graveyard targets"));
        }
        if (targetsGraveyard && !usesTargetCardGroups && (ability.isMultiTarget() || namesTargetIds)) {
            return targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, activationEffects,
                    targetIds != null ? targetIds : List.of(), card.getId(), knownX,
                    ability.getMultiTargetConstraint(), ability.getGainLink());
        }
        if (ability.isExactXTargets()) {
            List<UUID> exactTargets = namesTargetIds ? targetIds : targetId != null ? List.of(targetId) : List.of();
            return targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability, exactTargets, card,
                    xValue, activationEffects);
        }
        if (ability.isMultiTarget() && ability.getMaxTargets() == 1 && !namesTargetIds) {
            return targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId, ability, activationEffects,
                    targetId, targetZone, card, xValue);
        }
        if (ability.isMultiTarget() || (ability.getMaxTargets() > 1 && targetIds != null)) {
            return targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability,
                    targetIds != null ? targetIds : List.of(), card, xValue, activationEffects);
        }
        if (targetZone == Zone.GRAVEYARD && namesTargetIds) {
            return targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, activationEffects,
                    targetIds, card.getId(), knownX, ability.getGainLink());
        }
        if (targetsGraveyard && targetId == null && ability.getMaxTargets() > 1) {
            // "Up to N target cards in graveyards" announced with no card: the ability's own target count says
            // whether zero is a legal number of targets (CR 601.2c via 602.2b).
            return targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability, List.of(), card, xValue,
                    activationEffects);
        }
        if (targetsGraveyard && targetId == null) {
            return targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, activationEffects,
                    List.of(), card.getId(), knownX, ability.getGainLink());
        }
        return targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId, ability, activationEffects,
                targetId, targetZone, card, xValue);
    }

    /**
     * Checks the targets of a permanent's ability again with the X that the objects chosen for its costs give it, before
     * any of them is paid.
     */
    public void validateTargetWithCostX(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
                                        List<CardEffect> activationEffects, UUID targetId, Zone targetZone,
                                        List<UUID> targetIds, int xValue) {
        GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                () -> AbilityStackEntryFactory.hasGraveyardTargetGroups(ability) && targetZone == Zone.GRAVEYARD
                        ? targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, activationEffects,
                        targetIds == null ? List.of() : targetIds, permanent.getCard().getId(), xValue,
                        ability.getGainLink())
                        : targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId, ability,
                        activationEffects, targetId, targetZone, permanent.getCard(), xValue)));
    }

    /**
     * Why the targets {@code request} announces aren't legal for {@code ability} of {@code card}, a card in a graveyard,
     * in exile or in the command zone (CR 601.2c via 602.2b); empty when they are. The targets are a group of permanents
     * or players, the cards in graveyards it targets ({@link ActivationRequest#targetIds()} with {@link Zone#GRAVEYARD}),
     * or its one target (a spell on the stack, a permanent, a player). A self-exiling graveyard ability may target its
     * own card, which is gone once its cost is paid.
     */
    public Optional<GameText> checkCardTargets(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                                               ActivationRequest request) {
        List<CardEffect> effects = ability.getEffects();
        if (AbilityStackEntryFactory.announcesTargetGroup(ability)) {
            return targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability, request.targetIds(), card,
                    request.x(), effects);
        }
        if (request.targetZone() == Zone.GRAVEYARD) {
            return targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, effects,
                    request.targetIds(), card.getId(), request.x(), ability.getGainLink());
        }
        if (ability.targetsSpellOnStack(null)) {
            Optional<GameText> refusal = targetLegalityService.checkSpellTargetOnStack(gameData, request.targetId(),
                    TargetLegalityService.stackTargetFilter(ability.getTargetFilter(), effects), playerId);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId, ability, effects,
                request.targetId(), null, card, request.x());
    }

    /**
     * Whether some choice of targets for {@code ability} of {@code card} at {@code source}, a card in a graveyard, in exile or in the
     * command zone, would pass {@link #checkCardTargets} with the X {@code xValue}: none when it may target nothing
     * (CR 601.2c via 602.2b), else one of its legal targets for a single target, or at least its minimum number of
     * legal targets for a group or cards in graveyards. An estimate made before anything is announced; the activation
     * checks the targets it is given.
     */
    public boolean cardTargetsExist(GameData gameData, UUID playerId, ActivationSource source, Card card,
                                    ActivatedAbility ability, int xValue) {
        ActivationRequest.Builder untargeted = ActivationRequest.from(source).xValue(xValue);
        if (checkCardTargets(gameData, playerId, card, ability, untargeted.build()).isEmpty()) {
            return true;
        }
        ValidTargetsResponse valid = validTargetService.computeValidTargetsForAbility(
                gameData, card, ability, playerId, -1, List.of(), xValue);
        List<UUID> candidates = new ArrayList<>(valid.validPermanentIds());
        candidates.addAll(valid.validPlayerIds());
        if (valid.validGraveyardCardIds() != null) {
            candidates.addAll(valid.validGraveyardCardIds());
        }
        if (valid.validExiledCardIds() != null) {
            candidates.addAll(valid.validExiledCardIds());
        }
        if (AbilityStackEntryFactory.announcesTargetGroup(ability) || AbilityStackEntryFactory.targetsGraveyardCards(ability)) {
            return !candidates.isEmpty() && candidates.size() >= valid.minTargets();
        }
        return candidates.stream().anyMatch(candidate ->
                checkCardTargets(gameData, playerId, card, ability, untargeted.targetId(candidate).build()).isEmpty());
    }

    /**
     * Checks the targets {@code request} announces for {@code ability} of {@code card}, a card in its owner's hand,
     * before any cost is paid (CR 601.2c via 602.2b): the cards in graveyards it targets
     * ({@link ActivationRequest#targetIds()} with {@link Zone#GRAVEYARD}), the group of targets it announces, X
     * targets, or its one target, a spell on the stack among them. A card discarded for its own cost was a card in a
     * hand when the targets were chosen, so it is never one of them.
     */
    public void validateHandTargets(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                                    ActivationRequest request) {
        GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                () -> checkHandTargets(gameData, playerId, card, ability, request)));
    }

    private Optional<GameText> checkHandTargets(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                                                ActivationRequest request) {
        List<CardEffect> effects = ability.getEffects();
        if (request.targetZone() == Zone.GRAVEYARD) {
            return targetLegalityService.checkMultiTargetGraveyardAbility(gameData, playerId, effects,
                    request.targetIds(), card.getId(), request.x(), ability.getMultiTargetConstraint(),
                    ability.getGainLink());
        }
        if (!request.targetIds().isEmpty()) {
            Optional<GameText> refusal = targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability,
                    request.targetIds(), card, request.x(), effects);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (ability.isExactXTargets()) {
            Optional<GameText> refusal = targetLegalityService.checkMultiTargetAbility(gameData, playerId, ability,
                    request.targetId() != null ? List.of(request.targetId()) : List.of(), card, request.x(), effects);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else {
            Optional<GameText> refusal = targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId,
                    ability, effects, request.targetId(), null, card, request.x());
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        // "Counter target spell or ability" (Nimble Obstructionist's cycling) with no target announced is the legal
        // choice of none for an ability that may target nothing (CR 601.2c).
        if (ability.isNeedsSpellTarget() && request.targetId() != null) {
            Optional<GameText> refusal = targetLegalityService.checkSpellTargetOnStack(gameData, request.targetId(),
                    TargetLegalityService.stackTargetFilter(ability.getTargetFilter(), effects), playerId);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /**
     * Checks the division of prevention among targets an ability announces (CR 601.2d): positive amounts summing to the
     * amount prevented, no more targets than that, each a legal target.
     */
    public void validatePreventionDivision(GameData gameData, UUID playerId, Permanent sourcePermanent,
                                           ActivatedAbility ability, List<CardEffect> abilityEffects, int xValue,
                                           Map<UUID, Integer> assignments) {
        GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                () -> checkPreventionDivision(gameData, playerId, sourcePermanent, ability, abilityEffects, xValue,
                        assignments)));
    }

    private Optional<GameText> checkPreventionDivision(GameData gameData, UUID playerId, Permanent sourcePermanent,
                                                       ActivatedAbility ability, List<CardEffect> abilityEffects,
                                                       int xValue, Map<UUID, Integer> assignments) {
        PreventDividedDamageEffect prevention = abilityEffects.stream()
                .filter(PreventDividedDamageEffect.class::isInstance)
                .map(PreventDividedDamageEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (prevention == null) {
            return Optional.empty();
        }
        Map<UUID, Integer> division = assignments == null ? Map.of() : assignments;
        int expectedAmount = amountEvaluationService.evaluate(gameData, prevention.amount(),
                new AmountContext(playerId, sourcePermanent, null, xValue, 0));
        int assignedAmount = division.values().stream().mapToInt(Integer::intValue).sum();
        // "Any number of targets" may be none (CR 107.1c, 115.6), which divides nothing.
        if (!division.isEmpty() && assignedAmount != expectedAmount) {
            return Optional.of(GameText.plain("Prevention assignments must sum to " + expectedAmount));
        }
        if (division.size() > expectedAmount) {
            return Optional.of(GameText.plain("Too many targets"));
        }
        for (Map.Entry<UUID, Integer> assignment : division.entrySet()) {
            if (assignment.getValue() == null || assignment.getValue() <= 0) {
                return Optional.of(GameText.plain("Each prevention assignment must be positive"));
            }
            Optional<GameText> refusal = targetLegalityService.checkActivatedAbilityTargeting(gameData, playerId,
                    ability, abilityEffects, assignment.getKey(), null, sourcePermanent.getCard(), xValue);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /**
     * Checks that the division {@code assignments} an activation announces names exactly the targets it names beside
     * it, so that each target gets at least one of what is divided (CR 601.2d via 602.2b). An ability whose targets are
     * the ones its division names may leave them out.
     *
     * @throws IllegalStateException when a target is assigned nothing or something that isn't a target is assigned some
     */
    public static void requireDivisionAmongTargets(ActivatedAbility ability, List<UUID> announcedTargets,
                                                   Map<UUID, Integer> assignments) {
        if (announcedTargets.isEmpty() && !AbilityDivision.listsTargets(ability)) {
            return;
        }
        if (!new HashSet<>(announcedTargets).equals(assignments.keySet())) {
            throw new IllegalStateException("Each target must receive at least one of what is divided, "
                    + "and nothing else may receive any");
        }
    }

    /**
     * The division of {@code total} among {@code targetIds} with one for each but the first, which gets the rest: the
     * only one for a single target or as many targets as the total, and one to judge the targets by before their player
     * chooses another.
     *
     * @throws IllegalStateException when there are more targets than there is to divide (CR 601.2d)
     */
    public static Map<UUID, Integer> leastDivision(List<UUID> targetIds, int total) {
        if (targetIds.size() > total) {
            throw new IllegalStateException("Too many targets to divide " + total + " among");
        }
        Map<UUID, Integer> division = new LinkedHashMap<>();
        for (UUID targetId : targetIds) {
            division.put(targetId, division.isEmpty() ? total - targetIds.size() + 1 : 1);
        }
        return division;
    }

    /** What {@code division} of {@code sourcePermanent}'s ability divides, its X being {@code xValue}. */
    public int divisionTotal(GameData gameData, UUID playerId, Permanent sourcePermanent, AbilityDivision division,
                             int xValue) {
        return amountEvaluationService.evaluate(gameData, division.total(),
                new AmountContext(playerId, sourcePermanent, null, xValue, 0));
    }

    /**
     * Asks {@code playerId} how {@code division} divides {@code total} among {@code targetIds}, one target at a time
     * (CR 601.2d via 602.2b); the answer completes the activation {@link GameData#pendingActivation} holds.
     */
    public void askDivision(GameData gameData, UUID playerId, Permanent sourcePermanent, AbilityDivision division,
                            List<UUID> targetIds, int total) {
        playerInputService.beginCounterDistributionAssignmentChoice(gameData, playerId,
                new ChoiceContext.CounterDistributionAssignment(
                        new ChoiceContext.CounterDistributionAssignment.Activation(sourcePermanent.getCard(),
                                List.of(division.effect())),
                        division.counterType(), targetIds, total, division.allowsPartialDistribution()));
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Checks the division of counters or damage among targets an ability announces (CR 601.2d): each target gets a
     * positive amount and is a legal target, and the amounts sum to the total divided (at most the total when the
     * ability may divide less; none when it may target nothing).
     *
     * @param deferAmountValidation whether the total is known only once a cost is paid (an X from the payment, the
     *                              unattached Equipment's), so only the targets and amounts are checked now
     */
    public void validateDivision(GameData gameData, UUID playerId, Permanent sourcePermanent,
                                 ActivatedAbility ability, List<CardEffect> abilityEffects, int xValue,
                                 Map<UUID, Integer> assignments, boolean deferAmountValidation) {
        GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                () -> checkDivision(gameData, playerId, sourcePermanent, ability, abilityEffects, xValue, assignments,
                        deferAmountValidation)));
    }

    private Optional<GameText> checkDivision(GameData gameData, UUID playerId, Permanent sourcePermanent,
                                             ActivatedAbility ability, List<CardEffect> abilityEffects, int xValue,
                                             Map<UUID, Integer> assignments, boolean deferAmountValidation) {
        Map<UUID, Integer> division = assignments == null ? Map.of() : assignments;
        for (CardEffect effect : abilityEffects) {
            if (!(effect instanceof DistributeCountersAmongTargetsEffect distribution)
                    || distribution.mode() != DivisionMode.CHOSEN || distribution.etbAssignments()) {
                continue;
            }
            int expectedAmount = amountEvaluationService.evaluate(gameData, distribution.total(),
                    new AmountContext(playerId, sourcePermanent, null, xValue, 0));
            int assignedAmount = 0;
            for (Map.Entry<UUID, Integer> assignment : division.entrySet()) {
                if (assignment.getValue() == null || assignment.getValue() <= 0) {
                    return Optional.of(GameText.plain("Each counter assignment must be positive"));
                }
                assignedAmount += assignment.getValue();
                Optional<GameText> refusal = targetLegalityService.checkActivatedAbilityTargeting(gameData,
                        playerId, ability, List.of(distribution), assignment.getKey(), null,
                        sourcePermanent.getCard(), xValue);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
            if (!deferAmountValidation && !(division.isEmpty() && distribution.allowsNoTargets())
                    && (distribution.allowsPartialDistribution()
                    ? assignedAmount > expectedAmount : assignedAmount != expectedAmount)) {
                return Optional.of(GameText.plain("Counter assignments must sum to " + expectedAmount));
            }
        }
        DealDividedDamageEffect dividedDamage = abilityEffects.stream()
                .filter(DealDividedDamageEffect.class::isInstance)
                .map(DealDividedDamageEffect.class::cast)
                .filter(effect -> effect.mode() == DivisionMode.CHOSEN && !effect.etbAssignments())
                .findFirst()
                .orElse(null);
        if (dividedDamage == null) {
            return Optional.empty();
        }
        boolean unattachesEquipment = abilityEffects.stream()
                .anyMatch(UnattachEquipmentFromSourceCost.class::isInstance);
        int expectedAmount = amountEvaluationService.evaluate(gameData, dividedDamage.totalDamage(),
                new AmountContext(playerId, sourcePermanent, null, xValue, 0));
        int assignedAmount = division.values().stream().mapToInt(Integer::intValue).sum();
        if (!deferAmountValidation && division.isEmpty() && unattachesEquipment) {
            return Optional.of(GameText.plain("At least one target must be chosen"));
        }
        if (!deferAmountValidation && assignedAmount != expectedAmount
                && !(division.isEmpty()
                && (dividedDamage.maxTargets() == 0 || (ability != null && ability.getMinTargets() == 0))
                && !unattachesEquipment)) {
            return Optional.of(GameText.plain("Damage assignments must sum to " + expectedAmount));
        }
        if (dividedDamage.maxTargets() > 0 && division.size() > dividedDamage.maxTargets()) {
            return Optional.of(GameText.plain("Too many targets"));
        }
        for (Map.Entry<UUID, Integer> assignment : division.entrySet()) {
            if (assignment.getValue() == null || assignment.getValue() <= 0) {
                return Optional.of(GameText.plain("Each damage assignment must be positive"));
            }
            Optional<GameText> refusal = targetLegalityService.checkActivatedAbilityTargeting(
                    gameData, playerId, ability, List.of(dividedDamage), assignment.getKey(), null,
                    sourcePermanent.getCard(), xValue);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }
}
