package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JacesMachinations.class, AjaniGoldmane.class, Forest.class})
class JacesMachinationsTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Jace token with eight loyalty")
    void createsJaceTokenWithEightLoyalty() {
        castMachinations();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(8);
    }

    @Test
    @DisplayName("A Jace's loyalty ability can be activated on an opponent's turn this turn")
    void jaceActivatableOnOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castMachinations();
        Permanent jace = jaceTokens().getFirst();
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, indexOf(jace), 1, null, null);
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("A non-Jace planeswalker's loyalty abilities still can't be activated on an opponent's turn")
    void nonJaceNotActivatableOnOpponentsTurn() {
        Permanent ajani = harness.addToBattlefieldAndReturn(player1, new AjaniGoldmane());
        ajani.setCounterCount(CounterType.LOYALTY, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castMachinations();

        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(ajani), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The permission wears off at end of turn")
    void permissionWearsOff() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castMachinations();
        Permanent jace = jaceTokens().getFirst();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(jace), 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castMachinations() {
        harness.setHand(player1, List.of(new JacesMachinations()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0);
    }

    private int indexOf(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
