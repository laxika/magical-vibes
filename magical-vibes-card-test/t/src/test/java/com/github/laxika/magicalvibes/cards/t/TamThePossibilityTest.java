package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JaceTheMindSculptor;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TamThePossibility.class, GrizzlyBears.class, JaceBeleren.class, JaceTheMindSculptor.class, LilianaVess.class})
class TamThePossibilityTest extends BaseCardTest {

    @BeforeEach
    void setUpTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("Planeswalker spells you cast cost {1} less")
    void reducesPlaneswalkerSpellCost() {
        harness.addToBattlefield(player1, new TamThePossibility());
        harness.setHand(player1, List.of(new JaceBeleren()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castPlaneswalker(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Jace Beleren");
    }

    @Test
    @DisplayName("Does not reduce nonplaneswalker spells")
    void doesNotReduceCreatureSpells() {
        harness.addToBattlefield(player1, new TamThePossibility());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Proliferates once for each planeswalker type among planeswalkers you control")
    void proliferatesOncePerPlaneswalkerType() {
        Permanent bears = setUpBoard(new JaceBeleren(), new LilianaVess());

        activateTam();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Two planeswalkers of the same type count as one type")
    void samePlaneswalkerTypeCountsOnce() {
        Permanent bears = setUpBoard(new JaceBeleren(), new JaceTheMindSculptor());

        activateTam();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Does not proliferate without planeswalkers")
    void noPlaneswalkersNoProliferate() {
        Permanent bears = setUpBoard();

        activateTam();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private Permanent setUpBoard(Card... planeswalkers) {
        Permanent tam = harness.addToBattlefieldAndReturn(player1, new TamThePossibility());
        tam.setSummoningSick(false);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        for (Card planeswalker : planeswalkers) {
            Permanent pw = harness.addToBattlefieldAndReturn(player1, planeswalker);
            pw.setCounterCount(CounterType.LOYALTY, 5);
        }
        return bears;
    }

    private void activateTam() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }
}
