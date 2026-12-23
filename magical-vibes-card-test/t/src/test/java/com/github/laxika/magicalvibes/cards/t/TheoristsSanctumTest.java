package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({TheoristsSanctum.class, JaceBeleren.class, GrizzlyBears.class})
class TheoristsSanctumTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped when you can't behold a Jace")
    void entersTappedWithoutJace() {
        playLand(List.of(new TheoristsSanctum(), new GrizzlyBears()));

        assertThat(findPermanent(player1, "Theorist's Sanctum").isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Enters untapped when you behold a Jace you control")
    void entersUntappedWithControlledJace() {
        harness.addToBattlefield(player1, new JaceBeleren());

        playLand(List.of(new TheoristsSanctum()));

        assertThat(findPermanent(player1, "Theorist's Sanctum").isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's Jace can't be beheld")
    void opponentJaceDoesNotQualify() {
        harness.addToBattlefield(player2, new JaceBeleren());

        playLand(List.of(new TheoristsSanctum()));

        assertThat(findPermanent(player1, "Theorist's Sanctum").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Revealing a Jace card from hand lets it enter untapped, and the card stays in hand")
    void entersUntappedWhenRevealingJace() {
        playLand(List.of(new TheoristsSanctum(), new JaceBeleren()));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanent(player1, "Theorist's Sanctum").isTapped()).isFalse();
        harness.assertInHand(player1, "Jace Beleren");
    }

    @Test
    @DisplayName("Declining to behold a Jace from hand makes it enter tapped")
    void entersTappedWhenDeclined() {
        playLand(List.of(new TheoristsSanctum(), new JaceBeleren()));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanent(player1, "Theorist's Sanctum").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Taps for blue mana")
    void tapsForBlue() {
        addCreatureReady(player1, new TheoristsSanctum());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Empower Jace 2 creates a Jace token with two loyalty counters")
    void empowerJace() {
        Permanent land = addCreatureReady(player1, new TheoristsSanctum());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(land.isTapped()).isTrue();
        List<Permanent> jaces = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
        assertThat(jaces).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    private void playLand(List<Card> hand) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, hand);
        harness.playLand(player1, 0);
    }
}
