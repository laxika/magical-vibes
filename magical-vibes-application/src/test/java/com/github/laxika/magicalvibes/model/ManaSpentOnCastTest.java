package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.testutil.SpentMana;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ManaSpentOnCastTest {

    @Test
    @DisplayName("Mana of two colors is of two colors, however much of each was spent")
    void countsEachColorOnce() {
        ManaSpentOnCast spent = SpentMana.of(ManaColor.WHITE, 1).plus(SpentMana.of(ManaColor.BLACK, 3));

        assertThat(spent.colorCount()).isEqualTo(2);
        assertThat(spent.total()).isEqualTo(4);
        assertThat(spent.ofColor(ManaColor.BLACK)).isEqualTo(3);
        assertThat(spent.ofColor(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Colorless mana counts as mana spent but isn't of a color")
    void colorlessIsNoColor() {
        ManaSpentOnCast spent = SpentMana.of(ManaColor.COLORLESS, 5).plus(SpentMana.of(ManaColor.BLACK, 1));

        assertThat(spent.colorCount()).isEqualTo(1);
        assertThat(spent.total()).isEqualTo(6);
    }

    @Test
    @DisplayName("Mana from a Treasure is mana from an artifact too")
    void treasuresAreArtifacts() {
        ManaSpentOnCast spent = SpentMana.of(ManaColor.RED, 2, ManaSourceTrait.TREASURE)
                .plus(SpentMana.of(ManaColor.RED, 1, ManaSourceTrait.ARTIFACT));

        assertThat(spent.treasure()).isEqualTo(2);
        assertThat(spent.artifact()).isEqualTo(3);
    }

    @Test
    @DisplayName("Mana from another payment adds to every count")
    void plusAddsWhatEachPaymentSpent() {
        ManaSpentOnCast spent = SpentMana.of(ManaColor.GREEN, 1, ManaSourceTrait.SNOW, ManaSourceTrait.CREATURE)
                .plus(SpentMana.of(ManaColor.GREEN, 2, ManaSourceTrait.SNOW))
                .plus(SpentMana.of(ManaColor.WHITE, 1, ManaSourceTrait.CAVE))
                .plus(SpentMana.of(ManaColor.WHITE, 1, ManaSourceTrait.DESERT));

        assertThat(spent.snow()).isEqualTo(3);
        assertThat(spent.snowByColor()).isEqualTo(Map.of(ManaColor.GREEN, 3));
        assertThat(spent.creature()).isEqualTo(1);
        assertThat(spent.cave()).isEqualTo(1);
        assertThat(spent.desert()).isEqualTo(1);
    }

    @Test
    @DisplayName("A payment of nothing spent no mana")
    void emptyPayment() {
        assertThat(ManaSpentOnCast.of(ManaPayment.NONE, Map.of())).isSameAs(ManaSpentOnCast.NONE);
        assertThat(ManaSpentOnCast.NONE.total()).isZero();
    }
}
