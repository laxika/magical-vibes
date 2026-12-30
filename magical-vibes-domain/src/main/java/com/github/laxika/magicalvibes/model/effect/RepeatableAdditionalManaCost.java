package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

import java.util.Collection;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * SPELL-slot additional cast cost: "As an additional cost to cast this spell, you may pay
 * [cost A] and/or [cost B] any number of times" (Primitive Justice). Each repetition is one
 * payment of one of {@code manaCosts}; the caster announces the chosen payments as the spell is
 * cast and the engine appends them to the spell's total mana cost, exactly like escalate.
 *
 * <p>The spell's announced X is the number of targets the payments buy — {@code 1 + repetitions} —
 * so pairing this with {@code Card.targetX} makes the target group scale with the payments made.
 * The individual chosen payments are snapshotted onto the stack entry so that a resolution-time
 * {@link com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount} can read how
 * many times a particular option was paid (Primitive Justice's "you gain 1 life for each
 * additional {1}{G} you paid").
 *
 * @param multikicker whether the repeated payments are multikicker payments and therefore count
 *                    as kicks for kicked-spell triggers
 * @param paymentOptions the options the costs may be paid by, each with how often it may be paid and the cards a
 *                       payment of it takes
 */
public record RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker,
                                           List<PaymentOption> paymentOptions) implements CostEffect {

    /**
     * One mana cost that may be paid, up to {@code maxPayments} times, each payment also exiling {@code graveyardCards}
     * cards from the caster's graveyard and discarding {@code handCards} cards from their hand.
     */
    public record PaymentOption(String manaCost, boolean multikicker, int maxPayments, int graveyardCards,
                                int handCards) {
    }

    public RepeatableAdditionalManaCost {
        manaCosts = List.copyOf(manaCosts);
        paymentOptions = List.copyOf(paymentOptions);
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts) {
        this(manaCosts, false, Integer.MAX_VALUE);
    }

    /** Each of {@code manaCosts} may be paid up to {@code maxPaymentsPerCost} times. */
    public RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker, int maxPaymentsPerCost) {
        this(manaCosts, multikicker, options(manaCosts, multikicker, maxPaymentsPerCost, 0, 0));
    }

    private static List<PaymentOption> options(List<String> manaCosts, boolean multikicker, int maxPayments,
                                               int graveyardCards, int handCards) {
        return manaCosts.stream()
                .map(manaCost -> new PaymentOption(manaCost, multikicker, maxPayments, graveyardCards, handCards))
                .toList();
    }

    public static RepeatableAdditionalManaCost multikicker(List<String> manaCosts) {
        return new RepeatableAdditionalManaCost(manaCosts, true, Integer.MAX_VALUE);
    }

    /** Creates a repeatable zero-mana cost that exiles N cards from the caster's graveyard per payment. */
    public static RepeatableAdditionalManaCost graveyardExile(int cardCount) {
        if (cardCount < 1) {
            throw new IllegalArgumentException("cardCount must be positive");
        }
        List<String> manaCosts = List.of("{0}");
        return new RepeatableAdditionalManaCost(manaCosts, false,
                options(manaCosts, false, Integer.MAX_VALUE, cardCount, 0));
    }

    /** Creates a repeatable additional mana cost that also discards one card per payment. */
    public static RepeatableAdditionalManaCost withDiscard(List<String> manaCosts) {
        return new RepeatableAdditionalManaCost(manaCosts, false,
                options(manaCosts, false, Integer.MAX_VALUE, 0, 1));
    }

    /**
     * Creates an optional additional cost that may be paid at most once and isn't a kicker cost, such as offspring
     * (CR 702.175a). A second kicker cost (CR 702.33b) is {@code new RepeatableAdditionalManaCost(manaCosts, true, 1)},
     * so that paying it kicks the spell (CR 702.33d).
     */
    public static RepeatableAdditionalManaCost singlePayment(List<String> manaCosts) {
        return new RepeatableAdditionalManaCost(manaCosts, false, 1);
    }

    /**
     * How many single-payment options of {@code manaCost} the repeatable costs among {@code effects} declare: an
     * offspring instance added after them is paid by the payment of that mana that follows theirs (CR 702.175b).
     */
    public static int singlePaymentOptionCount(Collection<? extends CardEffect> effects, String manaCost) {
        return (int) effects.stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast)
                .flatMap(repeatable -> repeatable.paymentOptions().stream())
                .filter(option -> option.maxPayments() == 1 && option.manaCost().equals(manaCost))
                .count();
    }

    /**
     * The one cost {@code costs} are paid as: the payment options of each, in order, with the cards each option takes.
     */
    public static RepeatableAdditionalManaCost combine(List<RepeatableAdditionalManaCost> costs) {
        List<PaymentOption> options = costs.stream()
                .flatMap(cost -> cost.paymentOptions().stream())
                .toList();
        List<String> manaCosts = options.stream()
                .map(PaymentOption::manaCost)
                .distinct()
                .toList();
        boolean multikicker = options.stream().anyMatch(PaymentOption::multikicker);
        return new RepeatableAdditionalManaCost(manaCosts, multikicker, options);
    }

    /** The costs of this kind among {@code costs} as one ({@link #combine}); {@code null} when there is none. */
    public static RepeatableAdditionalManaCost among(List<? extends CardEffect> costs) {
        List<RepeatableAdditionalManaCost> repeatable = costs.stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast).toList();
        return repeatable.isEmpty() ? null : repeatable.size() == 1 ? repeatable.getFirst() : combine(repeatable);
    }

    /** Counts payments assigned to options that are multikicker payments. */
    public int multikickerPaymentCount(List<String> payments) {
        return total(payments, option -> option.multikicker() ? 1 : 0);
    }

    /**
     * The sum of {@code amount} over {@code payments}, each assigned to the first option of its mana cost that may
     * still be paid.
     */
    private int total(List<String> payments, ToIntFunction<PaymentOption> amount) {
        if (payments == null || payments.isEmpty()) {
            return 0;
        }
        int[] counts = new int[paymentOptions.size()];
        int total = 0;
        for (String payment : payments) {
            for (int i = 0; i < paymentOptions.size(); i++) {
                PaymentOption option = paymentOptions.get(i);
                if (option.manaCost().equals(payment) && counts[i] < option.maxPayments()) {
                    counts[i]++;
                    total = Math.addExact(total, amount.applyAsInt(option));
                    break;
                }
            }
        }
        return total;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
