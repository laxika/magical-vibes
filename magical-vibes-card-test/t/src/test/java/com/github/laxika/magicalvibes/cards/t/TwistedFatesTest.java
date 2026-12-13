package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MagnifyingGlass;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TwistedFates.class, Forest.class, GrizzlyBears.class, MagnifyingGlass.class})
class TwistedFatesTest extends BaseCardTest {

    private void prepare() {
        harness.setHand(player1, List.of(new TwistedFates()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Destroys target nonland permanent and puts a +1/+1 counter on each creature target player controls")
    void destroysAndPutsCounters() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new MagnifyingGlass());
        Permanent bear1 = addCreatureReady(player1, new GrizzlyBears());
        Permanent bear2 = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingBear = addCreatureReady(player2, new GrizzlyBears());
        prepare();

        harness.castAndResolveSorcery(player1, 0, List.of(artifact.getId(), player1.getId()));

        harness.assertInGraveyard(player2, "Magnifying Glass");
        assertThat(bear1.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bear2.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opposingBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Destroyed creature gets no counter when its controller is the target player")
    void destroyedCreatureGetsNoCounter() {
        Permanent victim = addCreatureReady(player2, new GrizzlyBears());
        Permanent other = addCreatureReady(player2, new GrizzlyBears());
        prepare();

        harness.castAndResolveSorcery(player1, 0, List.of(victim.getId(), player2.getId()));

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(other);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a land with the destroy")
    void cannotTargetLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        prepare();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(land.getId(), player1.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
}
