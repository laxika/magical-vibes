package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExileCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardRevealedInHandEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * The steps of activating an ability of a card in its owner's hand that no other zone has, for the
 * {@link AbilityActivationPipeline}: the card's own part of the cost (discarding it, revealing it, exiling it, or none
 * when it stays in hand), the timing a hand ability is restricted to, and the events a discarded or cycled card makes
 * once the ability is on the stack. Suspending a card (CR 116.2f) and discarding Circling Vultures (CR 116.2e) are
 * special actions listed among the card's hand abilities; they are taken here, without the stack, the activation
 * prohibitions, the restrictions on an ability's use or the "whenever a player activates an ability" triggers.
 */
@Slf4j
@Service
public class HandAbilitySteps {

    private final AbilityActivationService abilityActivationService;
    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;
    private final GraveyardService graveyardService;
    private final ExileService exileService;
    private final CardRevealService cardRevealService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    public HandAbilitySteps(@Lazy AbilityActivationService abilityActivationService,
                            @Lazy GameQueryService gameQueryService,
                            @Lazy CastingPermissionService castingPermissionService,
                            @Lazy GraveyardService graveyardService, @Lazy ExileService exileService,
                            @Lazy CardRevealService cardRevealService,
                            @Lazy TriggeredAbilityQueueService triggeredAbilityQueueService,
                            @Lazy ETBTokenTargetService etbTokenTargetService,
                            @Lazy PlayerInputService playerInputService, @Lazy GameLogService gameLogService,
                            @Lazy GameMutationCoordinator mutationCoordinator) {
        this.abilityActivationService = abilityActivationService;
        this.gameQueryService = gameQueryService;
        this.castingPermissionService = castingPermissionService;
        this.graveyardService = graveyardService;
        this.exileService = exileService;
        this.cardRevealService = cardRevealService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.etbTokenTargetService = etbTokenTargetService;
        this.playerInputService = playerInputService;
        this.gameLogService = gameLogService;
        this.mutationCoordinator = mutationCoordinator;
    }

    /** Whether {@code ability} of a card in hand is a special action (suspend, Circling Vultures), not an ability. */
    static boolean isSpecialAction(ActivatedAbility ability) {
        return ability.isSuspendsSourceFromHand() || ability.isDiscardSourceAsSpecialAction();
    }

    /**
     * Takes the special action {@code ability} of {@code card} in {@code player}'s hand stands for: suspending it
     * with its time counters, the X {@code request} announces for suspend X (CR 702.62a), which only a card its player
     * could begin to cast may be (CR 116.2f); or discarding Circling Vultures (CR 116.2e). Its mana is paid; nothing
     * goes on the stack, and the player keeps priority (CR 117.3c).
     */
    void takeSpecialAction(GameData gameData, Player player, Card card, ActivatedAbility ability,
                           ActivationRequest request) {
        UUID playerId = player.getId();
        int xValue = request.x();
        if (ability.isSuspendsSourceFromHand()) {
            validateMaySuspend(gameData, playerId, card, ability, xValue);
        }
        if (ability.getManaCost() != null) {
            abilityActivationService.validateManaCostForSourceCard(gameData, playerId, card, ability.getManaCost(),
                    xValue, 0);
            abilityActivationService.payManaCostForSourceCard(gameData, playerId, card, ability.getManaCost(),
                    xValue, 0);
        }
        gameData.playerHands.get(playerId).remove(card);
        if (ability.isSuspendsSourceFromHand()) {
            exileService.exileCard(gameData, playerId, card);
            gameData.setExiledCardCounters(card.getId(), CounterType.TIME,
                    ability.isSuspendTimeCountersFromX() ? xValue : ability.getSuspendTimeCounters());
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " suspends ", card, "."));
            log.info("Game {} - {} suspends {} from hand", gameData.id, player.getUsername(), card.getName());
        } else {
            graveyardService.discardCard(gameData, playerId, card, false);
            gameData.discardCausedByOpponent = false;
            gameData.discarded(playerId, card, false);
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " discards ", card, "."));
            log.info("Game {} - {} discards {} as a special action", gameData.id, player.getUsername(),
                    card.getName());
        }
        gameData.priorityPassedBy.clear();
        processPendingMayAbilities(gameData);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Suspend X needs an X of at least 1, and suspending a card needs that its player could begin to cast it from
     * their hand now: every prohibition on casting it, its timing included, stops suspending it (CR 702.62a).
     */
    private void validateMaySuspend(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                                    int xValue) {
        if (ability.isSuspendTimeCountersFromX() && xValue < 1) {
            throw new IllegalStateException("Suspend X requires X to be at least 1");
        }
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        if (!castingPermissionService.isSpellCastingAllowed(gameData, playerId, card)
                || !castingPermissionService.canCastWithTiming(gameData, playerId, card,
                playerId.equals(gameData.activePlayerId), mainPhase, gameData.stack.isEmpty())) {
            throw new IllegalStateException("This card cannot be suspended at this time");
        }
    }

    /**
     * Refuses {@code ability} of a card in {@code playerId}'s hand outside the time it may be activated (CR 602.5d):
     * as a sorcery (unless an effect lets its player ignore that, Terry Pin), during its player's turn, or during
     * their upkeep (forecast).
     */
    void validateTiming(GameData gameData, UUID playerId, ActivatedAbility ability) {
        switch (ability.getTimingRestriction()) {
            case SORCERY_SPEED -> {
                if (gameQueryService.canActivateAbilityAtInstantSpeed(gameData, playerId, ability)) {
                    return;
                }
                if (!playerId.equals(gameData.activePlayerId)) {
                    throw new IllegalStateException("This ability can only be activated at sorcery speed");
                }
                if (gameData.currentStep != TurnStep.PRECOMBAT_MAIN
                        && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN) {
                    throw new IllegalStateException(
                            "This ability can only be activated at sorcery speed during your main phase");
                }
                if (!gameData.stack.isEmpty()) {
                    throw new IllegalStateException("This ability can only be activated when the stack is empty");
                }
            }
            case ONLY_DURING_YOUR_TURN -> {
                if (!playerId.equals(gameData.activePlayerId)) {
                    throw new IllegalStateException("This ability can only be activated during your turn");
                }
            }
            case ONLY_DURING_YOUR_UPKEEP -> {
                if (!playerId.equals(gameData.activePlayerId) || gameData.currentStep != TurnStep.UPKEEP) {
                    throw new IllegalStateException("This ability can only be activated during your upkeep");
                }
            }
            case null, default -> {
            }
        }
    }

    /**
     * Pays the part of {@code ability}'s cost that is {@code card} itself, once its other costs are paid: revealing it
     * (forecast), exiling it from the hand (Elvish Spirit Guide; an ability that lets the card be cast from exile finds
     * it by its link), discarding it (cycling, channel, Faerie Macabre), or nothing for an ability whose card stays in
     * hand (ninjutsu, whose card is revealed by its own effect).
     *
     * @return whether {@code card} was discarded: its discard and cycle events are {@link #afterActivated}'s
     */
    boolean paySourceCost(GameData gameData, Player player, Card card, ActivatedAbility ability) {
        UUID playerId = player.getId();
        if (ability.isRevealsSourceFromHand()) {
            revealSourceFromHand(gameData, playerId, card);
            return false;
        }
        if (ability.isSourceStaysInHand() || ability.isNinjutsuAbility()) {
            return false;
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || !hand.remove(card)) {
            throw new IllegalStateException("Source card is no longer in hand");
        }
        if (ability.isExilesSourceFromHand()) {
            exileService.exileCard(gameData, playerId, card);
            gameData.exiledCards.replaceAll(exiled -> exiled.card().getId().equals(card.getId())
                    ? exiled.withAbilityLink(ExileCast.OWN_HAND_ABILITY_LINK)
                    : exiled);
            return false;
        }
        UUID previousCyclingCard = gameData.cardEnteringGraveyardByCycling;
        if (ability.isCyclingAbility()) {
            gameData.cardEnteringGraveyardByCycling = card.getId();
        }
        try {
            // A cost isn't an effect: Library of Leng doesn't apply to it.
            graveyardService.discardCard(gameData, playerId, card, false);
        } finally {
            gameData.cardEnteringGraveyardByCycling = previousCyclingCard;
        }
        gameData.discardCausedByOpponent = false;
        return true;
    }

    /**
     * Reveals a hand ability's source card to all players. A reveal made during upkeep (forecast) stays visible to the
     * opponents until that upkeep ends.
     */
    private void revealSourceFromHand(GameData gameData, UUID playerId, Card card) {
        cardRevealService.revealToAllPlayers(gameData, playerId, GameEventFact.RevealZone.HAND, List.of(card));
        if (gameData.currentStep == TurnStep.UPKEEP) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onCard(card.getName(), null, playerId,
                    new CardRevealedInHandEffect(), card.getId(), Zone.HAND, Duration.UNTIL_END_OF_UPKEEP));
        }
    }

    /**
     * Once the ability of {@code card} is on the stack: a card its cost discarded was discarded, and a cycled one
     * cycled, so the abilities those trigger go on the stack above it, the "when you cycle" trigger with the targets
     * {@code request} announced for it ({@link ActivatedAbility#isCyclingTriggerTargets()}); then the "you may"
     * abilities waiting to be answered are asked.
     */
    void afterActivated(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                        ActivationRequest request, int xValue, boolean discarded) {
        if (discarded) {
            gameData.discarded(playerId, card, ability.isCyclingAbility());
            if (ability.isCyclingAbility()) {
                gameData.rulesEvents.occur(new LibraryEvent.Cycled(playerId, card, xValue,
                        ability.isCyclingTriggerTargets() ? ability : null, announcedTargets(request)));
                triggeredAbilityQueueService.beginStackDoorChoices(gameData);
                if (!gameData.interaction.isAwaitingInput()) {
                    etbTokenTargetService.processNextETBSpellTargetTrigger(gameData);
                }
                if (!gameData.interaction.isAwaitingInput()) {
                    triggeredAbilityQueueService.processNextSpellGraveyardTargetTrigger(gameData);
                }
            }
        }
        processPendingMayAbilities(gameData);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /** The targets {@code request} announces, or {@code null} when it announces none. */
    private static List<UUID> announcedTargets(ActivationRequest request) {
        if (!request.targetIds().isEmpty()) {
            return request.targetIds();
        }
        return request.targetId() != null ? List.of(request.targetId()) : null;
    }

    private void processPendingMayAbilities(GameData gameData) {
        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
        }
    }
}
