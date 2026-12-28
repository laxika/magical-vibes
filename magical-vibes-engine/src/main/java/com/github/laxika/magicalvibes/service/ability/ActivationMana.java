package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.VirtualManaPool;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.function.Function;

/**
 * The mana an activation that is legal in every other way takes, its total cost locked in (CR 601.2f via 602.2b), to
 * be judged against any pool, one that is only imagined too.
 *
 * @param costs             the mana costs one of which it takes: more than one when it is that of a card still to be chosen
 * @param mostLifeSymbols   how many Phyrexian mana symbols its player could pay with 2 life each
 * @param mostTaps          how much of its generic mana taps of {@code tappable} could pay for a waterbend cost
 *                          (CR 701.67a)
 * @param multicoloredMana  whether one more mana must come from a source that could make several colors
 */
public record ActivationMana(List<ManaCost> costs, Payment payment, int mostLifeSymbols, int mostTaps,
                             List<UUID> tappable, boolean multicoloredMana, GameText notEnoughMana,
                             GameText notEnoughLife) {

    /** An activation that takes no mana. */
    static final ActivationMana NONE = new ActivationMana(List.of(new ManaCost("{0}")), new Payment(pool -> null,
            ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY), 0, null, 0), 0, 0, List.of(), false, null, null);

    /**
     * How the mana is paid.
     *
     * @param contexts    the payment made from a pool, which may spend the restricted mana in that pool it meets
     * @param context     that of the pool this mana is judged against
     * @param xValue      the X announced
     * @param xColors     the only colors that may pay for X, {@code null} for any
     * @param moreGeneric the generic mana added to the cost
     */
    record Payment(Function<ManaPool, ManaSpendContext> contexts, ManaSpendContext context, int xValue,
                   Set<ManaColor> xColors, int moreGeneric) {

        /** Whether {@code pool} pays {@code cost}, besides its Phyrexian mana symbols and {@code taps} of its generic mana. */
        private boolean isMade(ManaCost cost, ManaPool pool, int taps) {
            if (context.purpose() == ManaSpendContext.Purpose.SPECIAL_ACTION) {
                return cost.canPayForSpecialAction(pool, context);
            }
            return xColors != null && cost.hasX() ? cost.canPay(pool, context, xValue, xColors, moreGeneric - taps)
                    : cost.canPay(pool, context, xValue, moreGeneric - taps);
        }
    }

    /**
     * This mana judged against pools that hold mana of the kinds in {@code pool}: only the restricted mana that was in the
     * pool an activation was judged with may be spent on it.
     */
    public ActivationMana withManaOf(ManaPool pool) {
        return this == NONE ? this : new ActivationMana(costs, new Payment(payment.contexts(),
                payment.contexts().apply(pool), payment.xValue(), payment.xColors(), payment.moreGeneric()),
                mostLifeSymbols, mostTaps, tappable, multicoloredMana, notEnoughMana, notEnoughLife);
    }

    /** Whether mana with {@code restriction} may be spent on this. */
    public boolean spends(ManaRestriction restriction) {
        return costs.stream().anyMatch(cost -> cost.spends(payment.context(), restriction));
    }

    /** Whether {@code pool} pays this mana, with at most this many Phyrexian mana symbols and taps besides. */
    public boolean isPaidBy(ManaPool pool, int lifeSymbols, int taps) {
        return refusal(pool, Math.min(lifeSymbols, mostLifeSymbols), Math.min(taps, mostTaps)).isEmpty();
    }

    /** Why {@code pool} can't pay this mana with all the life and taps its player has for it, empty when it can. */
    Optional<GameText> refusal(ManaPool pool) {
        return refusal(pool, mostLifeSymbols, mostTaps);
    }

    private Optional<GameText> refusal(ManaPool pool, int lifeSymbols, int taps) {
        ManaPool paying = pool == null ? new ManaPool() : pool;
        if (multicoloredMana) {
            if (paying.getSourceManaTotal(ManaSourceTrait.MULTICOLORED) < 1) {
                return Optional.of(GameText.plain(
                        "One mana must come from a source that could produce two or more colors"));
            }
            paying = paying instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(paying);
            paying.removeMulticoloredSourceMana();
        }
        GameText reason = notEnoughMana;
        for (ManaCost cost : costs) {
            if (!payment.isMade(cost, paying, taps)) {
                continue;
            }
            if (!cost.hasPhyrexianMana() || isSettledBy(paying, cost, lifeSymbols, taps)) {
                return Optional.empty();
            }
            reason = notEnoughLife;
        }
        return Optional.of(reason);
    }

    private boolean isSettledBy(ManaPool pool, ManaCost cost, int lifeSymbols, int taps) {
        for (int symbols = 0; symbols <= Math.min(cost.getPhyrexianManaCount(), lifeSymbols); symbols++) {
            if (cost.withPhyrexianSymbolsSettled(symbols).stream()
                    .anyMatch(settled -> payment.isMade(settled, pool, taps))) {
                return true;
            }
        }
        return false;
    }
}
