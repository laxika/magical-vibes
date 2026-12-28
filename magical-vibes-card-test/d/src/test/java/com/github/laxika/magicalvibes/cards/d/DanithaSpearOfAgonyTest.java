package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DanithaSpearOfAgony.class, GiantGrowth.class, GrizzlyBears.class, Shock.class})
class DanithaSpearOfAgonyTest extends BaseCardTest {

    private Permanent danitha;

    private void castShockAt(UUID targetId) {
        danitha = harness.addToBattlefieldAndReturn(player1, new DanithaSpearOfAgony());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, targetId);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("A spell that targets an opponent puts a +1/+1 counter on Danitha")
    void spellTargetingOpponentAddsCounter() {
        castShockAt(player2.getId());

        assertThat(danitha.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell that targets a creature an opponent controls puts a +1/+1 counter on Danitha")
    void spellTargetingOpponentsCreatureAddsCounter() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castShockAt(bears.getId());

        assertThat(danitha.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell that targets you does not trigger")
    void spellTargetingYouDoesNotTrigger() {
        castShockAt(player1.getId());

        assertThat(danitha.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A spell that targets a creature you control does not trigger")
    void spellTargetingOwnCreatureDoesNotTrigger() {
        danitha = harness.addToBattlefieldAndReturn(player1, new DanithaSpearOfAgony());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(danitha.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An opponent's spell that targets you does not trigger")
    void opponentsSpellDoesNotTrigger() {
        danitha = harness.addToBattlefieldAndReturn(player1, new DanithaSpearOfAgony());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(danitha.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
