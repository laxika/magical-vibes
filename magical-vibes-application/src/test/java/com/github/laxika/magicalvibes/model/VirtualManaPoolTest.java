package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VirtualManaPoolTest {

    @Test
    @DisplayName("A mana creature tagged in every color it could make counts as the mana one tap makes")
    void creatureManaOvercountLowersTheCreatureManaTotal() {
        VirtualManaPool pool = new VirtualManaPool();
        ManaProvenance creatureSnow = ManaProvenance.of(ManaSourceTrait.CREATURE, ManaSourceTrait.SNOW);
        for (ManaColor color : ManaColor.COLORS) {
            pool.add(color, 1, creatureSnow);
        }
        pool.addCreatureManaOvercount(4);

        assertThat(pool.getSourceManaTotal(ManaSourceTrait.CREATURE)).isEqualTo(1);
        assertThat(pool.getSourceManaTotal(ManaSourceTrait.SNOW)).isEqualTo(5);
        assertThat(new VirtualManaPool(pool).getSourceManaTotal(ManaSourceTrait.CREATURE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Mutually exclusive abilities of one source lower the total and per-color amounts by their overcount")
    void flexibleAndPerColorOvercountsLowerTheReadAmounts() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.add(ManaColor.RED, 2);
        pool.add(ManaColor.GREEN, 1);
        pool.addFlexibleOvercount(1);
        pool.addPerColorOvercount(ManaColor.RED, 1);

        assertThat(pool.getTotal()).isEqualTo(2);
        assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
    }
}
