package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({EshkiDragonclaw.class, GrizzlyBears.class, Shock.class})
class EshkiDragonclawTest extends BaseCardTest {

    @Test
    @DisplayName("Beginning of combat draws a card and puts two +1/+1 counters on Eshki after both spell types were cast")
    void rewardsCastingBothSpellTypes() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());
        Card drawnCard = new Shock();
        harness.setLibrary(player1, List.of(drawnCard));

        castCreatureAndNoncreatureSpell();

        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawnCard);
    }

    @Test
    @DisplayName("Does not trigger when only a creature spell was cast")
    void doesNotTriggerForCreatureOnlyTurn() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger when only a noncreature spell was cast")
    void doesNotTriggerForNoncreatureOnlyTurn() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("No ability goes on the stack when neither spell type was cast")
    void doesNotTriggerWithoutSpells() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());

        advanceToCombat(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Only the controller's combat can trigger Eshki")
    void doesNotTriggerOnOpponentsCombat() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());
        castCreatureAndNoncreatureSpell();

        advanceToCombat(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Casting Eshki itself satisfies the creature spell requirement")
    void eshkiCountsAsCreatureSpell() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new EshkiDragonclaw(), new Shock()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        Card drawnCard = new Shock();
        harness.setLibrary(player1, List.of(drawnCard));
        Permanent eshki = gd.playerBattlefields.get(player1.getId()).getFirst();

        advanceToCombat(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("The card is still drawn if Eshki dies before its ability resolves")
    void drawsAfterSourceDies() {
        Permanent eshki = addCreatureReady(player1, new EshkiDragonclaw());
        castCreatureAndNoncreatureSpell();
        Card drawnCard = new Shock();
        harness.setLibrary(player1, List.of(drawnCard));
        advanceToCombat(player1);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, eshki.getId());
        harness.castAndResolveInstant(player1, 0, eshki.getId());
        harness.assertInGraveyard(player1, "Eshki Dragonclaw");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
        assertThat(eshki.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void castCreatureAndNoncreatureSpell() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears(), new Shock()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({EshkiDragonclaw.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {1}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new EshkiDragonclaw());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
