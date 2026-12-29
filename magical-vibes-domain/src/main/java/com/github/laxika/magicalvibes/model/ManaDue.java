package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Objects;

/**
 * The mana of a cast's total cost as its payment found it (CR 601.2f, 601.2h): whatever cost the cast pays, its
 * additional costs, every cost change, its X and the mana its caster chose to pay in another way (convoke, delve, life
 * for Phyrexian symbols) taken into account. What a player who activates mana abilities before paying needs
 * (CR 601.2g).
 *
 * @param manaCost          the mana symbols to pay, no {X} among them
 * @param containsX         whether the cost had an {X}, for mana that pays only such costs
 * @param additionalGeneric the generic mana to pay besides them, less when negative
 * @param paidFor           the spell, or the play of a land that has a mana cost, the mana is paid for, by which restricted mana judges the payment
 * @param permissions       how the mana may be spent on it (CR 609.4b)
 * @param life              the life the cast pays besides, which mana abilities that take life must leave (CR 119.4)
 */
public record ManaDue(String manaCost, boolean containsX, int additionalGeneric, ManaPaidFor paidFor,
                      ManaSpendPermissions permissions, int life) {

    public ManaDue {
        Objects.requireNonNull(manaCost, "manaCost");
        Objects.requireNonNull(paidFor, "paidFor");
        permissions = permissions == null ? ManaSpendPermissions.NONE : permissions;
    }

    /**
     * What is due, with no life paid besides, of {@code cost}, each {X} in it {@code xValue}, with {@code additionalGeneric} more generic mana, once
     * {@code convoke} has paid its part: the color of each creature or artifact tapped for it, {@code null} for one that
     * pays only generic mana.
     */
    public static ManaDue of(ManaCost cost, int xValue, int additionalGeneric, List<ManaColor> convoke,
                             ManaPaidFor paidFor, ManaSpendPermissions permissions) {
        ManaCost left = cost;
        int generic = additionalGeneric + xValue * cost.getXSymbolCount();
        for (ManaColor contribution : convoke) {
            if (contribution == null || contribution == ManaColor.COLORLESS) {
                generic--;
            } else {
                left = left.reducedBy(new ManaCost("{" + contribution.getCode() + "}"));
            }
        }
        return new ManaDue(left.toManaCostString().replace("{X}", ""), cost.hasX(), generic - left.getUnusedReduction(), paidFor,
                permissions, 0);
    }

    /** This with {@code more} generic mana to pay besides. */
    public ManaDue withMoreGeneric(int more) {
        return more == 0 ? this
                : new ManaDue(manaCost, containsX, additionalGeneric + more, paidFor, permissions, life);
    }

    /** This for a cast that pays {@code newLife} life besides. */
    public ManaDue besidesLife(int newLife) {
        return newLife == life ? this
                : new ManaDue(manaCost, containsX, additionalGeneric, paidFor, permissions, newLife);
    }

    /** {@link #manaCost()}, marked as one that contained {X} when it did. */
    public ManaCost cost() {
        ManaCost cost = new ManaCost(manaCost);
        return containsX ? cost.asAnnouncedXCost() : cost;
    }
}
