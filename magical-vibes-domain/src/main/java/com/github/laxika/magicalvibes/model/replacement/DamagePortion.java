package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Permanent;

import java.util.UUID;

/**
 * The part of a damage event dealt by one source. All combat damage of a step is dealt simultaneously (CR 510.2), and
 * so is the damage several creatures deal for one effect ("each deal damage equal to their power to target creature"),
 * so everything one recipient is dealt at once forms one event, and effects that care about the source ("if a source
 * would deal damage to you, prevent 1 of that damage") act on that source's portion.
 *
 * @param sourceId          the object dealing this portion: its permanent, or the card of a source without one
 * @param sourceSnapshot    its state when combat damage was assigned; {@code null} for noncombat damage
 * @param amount            the damage of this portion still to be dealt
 * @param counterDamage     the source deals this combat damage as counters or poison (infect, wither)
 * @param deathtouch        the source of this combat damage has deathtouch
 * @param unblocked         the source is an unblocked attacker
 * @param unpreventable     this source's damage can't be prevented
 * @param own               for noncombat damage, the damage this source would deal as an event of its own, which its
 *                          entry, source and result are read from; {@code null} for combat damage
 */
public record DamagePortion(UUID sourceId, Permanent sourceSnapshot, int amount, boolean counterDamage,
                            boolean deathtouch, boolean unblocked, boolean unpreventable, DamageEvent own) {

    /** One source's combat damage. */
    public DamagePortion(UUID sourceId, Permanent sourceSnapshot, int amount, boolean counterDamage,
                         boolean deathtouch, boolean unblocked, boolean unpreventable) {
        this(sourceId, sourceSnapshot, amount, counterDamage, deathtouch, unblocked, unpreventable, null);
    }

    /** The noncombat damage {@code own}, of one source, as a portion of an event it shares with other sources'. */
    static DamagePortion of(DamageEvent own) {
        return new DamagePortion(own.sourceId(), null, own.amount(), false, false, false, own.unpreventable(), own);
    }

    public DamagePortion withAmount(int newAmount) {
        return new DamagePortion(sourceId, sourceSnapshot, Math.max(0, newAmount), counterDamage, deathtouch,
                unblocked, unpreventable, own);
    }

    public DamagePortion copyForSimulation() {
        return new DamagePortion(sourceId, sourceSnapshot == null ? null : new Permanent(sourceSnapshot), amount,
                counterDamage, deathtouch, unblocked, unpreventable, own == null ? null : own.copyForSimulation());
    }
}
