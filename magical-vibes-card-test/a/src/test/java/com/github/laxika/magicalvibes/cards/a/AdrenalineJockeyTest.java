package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.l.LootThePathfinder;
import com.github.laxika.magicalvibes.cards.r.ReachThroughMists;
import com.github.laxika.magicalvibes.cards.s.SkystreakEngineer;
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

@CardUsed({AdrenalineJockey.class, LightningStrike.class, LootThePathfinder.class, ReachThroughMists.class,
        SkystreakEngineer.class})
class AdrenalineJockeyTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 4 damage to its own controller for casting a spell on an opponent's turn")
    void damagesAPlayerWhoCastsDuringAnotherPlayersTurn() {
        addJockey();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ReachThroughMists()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 4);
    }

    @Test
    @DisplayName("Does not trigger when its controller casts a spell on their own turn")
    void doesNotDamageTheActivePlayerForCastingDuringTheirTurn() {
        addJockey();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ReachThroughMists()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Gets a +1/+1 counter when its controller activates an exhaust ability")
    void putsACounterOnItWhenYouActivateAnExhaustAbility() {
        Permanent jockey = addJockey();
        harness.addToBattlefield(player1, new SkystreakEngineer());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(jockey.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals 4 damage to an opponent who casts a spell on its controller's turn, before that spell resolves")
    void damagesTheOpponentForCastingOnYourTurn() {
        addJockey();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ReachThroughMists()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        int controllerLifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castInstant(player2, 0);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 4);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(controllerLifeBefore);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Does not damage an opponent who casts a spell on their own turn")
    void doesNotDamageTheOpponentForCastingOnTheirTurn() {
        addJockey();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ReachThroughMists()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castAndResolveInstant(player2, 0);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The counter ability resolves before the exhaust ability that triggered it")
    void counterTriggerResolvesBeforeTheExhaustAbility() {
        Permanent jockey = addJockey();
        Permanent engineer = harness.addToBattlefieldAndReturn(player1, new SkystreakEngineer());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(gd.stack).hasSize(2);
        assertThat(jockey.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();

        assertThat(jockey.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(engineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(engineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Gets no counter when an opponent activates an exhaust ability")
    void doesNotGetACounterForAnOpponentsExhaustActivation() {
        Permanent jockey = addJockey();
        Permanent engineer = harness.addToBattlefieldAndReturn(player2, new SkystreakEngineer());
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.activateAbility(player2, 0, 0, null, null);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(jockey.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(engineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Two Jockeys each get a counter from one exhaust activation")
    void eachJockeyGetsItsOwnCounterForTheSameExhaustActivation() {
        Permanent first = addJockey();
        Permanent second = addJockey();
        harness.addToBattlefield(player1, new SkystreakEngineer());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 2, 0, null, null);
        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Gets a counter when its controller activates an exhaust ability that is a mana ability")
    void getsACounterForAnExhaustManaAbility() {
        Permanent jockey = addJockey();
        addCreatureReady(player1, new LootThePathfinder());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.handleListChoice(player1, "RED");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
        resolveAllTriggers();

        assertThat(jockey.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Still deals 4 damage to the caster if it dies before the ability resolves")
    void stillDamagesTheCasterAfterItDies() {
        Permanent jockey = addJockey();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ReachThroughMists()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);
        int casterLife = gd.playerLifeTotals.get(player2.getId());

        harness.castInstant(player2, 0);
        harness.castAndResolveInstant(player1, 0, jockey.getId());

        harness.assertInGraveyard(player1, "Adrenaline Jockey");
        harness.assertLife(player2, casterLife);
        harness.passBothPriorities();

        harness.assertLife(player2, casterLife - 4);
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent addJockey() {
        return harness.addToBattlefieldAndReturn(player1, new AdrenalineJockey());
    }
}
