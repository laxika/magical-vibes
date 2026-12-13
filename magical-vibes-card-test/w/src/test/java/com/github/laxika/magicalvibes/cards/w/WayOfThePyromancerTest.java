package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.l.LilianaVess;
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

@CardUsed({WayOfThePyromancer.class, LilianaVess.class})
class WayOfThePyromancerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 2, creating a Jace token with 2 loyalty")
    void entersEmpowersJaceTwo() {
        harness.setHand(player1, List.of(new WayOfThePyromancer()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    @Test
    @DisplayName("Planeswalkers you control gain +1: add {R}, which uses the stack")
    void grantedPlusOneAddsRedOnResolution() {
        harness.addToBattlefield(player1, new WayOfThePyromancer());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 3);
        int before = gd.playerManaPools.get(player1.getId()).get(ManaColor.RED);

        harness.activateAbility(player1, 1, 3, null, null);

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(before);

        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("The granted +1 counts as the planeswalker's one loyalty ability for the turn")
    void grantedAbilityUsesLoyaltyActivationForTurn() {
        harness.addToBattlefield(player1, new WayOfThePyromancer());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 3);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent's planeswalkers don't gain the +1")
    void opponentPlaneswalkersDoNotGainAbility() {
        harness.addToBattlefield(player1, new WayOfThePyromancer());
        harness.addToBattlefield(player2, new LilianaVess());
        harness.forceActivePlayer(player2);
        gd.playerBattlefields.get(player2.getId()).getFirst().setCounterCount(CounterType.LOYALTY, 3);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
