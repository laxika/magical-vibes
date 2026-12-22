package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BasriKet;
import com.github.laxika.magicalvibes.cards.e.Eliminate;
import com.github.laxika.magicalvibes.cards.t.TeferiMasterOfTime;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdherentOfHope.class, BasriKet.class, Eliminate.class, TeferiMasterOfTime.class})
class AdherentOfHopeTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on itself when its controller has a Basri planeswalker")
    void putsCounterWithBasriPlaneswalker() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());
        harness.addToBattlefieldAndReturn(player1, new BasriKet())
                .setCounterCount(CounterType.LOYALTY, 3);

        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger without a Basri planeswalker")
    void doesNotTriggerWithoutBasriPlaneswalker() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());

        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger during an opponent's combat")
    void doesNotTriggerDuringOpponentCombat() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());
        harness.addToBattlefieldAndReturn(player1, new BasriKet())
                .setCounterCount(CounterType.LOYALTY, 3);

        advanceToCombat(player2);
        harness.passBothPriorities();

        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger when only an opponent controls a Basri planeswalker")
    void doesNotTriggerForOpponentsBasri() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());
        harness.addToBattlefieldAndReturn(player2, new BasriKet())
                .setCounterCount(CounterType.LOYALTY, 3);

        advanceToCombat(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger for a planeswalker that is not a Basri")
    void doesNotTriggerForAnotherPlaneswalker() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());
        harness.addToBattlefieldAndReturn(player1, new TeferiMasterOfTime())
                .setCounterCount(CounterType.LOYALTY, 3);

        advanceToCombat(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Gets no counter if the Basri planeswalker is destroyed before the ability resolves")
    void noCounterWhenBasriLeavesInResponse() {
        Permanent adherent = addCreatureReady(player1, new AdherentOfHope());
        Permanent basri = harness.addToBattlefieldAndReturn(player1, new BasriKet());
        basri.setCounterCount(CounterType.LOYALTY, 3);
        harness.setHand(player2, List.of(new Eliminate()));

        advanceToCombat(player1);
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, basri.getId());
        harness.assertInGraveyard(player1, "Basri Ket");
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(adherent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Each Adherent puts a counter only on itself")
    void eachAdherentPutsCounterOnItself() {
        Permanent first = addCreatureReady(player1, new AdherentOfHope());
        Permanent second = addCreatureReady(player1, new AdherentOfHope());
        harness.addToBattlefieldAndReturn(player1, new BasriKet())
                .setCounterCount(CounterType.LOYALTY, 3);

        advanceToCombat(player1);
        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
