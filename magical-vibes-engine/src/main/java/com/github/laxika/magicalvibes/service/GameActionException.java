package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A game action that can't be taken, with a reason that may name a face-down object. The reason is kept as
 * {@link GameText}, so it is rendered for the player whose action failed, who may be allowed to look at an object
 * every other player only sees face down (CR 708.5, 708.6).
 *
 * <p>{@link #getMessage()} is the public rendering, so code that catches any {@link IllegalStateException} (AI
 * legality probes, tests) never reads a hidden name. Only the edge that answers the sender renders it with
 * {@link #messageFor(UUID)}.
 */
public class GameActionException extends IllegalStateException {

    private final transient GameText text;

    /** An action that failed for the reason {@code text}. */
    public GameActionException(GameText text) {
        super(Objects.requireNonNull(text).renderPublic());
        this.text = text;
    }

    /** Refuses the action a rule gives a {@code reason} against; does nothing when it is empty, the action being legal. */
    public static void throwIfPresent(Optional<GameText> reason) {
        reason.ifPresent(text -> {
            throw new GameActionException(text);
        });
    }

    /** The reason, with its references. */
    public GameText text() {
        return text;
    }

    /** The reason as {@code viewerId}, the player who sent the failed action, reads it. */
    public String messageFor(UUID viewerId) {
        return text.renderFor(viewerId);
    }
}
