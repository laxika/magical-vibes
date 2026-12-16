package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ManaPoolFlashbackOnlyManaTest {

    @Test
    @DisplayName("Flashback-only mana is restricted mana outside the ordinary pool")
    void flashbackOnlyManaIsRestricted() {
        ManaPool pool = new ManaPool();
        new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(pool, ManaColor.RED, 2);

        assertThat(pool.get(ManaColor.RED)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance, ManaColor.RED)).isEqualTo(2);
        assertThat(new ManaCost("{R}").canPay(pool)).isFalse();
    }

    @Test
    @DisplayName("A payment that accepts flashback-only mana spends it first and leaves the rest restricted")
    void acceptedPaymentSpendsFlashbackOnlyManaFirst() {
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.RED, 1);
        new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(pool, ManaColor.RED, 2);

        new ManaCost("{R}").pay(pool, ManaSpendContext.NONE
                .acceptingRestrictions(Set.of(new ManaRestriction.FlashbackSpellsFromGraveyard())), 0);

        assertThat(pool.getRestrictedMana(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance, ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
    }
}
