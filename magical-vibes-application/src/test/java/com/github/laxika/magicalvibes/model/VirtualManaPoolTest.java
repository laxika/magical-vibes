package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        assertThat(pool.copy().getSourceManaTotal(ManaSourceTrait.CREATURE)).isEqualTo(1);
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

    private static final ManaRestriction CREATURES = new ManaRestriction.CreatureSpells();

    private static ManaSpendContext creatureSpell() {
        return ManaSpendContext.of(ManaSpendContext.Purpose.SPELL).acceptingRestrictions(Set.of(CREATURES));
    }

    /** What a land that adds {C}, or two mana of any color for creature spells, can make. */
    private static List<Map<ManaUnit, Integer>> colorlessOrTwoForCreatures() {
        List<Map<ManaUnit, Integer>> outputs = new ArrayList<>();
        outputs.add(Map.of(ManaUnit.plain(ManaColor.COLORLESS), 1));
        ManaColor.COLORS.forEach(color -> outputs.add(Map.of(ManaUnit.plain(color).withRestriction(CREATURES), 2)));
        return outputs;
    }

    @Test
    @DisplayName("A source of restricted or other mana counts as much of each as one tap makes, and not both")
    void oneOfRestrictedAndPlainMana() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.add(ManaColor.GREEN, 1);
        pool.addOneOf(colorlessOrTwoForCreatures());

        assertThat(pool.getTotal()).isEqualTo(2);
        assertThat(pool.getMostMana()).isEqualTo(3);
        assertThat(new ManaCost("{G}{G}{R}").canPay(pool, creatureSpell(), 0)).isTrue();
        assertThat(new ManaCost("{1}{G}{G}{R}").canPay(pool, creatureSpell(), 0)).isFalse();
        assertThat(new ManaCost("{G}{R}").canPay(pool, ManaSpendContext.of(ManaSpendContext.Purpose.SPELL), 0)).isFalse();
        assertThat(new ManaCost("{1}{G}").canPay(pool, ManaSpendContext.of(ManaSpendContext.Purpose.SPELL), 0)).isTrue();
    }

    @Test
    @DisplayName("A copy keeps what sources of restricted mana can't make at once")
    void copyKeepsRestrictedOvercounts() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.addOneOf(colorlessOrTwoForCreatures());

        VirtualManaPool copy = pool.copy();

        assertThat(copy.getMostMana()).isEqualTo(2);
        assertThat(copy.isUpperBound()).isTrue();
        assertThat(new ManaCost("{3}").canPay(copy, creatureSpell(), 0)).isFalse();
    }

    @Test
    @DisplayName("Trying Phyrexian symbols on a copy pays only one of them from a source of either color, the other with life")
    void copyPaysOnePhyrexianSymbolFromOneSource() {
        VirtualManaPool potential = new VirtualManaPool();
        potential.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.WHITE), 1),
                Map.of(ManaUnit.plain(ManaColor.BLACK), 1)));
        ManaPool pool = potential;

        assertThat(new ManaCost("{W/P}{B/P}").payPhyrexianManaAuto(pool.copy(), ManaSpendContext.NONE, 0)).isEqualTo(2);
        assertThat(pool.getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Mana made of the pool's own mana raises its total by what is gained and never lowers it")
    void outputsPaidFromThePool() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.add(ManaColor.BLUE, 2);

        pool.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.RED), 1, ManaUnit.plain(ManaColor.WHITE), 1)), List.of(1),
                new ManaPool());
        assertThat(pool.getTotal()).isEqualTo(3);

        pool.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.GREEN), 1)), List.of(2), new ManaPool());
        assertThat(pool.getTotal()).isEqualTo(3);
        assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
    }
}
