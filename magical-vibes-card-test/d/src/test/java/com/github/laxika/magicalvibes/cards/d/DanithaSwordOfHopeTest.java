package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DanithaSwordOfHope.class, GiantGrowth.class, GrizzlyBears.class, LeoninScimitar.class, Ornithopter.class})
class DanithaSwordOfHopeTest extends BaseCardTest {

    private int handSize() {
        return gd.playerHands.get(player1.getId()).size();
    }

    @Test
    @DisplayName("Casting an Equipment spell draws a card")
    void equipmentSpellDrawsCard() {
        harness.addToBattlefield(player1, new DanithaSwordOfHope());
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(handSize()).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting a spell that targets a creature you control draws a card")
    void spellTargetingOwnCreatureDrawsCard() {
        harness.addToBattlefield(player1, new DanithaSwordOfHope());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(handSize()).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell that targets an opponent's creature does not trigger")
    void spellTargetingOpponentsCreatureDoesNotTrigger() {
        harness.addToBattlefield(player1, new DanithaSwordOfHope());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(handSize()).isZero();
    }

    @Test
    @DisplayName("A non-Equipment artifact spell does not trigger")
    void nonEquipmentArtifactDoesNotTrigger() {
        harness.addToBattlefield(player1, new DanithaSwordOfHope());
        harness.setHand(player1, List.of(new Ornithopter()));

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(handSize()).isZero();
    }

    @Test
    @DisplayName("Triggers only once each turn")
    void triggersOnlyOnceEachTurn() {
        harness.addToBattlefield(player1, new DanithaSwordOfHope());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth(), new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castInstant(player1, 0, bears.getId());
        resolveAllTriggers();
        assertThat(handSize()).isEqualTo(2);

        harness.castInstant(player1, 0, bears.getId());
        resolveAllTriggers();
        assertThat(handSize()).isEqualTo(1);
    }
}
