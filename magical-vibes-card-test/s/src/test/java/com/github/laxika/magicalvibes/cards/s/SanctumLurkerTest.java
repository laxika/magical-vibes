package com.github.laxika.magicalvibes.cards.s;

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

@CardUsed({SanctumLurker.class, LilianaVess.class})
class SanctumLurkerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 1, creating a Jace token with 1 loyalty")
    void entersEmpowersJace() {
        harness.setHand(player1, List.of(new SanctumLurker()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> jaces = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
        assertThat(jaces).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(1));
    }

    @Test
    @DisplayName("A planeswalker you control with 0 loyalty stays on the battlefield")
    void planeswalkerSurvivesZeroLoyalty() {
        harness.addToBattlefield(player1, new SanctumLurker());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 0);

        harness.runStateBasedActions();

        harness.assertOnBattlefield(player1, "Liliana Vess");
    }

    @Test
    @DisplayName("An opponent's planeswalker with 0 loyalty still dies")
    void opponentPlaneswalkerStillDies() {
        harness.addToBattlefield(player1, new SanctumLurker());
        harness.addToBattlefield(player2, new LilianaVess());
        gd.playerBattlefields.get(player2.getId()).getFirst().setCounterCount(CounterType.LOYALTY, 0);

        harness.runStateBasedActions();

        harness.assertInGraveyard(player2, "Liliana Vess");
    }

    @Test
    @DisplayName("Once it leaves, a planeswalker with 0 loyalty dies")
    void planeswalkerDiesWithoutLurker() {
        harness.addToBattlefield(player1, new SanctumLurker());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 0);
        harness.runStateBasedActions();

        gd.playerBattlefields.get(player1.getId()).removeIf(p -> "Sanctum Lurker".equals(p.getCard().getName()));
        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Liliana Vess");
    }

    @Test
    @DisplayName("Planeswalkers you control gain +2: deal 1 damage to each opponent and you gain 1 life")
    void grantedLoyaltyAbility() {
        harness.addToBattlefield(player1, new SanctumLurker());
        harness.addToBattlefield(player1, new LilianaVess());
        int loyalty = liliana().getCounterCount(CounterType.LOYALTY);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(loyalty + 2);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("A planeswalker with 0 loyalty can still activate the granted +2")
    void zeroLoyaltyPlaneswalkerCanActivatePlusTwo() {
        harness.addToBattlefield(player1, new SanctumLurker());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 0);
        harness.runStateBasedActions();

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
