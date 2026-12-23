package com.github.laxika.magicalvibes.model.effect;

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
 * @param maxPaymentsPerCost maximum number of times each declared cost may be paid
 * @param repeatedGraveyardCardCount when positive, each payment also exiles this many cards
 *                                   from the controller's graveyard; the payment option should
 *                                   use a zero-mana symbol such as {@code {0}}
 * @param repeatedHandCardCount when positive, each payment also discards this many cards from
 *                              the controller's hand
 */
public record RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker,
                                            int maxPaymentsPerCost,
                                            List<PaymentOption> paymentOptions,
                                            int repeatedGraveyardCardCount,
                                            int repeatedHandCardCount) implements CostEffect {

    /**
     * One mana cost that may be paid, up to {@code maxPayments} times, each payment also exiling {@code graveyardCards}
     * cards from the caster's graveyard and discarding {@code handCards} cards from their hand.
     */
    public record PaymentOption(String manaCost, boolean multikicker, int maxPayments, int graveyardCards,
                                int handCards) {

        public PaymentOption(String manaCost, boolean multikicker, int maxPayments) {
            this(manaCost, multikicker, maxPayments, 0, 0);
        }
    }

    public RepeatableAdditionalManaCost {
        manaCosts = List.copyOf(manaCosts);
        paymentOptions = paymentOptions == null || paymentOptions.isEmpty()
                ? manaCosts.stream()
                        .map(manaCost -> new PaymentOption(manaCost, multikicker, maxPaymentsPerCost,
                                repeatedGraveyardCardCount, repeatedHandCardCount))
                        .toList()
                : List.copyOf(paymentOptions);
        if (repeatedGraveyardCardCount < 0) {
            throw new IllegalArgumentException("repeatedGraveyardCardCount cannot be negative");
        }
        if (repeatedHandCardCount < 0) {
            throw new IllegalArgumentException("repeatedHandCardCount cannot be negative");
        }
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker,
                                        int maxPaymentsPerCost, List<PaymentOption> paymentOptions,
                                        int repeatedGraveyardCardCount) {
        this(manaCosts, multikicker, maxPaymentsPerCost, paymentOptions,
                repeatedGraveyardCardCount, 0);
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts) {
        this(manaCosts, false, Integer.MAX_VALUE, null, 0);
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker) {
        this(manaCosts, multikicker, Integer.MAX_VALUE, null, 0);
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker,
                                        int maxPaymentsPerCost) {
        this(manaCosts, multikicker, maxPaymentsPerCost, null, 0);
    }

    public RepeatableAdditionalManaCost(List<String> manaCosts, boolean multikicker,
                                        int maxPaymentsPerCost, List<PaymentOption> paymentOptions) {
        this(manaCosts, multikicker, maxPaymentsPerCost, paymentOptions, 0);
    }

    public static RepeatableAdditionalManaCost multikicker(List<String> manaCosts) {
        return new RepeatableAdditionalManaCost(manaCosts, true, Integer.MAX_VALUE);
    }

    /** Creates a repeatable zero-mana cost that exiles N cards from the caster's graveyard per payment. */
    public static RepeatableAdditionalManaCost graveyardExile(int cardCount) {
        if (cardCount < 1) {
            throw new IllegalArgumentException("cardCount must be positive");
        }
        return new RepeatableAdditionalManaCost(List.of("{0}"), false, Integer.MAX_VALUE, null, cardCount, 0);
    }

    /** Creates a repeatable additional mana cost that also discards one card per payment. */
    public static RepeatableAdditionalManaCost withDiscard(List<String> manaCosts) {
        return new RepeatableAdditionalManaCost(manaCosts, false, Integer.MAX_VALUE, null, 0, 1);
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
     * The one cost {@code costs} are paid as: the payment options of each, in order, with the cards each option takes
     * ({@link #graveyardCards}, {@link #handCards}), which the combined cost doesn't state for every payment.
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
        int maxPaymentsPerCost = options.stream()
                .mapToInt(PaymentOption::maxPayments)
                .min()
                .orElse(Integer.MAX_VALUE);
        return new RepeatableAdditionalManaCost(manaCosts, multikicker, maxPaymentsPerCost, options, 0, 0);
    }

    /** The graveyard cards {@code payments}, the mana costs paid, exile together. */
    public int graveyardCards(List<String> payments) {
        return total(payments, PaymentOption::graveyardCards);
    }

    /** The hand cards {@code payments}, the mana costs paid, discard together. */
    public int handCards(List<String> payments) {
        return total(payments, PaymentOption::handCards);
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
}
