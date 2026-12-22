package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.b.BayFalcon;
import com.github.laxika.magicalvibes.cards.d.DarkBanishing;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.s.SacredMesa;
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

@CardUsed({AsmiraHolyAvenger.class, BayFalcon.class, RayOfCommand.class, DarkBanishing.class, SacredMesa.class})
class AsmiraHolyAvengerTest extends BaseCardTest {

    private void advanceToEndStepAndResolve(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(activePlayer, TurnStep.END_STEP);
        resolveAllTriggers();
    }

    private Permanent addAsmira() {
        return harness.addToBattlefieldAndReturn(player1, new AsmiraHolyAvenger());
    }

    @Test
    @DisplayName("Gains a +1/+1 counter at end step for each of your creatures that died this turn")
    void gainsCountersForOwnDeaths() {
        Permanent asmira = addAsmira();
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ignores creatures put into an opponent's graveyard")
    void ignoresOpponentDeaths() {
        Permanent asmira = addAsmira();
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers at each end step, including an opponent's turn")
    void triggersOnOpponentEndStep() {
        Permanent asmira = addAsmira();
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);

        advanceToEndStepAndResolve(player2);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gains no counter at end step when no creature of yours died")
    void noCounterWithoutDeaths() {
        Permanent asmira = addAsmira();

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not count an opponent-owned creature that you controlled when it died")
    void doesNotCountOpponentOwnedCreatureThatYouControlledWhenItDied() {
        Permanent asmira = addAsmira();
        Permanent falcon = addCreatureReady(player2, new BayFalcon());

        harness.setHand(player1, List.of(new RayOfCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castInstant(player1, 0, falcon.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, falcon.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Bay Falcon");
        harness.assertInGraveyard(player2, "Bay Falcon");

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Counts creatures that died before Asmira entered the battlefield")
    void countsDeathsBeforeEntering() {
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, falcon.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Bay Falcon");

        harness.castFromHand(player1, new AsmiraHolyAvenger(), "{2}{G}{W}");
        harness.passBothPriorities();
        Permanent asmira = findPermanent(player1, "Asmira, Holy Avenger");

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counts a creature that dies in response to the end-step trigger")
    void countsDeathsWhileTriggerIsOnStack() {
        Permanent asmira = addAsmira();
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, falcon.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Bay Falcon");
        resolveAllTriggers();

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counts a creature token that died even though it ceased to exist")
    void countsTokenDeaths() {
        Permanent asmira = addAsmira();
        harness.addToBattlefield(player1, new SacredMesa());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
        Permanent pegasus = findPermanent(player1, "Pegasus");

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, pegasus.getId());
        harness.assertNotOnBattlefield(player1, "Pegasus");

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Keeps its counters but does not count the previous turn's deaths again at the next turn's end step")
    void doesNotCountPreviousTurnDeaths() {
        Permanent asmira = addAsmira();
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        advanceToEndStepAndResolve(player1);
        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not count creature cards in your graveyard that did not come from the battlefield this turn")
    void ignoresCreatureCardsAlreadyInGraveyard() {
        Permanent asmira = addAsmira();
        harness.setGraveyard(player1, List.of(new BayFalcon(), new BayFalcon()));

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Counts your creature that dies while an opponent controls it")
    void countsOwnCreatureControlledByOpponent() {
        Permanent asmira = addAsmira();
        Permanent falcon = addCreatureReady(player1, new BayFalcon());
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castInstant(player2, 0, falcon.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, falcon.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Bay Falcon");
        harness.assertInGraveyard(player1, "Bay Falcon");

        advanceToEndStepAndResolve(player1);

        assertThat(asmira.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
