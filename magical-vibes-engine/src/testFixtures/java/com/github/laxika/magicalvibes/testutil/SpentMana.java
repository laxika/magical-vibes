package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.ManaUnit;

import java.util.Map;

/** Mana spent to cast a spell, for tests that put the spell or its permanent into the game without casting it. */
public final class SpentMana {

    private SpentMana() {
    }

    /** {@code amount} mana of {@code color} from a source with {@code traits}. */
    public static ManaSpentOnCast of(ManaColor color, int amount, ManaSourceTrait... traits) {
        return ManaSpentOnCast.of(new ManaPayment(
                Map.of(ManaUnit.of(color, ManaProvenance.of(traits)), amount)), Map.of());
    }
}
