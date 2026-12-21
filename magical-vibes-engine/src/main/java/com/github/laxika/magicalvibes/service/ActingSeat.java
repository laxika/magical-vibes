package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;

import java.util.UUID;

/**
 * Whose decision a player's message is while one player may control another (CR 724). {@code senderId} is the player
 * who sent the message; {@code seatId} is the player the message decides for: the controlled player when the sender
 * controls that player and the controlled player is the one deciding now (CR 724.5), otherwise the sender themselves,
 * who keeps making their own decisions (CR 724.8).
 *
 * <p>A player who controls themselves controls nobody here (the Mindslaver ruling: gaining control of yourself doesn't
 * really do anything). Pure lookups over {@link GameData}; the caller holds the game's monitor.
 */
public record ActingSeat(UUID senderId, UUID seatId) {

    /** The refusal a player another player controls gets for any decision of their own (CR 724.5). */
    public static final String CONTROLLED_SENDER_REFUSAL = "Another player is making your decisions";

    /**
     * The seat {@code senderId}'s message decides for now: the controlled player's when {@code senderId} controls that
     * player and the controlled player is deciding now — the active interaction's deciding player while one is open,
     * otherwise the priority holder (CR 724.5); otherwise the sender's own (CR 724.8).
     */
    public static ActingSeat of(GameData gameData, UUID senderId) {
        UUID controlledId = controlledPlayer(gameData);
        if (controlledId == null || !senderId.equals(gameData.mindControllerPlayerId())) {
            return new ActingSeat(senderId, senderId);
        }
        return controlledId.equals(decidingPlayer(gameData))
                ? new ActingSeat(senderId, controlledId)
                : new ActingSeat(senderId, senderId);
    }

    /**
     * As {@link #of}, refusing a sender another player controls: every decision of theirs is that player's to make
     * (CR 724.5).
     *
     * @throws IllegalStateException with {@link #CONTROLLED_SENDER_REFUSAL} when another player controls the sender
     */
    public static ActingSeat forDecision(GameData gameData, UUID senderId) {
        if (controllerOf(gameData, senderId) != null) {
            throw new IllegalStateException(CONTROLLED_SENDER_REFUSAL);
        }
        return of(gameData, senderId);
    }

    /** Whether the message decides for a player other than its sender. */
    public boolean forAnotherPlayer() {
        return !seatId.equals(senderId);
    }

    /** The seat as a {@link Player}, named as the game knows that player. */
    public Player seat(GameData gameData) {
        return new Player(seatId, gameData.playerIdToName.get(seatId));
    }

    /** Who answers a prompt {@code decidingPlayerId} is told to decide: their controller when another player controls
     *  them (CR 724.5), otherwise that player. */
    public static UUID decisionRecipient(GameData gameData, UUID decidingPlayerId) {
        UUID controllerId = controllerOf(gameData, decidingPlayerId);
        return controllerId != null ? controllerId : decidingPlayerId;
    }

    /**
     * Who sends a decision {@code seat} is to make, for a caller that plays a seat's moves itself (an AI simulation):
     * the player controlling {@code seat} when the controller's message would now be taken as {@code seat}'s
     * ({@link #of}; the engine refuses the controlled player's own decisions, CR 724.5), otherwise {@code seat}
     * themselves. Never a player whose message would decide for someone other than {@code seat}.
     */
    public static Player senderFor(GameData gameData, Player seat) {
        UUID controllerId = controllerOf(gameData, seat.getId());
        if (controllerId == null || !seat.getId().equals(of(gameData, controllerId).seatId())) {
            return seat;
        }
        return new Player(controllerId, gameData.playerIdToName.get(controllerId));
    }

    /** The player another player controls now, or {@code null}: none when nobody does or a player controls themselves. */
    public static UUID controlledPlayer(GameData gameData) {
        UUID controlledId = gameData.mindControlledPlayerId();
        UUID controllerId = gameData.mindControllerPlayerId();
        return controlledId == null || controllerId == null || controlledId.equals(controllerId) ? null : controlledId;
    }

    /** The player controlling {@code playerId} now, or {@code null} when no other player controls them. */
    public static UUID controllerOf(GameData gameData, UUID playerId) {
        return playerId != null && playerId.equals(controlledPlayer(gameData)) ? gameData.mindControllerPlayerId() : null;
    }

    /**
     * The player {@code viewerId} also sees for while they control that player: whatever that player may see about
     * objects in the game, the controller may see too (CR 724.4). {@code null} when {@code viewerId} controls nobody
     * else. For the whole control, whoever is deciding at the moment — not a decision seat; see {@link #of}.
     */
    public static UUID alsoSeesFor(GameData gameData, UUID viewerId) {
        UUID controlledId = controlledPlayer(gameData);
        return controlledId != null && viewerId != null && viewerId.equals(gameData.mindControllerPlayerId())
                ? controlledId : null;
    }

    /**
     * The player whose plays {@code viewerId}'s game state offers, for the whole control: the controlled player for
     * its controller, {@code null} for a player another player controls (that player makes their decisions, CR 724.5,
     * so they are offered none), otherwise the viewer themselves. Whole-duration like {@link #alsoSeesFor}, not the
     * moment-level decision seat of {@link #of}: the client shows the controlled player's hand to the controller for
     * the whole control, so the offers must match that hand.
     */
    public static UUID viewSeat(GameData gameData, UUID viewerId) {
        if (viewerId == null || controllerOf(gameData, viewerId) != null) {
            return null;
        }
        UUID controlledId = alsoSeesFor(gameData, viewerId);
        return controlledId != null ? controlledId : viewerId;
    }

    /** The player deciding now: the open interaction's deciding player, otherwise the priority holder; or {@code null}. */
    private static UUID decidingPlayer(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active != null) {
            return active.decidingPlayerId();
        }
        return gameData.waitingForSubgame ? null : gameData.currentPriorityPlayerId();
    }
}
