package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.ManaUnit;

import java.util.Map;

/** Mana that was spent, for tests that put a spell, its permanent or an ability into the game without paying for it. */
public final class SpentMana {

    private SpentMana() {
    }

    /** {@code amount} mana of {@code color} from a source with {@code traits}. */
    public static ManaSpentOnCast of(ManaColor color, int amount, ManaSourceTrait... traits) {
        return ManaSpentOnCast.of(payment(color, amount, traits), Map.of());
    }

    /** A payment of {@code amount} mana of {@code color} from a source with {@code traits}. */
    public static ManaPayment payment(ManaColor color, int amount, ManaSourceTrait... traits) {
        return new ManaPayment(Map.of(ManaUnit.of(color, ManaProvenance.of(traits)), amount));
    }
}
