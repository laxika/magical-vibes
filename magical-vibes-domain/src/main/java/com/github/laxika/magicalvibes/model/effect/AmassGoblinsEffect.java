package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * "Amass [subtype] N" (CR 701.47a), by the controller or by the first player {@link #amasser} names ("its controller
 * amasses Goblins X": {@link #by}). As it resolves, N is worked out and the amass resolves as steps of the same
 * resolution: a 0/0 black [subtype] Army token for that player when they control no Army creature, a CHOOSE step of
 * one Army creature they control (asked only when several could be chosen), N +1/+1 counters put on it by that player,
 * and the [subtype] granted to it. "The amassed Army" / "the Army you amassed" (CR 701.47c) is
 * {@code Subjects.thisWay(StepKind.CHOOSE)} after it. Nobody named amasses nothing.
 *
 * @param count   N, worked out once as the amass begins
 * @param subtype the Army's creature type ({@link CardSubtype#GOBLIN}, {@code ORC}, {@code ZOMBIE}, ...)
 * @param amasser who amasses; {@code Subjects.you()} by default
 */
public record AmassGoblinsEffect(DynamicAmount count, CardSubtype subtype, PlayerSubject amasser) implements CardEffect {

    public AmassGoblinsEffect(DynamicAmount count, CardSubtype subtype) {
        this(count, subtype, Subjects.you());
    }

    public AmassGoblinsEffect(DynamicAmount count) {
        this(count, CardSubtype.GOBLIN);
    }

    public AmassGoblinsEffect(int count) {
        this(new Fixed(count), CardSubtype.GOBLIN);
    }

    public AmassGoblinsEffect(int count, CardSubtype subtype) {
        this(new Fixed(count), subtype);
    }

    public AmassGoblinsEffect {
        if (count == null) {
            throw new IllegalArgumentException("Amass count must not be null");
        }
        if (subtype == null) {
            throw new IllegalArgumentException("Amass subtype must not be null");
        }
        if (count instanceof Fixed fixed && fixed.value() < 0) {
            throw new IllegalArgumentException("Amass count must not be negative");
        }
        Objects.requireNonNull(amasser, "amasser");
        if (amasser.declaresTarget()) {
            throw new IllegalArgumentException("The amassing player is named without a target: " + amasser);
        }
    }

    /** "{@code player} amasses [subtype] N": {@code controllerOf(target())} for "its controller amasses" (Azog). */
    public AmassGoblinsEffect by(PlayerSubject player) {
        return new AmassGoblinsEffect(count, subtype, player);
    }
}
