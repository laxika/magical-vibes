package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * Who helps pay an assist cost of a cast (CR 702.132a).
 *
 * @param playerId the other player its caster chose, {@code null} for none
 * @param mana     the generic mana that player pays, {@link #UNANSWERED} until they have said
 * @param paid     the mana they paid with, once they have
 */
public record CastAssist(UUID playerId, int mana, ManaPayment paid) {

    public static final int UNANSWERED = -1;

    /** The caster chose nobody. */
    public static final CastAssist NOBODY = new CastAssist(null, 0);

    /** {@code playerId} was chosen and hasn't said what they pay. */
    public static CastAssist asked(UUID playerId) {
        return new CastAssist(playerId, UNANSWERED);
    }

    public CastAssist(UUID playerId, int mana) {
        this(playerId, mana, ManaPayment.NONE);
    }

    /** This help once {@code payment} was made. */
    public CastAssist paidWith(ManaPayment payment) {
        return new CastAssist(playerId, mana, payment);
    }

    /** Whether the chosen player pays any mana. */
    public boolean pays() {
        return playerId != null && mana > 0;
    }
}
