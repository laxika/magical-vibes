package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.VirtualManaPool;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    static final ActivationMana NONE = new ActivationMana(List.of(new ManaCost("{0}")), (cost, pool, taps) -> true, 0, 0,
            List.of(), false, null, null);

    /** Whether {@code pool} pays {@code cost}, besides its Phyrexian mana symbols and {@code taps} of its generic mana. */
    @FunctionalInterface
    interface Payment {
        boolean isMade(ManaCost cost, ManaPool pool, int taps);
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
