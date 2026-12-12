package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvatarOfBurgeoningEchoes.class, LilianaVess.class, Forest.class, GrizzlyBears.class})
class AvatarOfBurgeoningEchoesTest extends BaseCardTest {

    @Test
    @DisplayName("Landfall empowers Jace 2, creating a Jace token with 2 loyalty")
    void landfallEmpowersJace() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(jaces()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    @Test
    @DisplayName("An opponent's land entering does not empower Jace")
    void opponentLandDoesNotTrigger() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);

        harness.playLand(player2, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(jaces()).isEmpty();
    }

    @Test
    @DisplayName("Planeswalkers you control gain -10: put a +1/+1 counter on target creature for each land you control")
    void grantedMinusTen() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 12);
        Permanent bears = gd.playerBattlefields.get(player2.getId()).getFirst();

        harness.activateAbility(player1, 1, 3, null, bears.getId());
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The granted -10 can't be activated with fewer than 10 loyalty")
    void cannotActivateWithoutEnoughLoyalty() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 9);
        Permanent bears = gd.playerBattlefields.get(player1.getId()).get(2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The granted -10 can only target a creature")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        liliana().setCounterCount(CounterType.LOYALTY, 10);
        Permanent forest = gd.playerBattlefields.get(player1.getId()).get(2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private List<Permanent> jaces() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
