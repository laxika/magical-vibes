package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ManaPoolFlashbackOnlyManaTest {

    @Test
    @DisplayName("Promoted flashback-only mana is spendable as ordinary mana")
    void promotedFlashbackOnlyManaIsSpendable() {
        ManaPool pool = new ManaPool();
        pool.addFlashbackOnlyMana(ManaColor.RED, 2);

        pool.promoteFlashbackOnlyMana();

        assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
        assertThat(pool.getFlashbackOnlyManaTotal()).isZero();
    }

    @Test
    @DisplayName("Restoring puts back the unspent flashback-only mana, counting it as spent first")
    void restoreKeepsUnspentFlashbackOnlyMana() {
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.RED, 1);
        pool.addFlashbackOnlyMana(ManaColor.RED, 2);
        ManaPool.FlashbackOnlyManaState state = pool.promoteFlashbackOnlyMana();

        pool.remove(ManaColor.RED);
        pool.restorePromotedFlashbackOnlyMana(state);

        assertThat(pool.getFlashbackOnlyMana(ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
    }
}
