package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ConvokePaymentSupportTest {

    private static final Set<ManaColor> WHITE_BLUE = Set.of(ManaColor.WHITE, ManaColor.BLUE);

    @Test
    @DisplayName("A creature's color the cost has no mana for doesn't stop its other color from paying")
    void unneededColorIsIgnored() {
        assertThat(choose("{W}{W}{W}", poolWithFlexibleSource(), List.of(WHITE_BLUE)))
                .containsExactly(ManaColor.WHITE);
    }

    @Test
    @DisplayName("A multicolored creature pays only one mana")
    void multicoloredCreaturePaysOnce() {
        assertThat(choose("{W}{W}{U}", poolWithFlexibleSource(), List.of(WHITE_BLUE)))
                .containsExactly(ManaColor.BLUE);
        assertThat(choose("{W}{W}{W}{U}", poolWithFlexibleSource(), List.of(WHITE_BLUE))).isNull();
    }

    @Test
    @DisplayName("A creature none of whose colors the cost needs can't pay its colored mana")
    void otherColorsPayNothing() {
        assertThat(choose("{W}{W}{W}", poolWithFlexibleSource(), List.of(Set.of(ManaColor.BLUE, ManaColor.RED))))
                .isNull();
    }

    @Test
    @DisplayName("Creatures pay the cost's colored mana even when the pool could pay all of it")
    void prefersColoredManaThePoolCoversToo() {
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.GREEN, 4);
        Set<ManaColor> green = Set.of(ManaColor.GREEN);

        assertThat(choose("{2}{G}", pool, List.of(green, green))).containsExactly(ManaColor.GREEN, null);
        assertThat(choose("{2}{G/W}", pool, List.of(green, green))).containsExactly(ManaColor.GREEN, null);
        assertThat(choose("{2}{G}", pool, List.of(WHITE_BLUE, green))).containsExactly(null, ManaColor.GREEN);
    }

    /** {W} and one mana of either {W} or {B}. */
    private static ManaPool poolWithFlexibleSource() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.add(ManaColor.WHITE);
        pool.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.WHITE), 1), Map.of(ManaUnit.plain(ManaColor.BLACK), 1)));
        return pool;
    }

    private static List<ManaColor> choose(String cost, ManaPool pool, List<Set<ManaColor>> colors) {
        return ConvokePaymentSupport.choose(new ManaCost(cost), pool, ManaSpendContext.NONE, 0, colors);
    }
}
