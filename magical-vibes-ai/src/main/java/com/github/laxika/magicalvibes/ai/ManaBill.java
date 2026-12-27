package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;

import java.util.Set;
import java.util.UUID;

/**
 * A mana cost an AI pays that is neither a spell's nor an ability's: one asked for as an effect resolves, a tax on
 * attacking or blocking, a special action's.
 *
 * @param x        the X it is paid with, 0 for a cost with no {X}
 * @param xColor   the only color of mana that may be spent on X, {@code null} for any
 * @param life     the life paid besides the mana, which no mana ability may take
 * @param excluded the permanents that give no mana
 * @param kept     the permanents that must not be given up for it
 */
public record ManaBill(ManaCost cost, int x, ManaColor xColor, int life, ManaPaidFor paidFor, PaymentWorth worth,
                       Set<UUID> excluded, Set<UUID> kept) {

    public ManaBill(ManaCost cost, ManaPaidFor paidFor, PaymentWorth worth) {
        this(cost, 0, null, 0, paidFor, worth, Set.of(), Set.of());
    }

    public ManaBill withX(int newX) {
        return new ManaBill(cost, newX, xColor, life, paidFor, worth, excluded, kept);
    }

    /** This bill with only mana of {@code color}, any when {@code null}, spent on its X. */
    public ManaBill withXColor(ManaColor color) {
        return new ManaBill(cost, x, color, life, paidFor, worth, excluded, kept);
    }

    public ManaBill besidesLife(int newLife) {
        return new ManaBill(cost, x, xColor, newLife, paidFor, worth, excluded, kept);
    }

    public ManaBill excluding(Set<UUID> permanentIds) {
        return new ManaBill(cost, x, xColor, life, paidFor, worth, permanentIds, kept);
    }

    public ManaBill keeping(Set<UUID> permanentIds) {
        return new ManaBill(cost, x, xColor, life, paidFor, worth, excluded, permanentIds);
    }
}
