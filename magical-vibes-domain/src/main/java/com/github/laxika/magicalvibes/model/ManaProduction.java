package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.HashSet;
import java.util.Set;

/**
 * What every unit of mana one ability produces carries besides what its producer gives it (CR 106.6): the riders a
 * mana ability puts on all its mana ("when that mana is spent ... copy that spell", Sunken Palace), and the restriction
 * of mana a player gets by tapping another player's land (Piracy's "spend this mana only to cast spells"). A
 * replacement effect that changes the mana produced keeps both on all of it (CR 106.6, 106.6a). Opened on a pool with
 * {@link ManaPool#producing}, so each unit is added already carrying them.
 *
 * @param riders      riders every unit carries, on top of its own
 * @param restriction the restriction every unrestricted unit carries, or {@code null} for none; a unit restricted by
 *                    its producer keeps its own
 * @param expiry      when unspent units empty from the pool; {@link ManaExpiry#STEP} leaves that to their producer
 */
public record ManaProduction(Set<ManaRider> riders, ManaRestriction restriction, ManaExpiry expiry) {

    /** A production that adds nothing to the mana. */
    public static final ManaProduction NONE = new ManaProduction(Set.of(), null, ManaExpiry.STEP);

    public ManaProduction {
        riders = riders == null || riders.isEmpty() ? Set.of() : Set.copyOf(riders);
    }

    /** Mana each unit of which carries {@code riders}. */
    public static ManaProduction withRiders(Set<ManaRider> riders) {
        return new ManaProduction(riders, null, ManaExpiry.STEP);
    }

    /** Mana each unrestricted unit of which carries {@code restriction}. */
    public static ManaProduction restrictedTo(ManaRestriction restriction) {
        return new ManaProduction(Set.of(), restriction, ManaExpiry.STEP);
    }

    /** Whether this production adds nothing to the mana. */
    public boolean isNone() {
        return riders.isEmpty() && restriction == null && expiry == ManaExpiry.STEP;
    }

    /** {@code unit} as this production makes it: with its riders, its restriction when unrestricted, and its expiry. */
    public ManaUnit apply(ManaUnit unit) {
        ManaUnit produced = unit;
        if (!riders.isEmpty()) {
            Set<ManaRider> all = new HashSet<>(unit.riders());
            all.addAll(riders);
            produced = produced.withRiders(all);
        }
        if (restriction != null && produced.isUnrestricted()) {
            produced = produced.withRestriction(restriction);
        }
        if (expiry != ManaExpiry.STEP) {
            produced = produced.withExpiry(expiry);
        }
        return produced;
    }
}
