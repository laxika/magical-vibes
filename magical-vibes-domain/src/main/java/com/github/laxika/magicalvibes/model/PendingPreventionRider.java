package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.UUID;

/**
 * What a prevention effect still does for the damage it prevented in the damage event being dealt (CR 615.5). The
 * damage of one event is dealt at once, so what the effect prevented for each recipient and source is added up here,
 * and the rest of the effect happens once, for the total, when the event has been dealt.
 *
 * @param effect            what identifies the prevention effect among those of the event
 * @param prevented         the damage it prevented so far
 * @param lifeGainPlayerId  the player who gains that much life, or {@code null}
 * @param token             the token created for each 1 damage prevented, or {@code null}
 * @param tokenControllerId the player who creates the tokens, or {@code null}
 * @param tokenSetCode      the set code of the created tokens' cards, or {@code null}
 * @param reflection        the damage dealt for it ("deals that much damage to the source's controller"), with an
 *                          amount of 0, or {@code null}
 */
public record PendingPreventionRider(
        @InCopies(value = InCopies.Treatment.SHARED, why = "Only compared.") Object effect, int prevented,
        UUID lifeGainPlayerId, CreateTokenEffect token, UUID tokenControllerId, String tokenSetCode,
        EyeForAnEyeReflection reflection) {

    /** The rider "you gain life equal to the damage prevented this way" of {@code effect}. */
    public static PendingPreventionRider lifeGain(Object effect, UUID playerId, int prevented) {
        return new PendingPreventionRider(effect, prevented, playerId, null, null, null, null);
    }

    public PendingPreventionRider withPrevented(int newPrevented) {
        return new PendingPreventionRider(effect, newPrevented, lifeGainPlayerId, token, tokenControllerId,
                tokenSetCode, reflection);
    }

    /** Whether {@code other} is the same rider of the same effect, whatever each prevented. */
    public boolean isSameRider(PendingPreventionRider other) {
        return withPrevented(0).equals(other.withPrevented(0));
    }
}
