package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SaheeliJewelOfAvishkar.class, Shock.class, GrizzlyBears.class})
class SaheeliJewelOfAvishkarTest extends BaseCardTest {

    private List<Permanent> thopters() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Thopter"))
                .toList();
    }

    @Test
    @DisplayName("Casting a noncreature spell creates a flying Thopter that has haste")
    void noncreatureSpellCreatesHastyThopter() {
        addCreatureReady(player1, new SaheeliJewelOfAvishkar());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(thopters()).hasSize(1);
        Permanent thopter = thopters().getFirst();
        assertThat(gqs.hasKeyword(gd, thopter, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, thopter, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Casting a creature spell creates no Thopter and the creature doesn't gain haste")
    void creatureSpellCreatesNoThopter() {
        addCreatureReady(player1, new SaheeliJewelOfAvishkar());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(thopters()).isEmpty();
        Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears")).findFirst().orElseThrow();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("An opponent's noncreature spell creates no Thopter")
    void opponentSpellCreatesNoThopter() {
        addCreatureReady(player1, new SaheeliJewelOfAvishkar());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(thopters()).isEmpty();
    }
}
