package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

/**
 * Exiles every surviving token created by the source permanent: the stack entry's source permanent, which a "when
 * this leaves the battlefield" ability's entry keeps after the source is gone. {@code sourcePermanentId} names it for
 * the engine-built forms (the delayed end-step cleanup this queues, a token-copy handler's own entry); a card leaves
 * it {@code null}. The delayed form queues the cleanup for the beginning of the next end step. With
 * {@code others}, "then exile all other tokens created with this creature": the tokens an earlier step of the same
 * resolution created are kept (and stay created with the source).
 */
public record ExileTokensCreatedWithSourceEffect(UUID sourcePermanentId, boolean atNextEndStep, boolean others)
        implements CardEffect {

    public ExileTokensCreatedWithSourceEffect {
        if (others && (atNextEndStep || sourcePermanentId != null)) {
            throw new IllegalArgumentException("\"All other tokens\" is a card's immediate form");
        }
    }

    public ExileTokensCreatedWithSourceEffect() {
        this(null, false, false);
    }

    public ExileTokensCreatedWithSourceEffect(UUID sourcePermanentId, boolean atNextEndStep) {
        this(sourcePermanentId, atNextEndStep, false);
    }

    /**
     * "Then exile all other tokens created with this creature": every token created with the source but those an
     * earlier step of this resolution created.
     */
    public static ExileTokensCreatedWithSourceEffect allOthers() {
        return new ExileTokensCreatedWithSourceEffect(null, false, true);
    }

    public ExileTokensCreatedWithSourceEffect(UUID sourcePermanentId) {
        this(sourcePermanentId, false);
    }

    public ExileTokensCreatedWithSourceEffect(boolean atNextEndStep) {
        this(null, atNextEndStep);
    }
}
