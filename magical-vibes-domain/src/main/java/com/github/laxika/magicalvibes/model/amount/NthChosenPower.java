package com.github.laxika.magicalvibes.model.amount;

/**
 * "Equal to the power of the second creature they chose": the power of the {@code position}th permanent the player the
 * amount is evaluated for chose in the most recent choice step of the resolving entry (its CHOOSE step's choices, in the
 * order that player made them; {@code Subjects.nthChosenByEach} names the same permanent). That player is "you", or
 * "they" of a verb that evaluates its amount for each player who acts ({@code PutCountersEffect.evaluatedForEach()}
 * with counters put by each controller). The permanent is read as it is, else as it last existed on the battlefield
 * (CR 608.2h); a negative power is 0 (CR 107.1b). 0 when that player chose fewer, and outside a resolution.
 *
 * @param position which of that player's choices, counted from 1
 */
public record NthChosenPower(int position) implements DynamicAmount {

    public NthChosenPower {
        if (position < 1) {
            throw new IllegalArgumentException("A chooser's choices are counted from the first: " + position);
        }
    }
}
