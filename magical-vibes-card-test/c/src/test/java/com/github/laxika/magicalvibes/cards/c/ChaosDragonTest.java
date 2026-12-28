package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChaosDragon.class, GrizzlyBears.class, ChandraNalaar.class, InvasionOfZendikar.class})
class ChaosDragonTest extends BaseCardTest {

    @Test
    void highestOpponentRollPreventsChaosDragonFromAttackingThatPlayerOrTheirPlaneswalker() {
        harness.forceDieRolls(5, 20);
        Permanent dragon = addCreatureReady(player1, new ChaosDragon());
        Permanent planeswalker = addPlaneswalker(player2);
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());

        advanceToBeginningOfCombat();
        resolveAllTriggers();

        assertThat(als.canAttackDefender(gd, dragon, player2.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, dragon, planeswalker.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, bear, player2.getId())).isTrue();
        assertThat(harness.getCombatAttackService()
                .getAttackableCreatureIndices(gd, player1.getId())).containsExactly(1);
    }

    @Test
    void sourceHighestRollLeavesOpponentAsAnAttackTargetAndChaosDragonMustAttack() {
        harness.forceDieRolls(20, 5);
        Permanent dragon = addCreatureReady(player1, new ChaosDragon());

        advanceToBeginningOfCombat();
        resolveAllTriggers();

        assertThat(als.canAttackDefender(gd, dragon, player2.getId())).isTrue();
        declareAttackers(List.of(0));
        harness.assertLife(player2, 16);
    }

    @Test
    void attackRestrictionExpiresAtEndOfCombat() {
        harness.forceDieRolls(1, 20);
        Permanent dragon = addCreatureReady(player1, new ChaosDragon());
        addCreatureReady(player1, new GrizzlyBears());

        advanceToBeginningOfCombat();
        resolveAllTriggers();
        assertThat(als.canAttackDefender(gd, dragon, player2.getId())).isFalse();

        declareAttackers(List.of(1));

        assertThat(als.canAttackDefender(gd, dragon, player2.getId())).isTrue();
    }

    private void advanceToBeginningOfCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private Permanent addPlaneswalker(com.github.laxika.magicalvibes.model.Player player) {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player, new ChandraNalaar());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        return planeswalker;
    }

    @Test
    void tiedHighestRollStillPreventsAttackingTheOpponent() {
        harness.forceDieRolls(20, 20);
        Permanent dragon = addCreatureReady(player1, new ChaosDragon());
        Permanent planeswalker = addPlaneswalker(player2);

        advanceToBeginningOfCombat();
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, this::resolveAllTriggers);

        assertThat(als.canAttackDefender(gd, dragon, player2.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, dragon, planeswalker.getId())).isFalse();
        assertThat(harness.getCombatAttackService()
                .getAttackableCreatureIndices(gd, player1.getId())).isEmpty();
        declareAttackers(List.of());
        harness.assertLife(player2, 20);
    }

    @Test
    void doesNotRollDiceDuringOpponentsCombat() {
        addCreatureReady(player1, new ChaosDragon());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();

        assertThat(gameLogContains("rolls a d20 for Chaos Dragon")).isFalse();
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    void mustAttackWhenThereIsALegalDefender() {
        harness.forceDieRolls(20, 5);
        addCreatureReady(player1, new ChaosDragon());

        advanceToBeginningOfCombat();
        resolveAllTriggers();

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void highestOpponentRollDoesNotPreventAttackingABattleTheyControl() {
        UUID thirdPlayerId = UUID.randomUUID();
        gd.playerIds.add(thirdPlayerId);
        gd.orderedPlayerIds.add(thirdPlayerId);
        gd.playerNames.add("Third player");
        gd.playerIdToName.put(thirdPlayerId, "Third player");
        gd.playerDecks.put(thirdPlayerId, new ArrayList<>());
        gd.playerHands.put(thirdPlayerId, new ArrayList<>());
        gd.playerBattlefields.put(thirdPlayerId, new ArrayList<>());
        gd.playerGraveyards.put(thirdPlayerId, new ArrayList<>());
        gd.playerCommandZones.put(thirdPlayerId, new ArrayList<>());
        gd.playerManaPools.put(thirdPlayerId, new ManaPool());
        gd.playerLifeTotals.put(thirdPlayerId, 20);
        harness.getSessionManager().registerPlayer(
                new FakeConnection("third-player"), thirdPlayerId, "Third player");
        harness.forceDieRolls(5, 20, 10);
        Permanent dragon = addCreatureReady(player1, new ChaosDragon());
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfZendikar());
        battle.setProtectorPlayerId(thirdPlayerId);
        battle.setCounterCount(CounterType.DEFENSE, 3);

        advanceToBeginningOfCombat();
        resolveAllTriggers();

        assertThat(als.getValidAttackTargetIds(gd, player1.getId())).contains(battle.getId());
        assertThat(als.canAttackDefender(gd, dragon, battle.getId())).isTrue();
    }
}
