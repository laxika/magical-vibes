package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.a.Assassinate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({QuirionBeastcaller.class, GrizzlyBears.class, HillGiant.class,
        Assassinate.class, Shock.class})
class QuirionBeastcallerTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a +1/+1 counter when you cast a creature spell")
    void getsCounterWhenCreatureSpellIsCast() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(beastcaller.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger when you cast a noncreature spell")
    void doesNotTriggerForNoncreatureSpell() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(beastcaller.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("On death, distributes its counters among controlled creatures")
    void deathDistributesCountersAmongControlledCreatures() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());

        harness.declareDivision(Map.of(bears.getId(), 2, giant.getId(), 1));

        killBeastcaller(beastcaller);

        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The controller chooses among creatures they control as the ability goes on the stack")
    void controllerChoosesAmongOwnCreaturesAsTheAbilityGoesOnTheStack() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        killBeastcaller(beastcaller);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIds()).containsExactly(bears.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(opponentGiant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("With no +1/+1 counters on it, its death asks for no targets and its ability distributes nothing")
    void deathWithNoCountersAsksForNoTargets() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        killBeastcaller(beastcaller);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Death distribution ignores opponent creatures")
    void deathDistributionIgnoresOpponentCreatures() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        harness.declareDivision(Map.of(ownBears.getId(), 3));

        killBeastcaller(beastcaller);

        harness.passBothPriorities();

        assertThat(ownBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(opponentGiant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("With counters on it, its controller may still choose no targets, and no counters are put")
    void deathMayChooseZeroTargets() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        killBeastcaller(beastcaller);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void killBeastcaller(Permanent beastcaller) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, beastcaller.getId());
    }

    @Test
    @DisplayName("Opponent creature spells do not give a counter")
    void opponentCreatureSpellDoesNotGiveCounter() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        assertThat(beastcaller.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Putting a creature onto the battlefield does not trigger the cast ability")
    void creatureEnteringWithoutBeingCastDoesNotGiveCounter() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());

        harness.addToBattlefield(player1, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(beastcaller.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The cast trigger resolves before the creature spell")
    void counterIsPlacedBeforeCreatureSpellResolves() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);

        harness.passBothPriorities();

        assertThat(beastcaller.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        resolveAllTriggers();
    }

    @Test
    @DisplayName("An announced death distribution is not optional at resolution")
    void announcedDistributionCannotBeDeclinedAtResolution() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.declareDivision(Map.of(bears.getId(), 3));

        killBeastcaller(beastcaller);
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A recipient gaining shroud in response loses its allocated counters")
    void recipientGainingShroudDoesNotReceiveCounters() {
        Permanent beastcaller = addCreatureReady(player1, new QuirionBeastcaller());
        beastcaller.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        beastcaller.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        harness.declareDivision(Map.of(bears.getId(), 2, giant.getId(), 1));

        killBeastcaller(beastcaller);
        PermanentGrants.keyword(gd, bears, Keyword.SHROUD);
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
