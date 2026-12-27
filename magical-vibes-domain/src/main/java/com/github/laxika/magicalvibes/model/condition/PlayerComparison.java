package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import java.util.Objects;

/**
 * "[An opponent / each opponent / that player] has more [amount] than you": an amount about "you" read for other
 * players, each in turn as its "you", and compared with the same amount read for you. "You have more cards in hand than
 * each opponent" is that each opponent has fewer than you; "a player has more life than each other player" is
 * {@code Conditions.anyPlayer(Conditions.eachOpponentHasLess(life))}. Written with the factories of {@link Conditions}.
 *
 * <p>It isn't met when there is no such player, whatever the comparison would say of nobody's zero.
 *
 * @param players    the players compared with you
 * @param each       whether it has to hold for every one of them, instead of for at least one
 * @param amount     what is counted, for "you"
 * @param comparison how their amount compares with yours
 * @param margin     what is added to yours first: "at least four more creatures than you" is at least yours plus 4
 */
public record PlayerComparison(CountScope players, boolean each, DynamicAmount amount, Comparison comparison,
                               int margin) implements CombinedCondition {

    public PlayerComparison {
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(comparison, "comparison");
    }

    @Override
    public String conditionName() {
        return describe("");
    }

    @Override
    public String conditionNotMetReason() {
        return describe("not ");
    }

    private String describe(String negation) {
        return PlayerMeets.who(players, each) + ": " + AmountComparison.words(amount) + " " + negation
                + comparison.words() + " yours" + (margin == 0 ? "" : " plus " + margin);
    }
}
