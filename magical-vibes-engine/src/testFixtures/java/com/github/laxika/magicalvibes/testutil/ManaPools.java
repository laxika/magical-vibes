package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaUnit;

import java.util.Map;
import java.util.function.Predicate;

/** Counts the mana of one kind in a {@link ManaPool}. */
public final class ManaPools {

    private ManaPools() {
    }

    /** The mana in {@code pool} whose unit {@code filter} accepts, restricted mana included. */
    public static int count(ManaPool pool, Predicate<ManaUnit> filter) {
        return pool.getUnits().entrySet().stream().filter(unit -> filter.test(unit.getKey()))
                .mapToInt(Map.Entry::getValue).sum();
    }

    /** The mana in {@code pool} carrying {@code rider}. */
    public static int riderManaTotal(ManaPool pool, ManaRider rider) {
        return count(pool, unit -> unit.riders().contains(rider));
    }

    /** The {@code color} mana in {@code pool} carrying {@code rider}. */
    public static int riderMana(ManaPool pool, ManaRider rider, ManaColor color) {
        return count(pool, unit -> unit.color() == color && unit.riders().contains(rider));
    }

    /** The unrestricted {@code color} mana in {@code pool} that lasts until {@code expiry}. */
    public static int manaLasting(ManaPool pool, ManaColor color, ManaExpiry expiry) {
        return count(pool, unit -> unit.color() == color && unit.isUnrestricted() && unit.expiry() == expiry);
    }
}
