package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.UUID;

/**
 * The part of a damage event dealt by one source. All combat damage of a step is dealt simultaneously (CR 510.2), and
 * so is the damage several creatures deal for one effect ("each deal damage equal to their power to target creature"),
 * so everything one recipient is dealt at once forms one event, and effects that care about the source ("if a source
 * would deal damage to you, prevent 1 of that damage") act on that source's portion.
 *
 * @param sourceId      the object dealing this portion: its permanent, or the card of a source without one
 * @param amount        the damage of this portion still to be dealt
 * @param unblocked     the source is an unblocked attacker
 * @param unpreventable this source's damage can't be prevented
 * @param own           the damage this source would deal as an event of its own, which its entry and source are read
 *                      from; its amount and recipient are this portion's and its event's
 */
public record DamagePortion(UUID sourceId, int amount, boolean unblocked, boolean unpreventable, DamageEvent own) {

    /** The noncombat damage {@code own}, of one source, as a portion of an event it shares with other sources'. */
    static DamagePortion of(DamageEvent own) {
        return new DamagePortion(own.sourceId(), own.amount(), false, own.unpreventable(), own);
    }

    /** {@code amount} combat damage of the creature that is {@code entry}'s source permanent. */
    public static DamagePortion combat(StackEntry entry, int amount, boolean unblocked, boolean unpreventable) {
        return new DamagePortion(entry.getSourcePermanentId(), amount, unblocked, unpreventable,
                DamageEvent.combatBy(entry));
    }

    public DamagePortion withAmount(int newAmount) {
        return new DamagePortion(sourceId, Math.max(0, newAmount), unblocked, unpreventable, own);
    }

    public DamagePortion copyForSimulation() {
        return new DamagePortion(sourceId, amount, unblocked, unpreventable, own.copyForSimulation());
    }
}
