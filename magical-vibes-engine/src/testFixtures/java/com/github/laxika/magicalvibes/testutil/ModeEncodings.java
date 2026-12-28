package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The number a cast announces for a choice of modes that may repeat, for a test that knows how many modes the card
 * offers and not the modal effect itself: a stand-in modal of the same shape encodes the choice.
 */
public final class ModeEncodings {

    private ModeEncodings() {
    }

    /** {@code modeIndices} of a "choose N, you may choose the same mode more than once" card with {@code optionCount} modes. */
    public static int repeated(int optionCount, int... modeIndices) {
        return encode(ChooseOneEffect.withRepeatedModes(options(optionCount), modeIndices.length), modeIndices);
    }

    /** {@code modeIndices} of a card with {@code optionCount} modes that lets up to {@code max} be chosen, repeats included. */
    public static int repeatedUpTo(int max, int optionCount, int... modeIndices) {
        return encode(ChooseOneEffect.upToWithRepeatedModes(options(optionCount), max), modeIndices);
    }

    /** {@code modeIndices} of a card whose modes cost {@code modeCosts} of a budget of {@code budget}. */
    public static int budgeted(int budget, List<Integer> modeCosts, int... modeIndices) {
        return encode(ChooseOneEffect.budgetedModes(options(modeCosts.size()), modeCosts, budget), modeIndices);
    }

    private static List<ChooseOneEffect.ChooseOneOption> options(int count) {
        return Collections.nCopies(count, new ChooseOneEffect.ChooseOneOption("mode", new DrawCardEffect(1)));
    }

    private static int encode(ChooseOneEffect modal, int... modeIndices) {
        return modal.encodingOf(Arrays.stream(modeIndices).boxed().toList())
                .orElseThrow(() -> new IllegalArgumentException("Not a choice of modes this card allows"));
    }
}
