package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.cards.s.ScavengingOoze;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WayOfTheWarlord.class, LilianaVess.class, ScavengingOoze.class, Forest.class})
class WayOfTheWarlordTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        harness.setHand(player1, List.of(new WayOfTheWarlord()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(5));
    }

    @Test
    @DisplayName("Granted −4 deals 2 damage to the target creature and 2 to the target player")
    void minusFourHitsCreatureAndPlayer() {
        Permanent liliana = readyLiliana(player1);
        Permanent ooze = harness.addToBattlefieldAndReturn(player2, new ScavengingOoze());

        harness.activateAbilityWithMultiTargets(player1, 1, 3, List.of(player2.getId(), ooze.getId()));
        assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(ooze);
    }

    @Test
    @DisplayName("Granted −4 may target the player alone")
    void minusFourCreatureTargetIsOptional() {
        readyLiliana(player1);
        Permanent ooze = harness.addToBattlefieldAndReturn(player2, new ScavengingOoze());

        harness.activateAbilityWithMultiTargets(player1, 1, 3, List.of(player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(ooze.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Granted −4 can hit an opponent's planeswalker")
    void minusFourHitsPlaneswalker() {
        readyLiliana(player1);
        Permanent enemyWalker = harness.addToBattlefieldAndReturn(player2, new LilianaVess());
        enemyWalker.setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbilityWithMultiTargets(player1, 1, 3, List.of(player2.getId(), enemyWalker.getId()));
        harness.passBothPriorities();

        assertThat(enemyWalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Granted −4 can't target a land as its creature or planeswalker")
    void minusFourRejectsLand() {
        readyLiliana(player1);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 1, 3,
                List.of(player2.getId(), forest.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent readyLiliana(Player player) {
        harness.addToBattlefield(player, new WayOfTheWarlord());
        Permanent liliana = harness.addToBattlefieldAndReturn(player, new LilianaVess());
        liliana.setCounterCount(CounterType.LOYALTY, 5);
        return liliana;
    }
}
