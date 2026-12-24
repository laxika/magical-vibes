package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JurinLeadingTheCharge.class, GrizzlyBears.class, JaceBeleren.class})
class JurinLeadingTheChargeTest extends BaseCardTest {

    @Test
    @DisplayName("Jurin boosts attacking creatures by the defending player's creature count")
    void boostsAttackingCreaturesByDefendingCreatureCount() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, otherAttacker)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, nonAttacker)).isEqualTo(0);
    }

    @Test
    @DisplayName("Jurin's boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(1);

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(0);
    }

    @Test
    @DisplayName("Jurin must be blocked if able")
    void mustBeBlockedIfAble() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        jurin.setAttacking(true);

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be blocked if able");

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("A creature attacking a planeswalker gets no bonus")
    void doesNotBoostCreaturesAttackingPlaneswalkers() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        addCreatureReady(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0, 1),
                Map.of(0, player2.getId(), 1, jace.getId()));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, otherAttacker)).isZero();
    }

    @Test
    @DisplayName("Jurin attacking a planeswalker still boosts creatures attacking a player")
    void attackingPlaneswalkerStillBoostsCreaturesAttackingPlayers() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        addCreatureReady(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0, 1),
                Map.of(0, jace.getId(), 1, player2.getId()));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, otherAttacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("The defending creature count is taken as the trigger resolves, tapped creatures included")
    void countsDefendingCreaturesAtResolutionIncludingTappedCreatures() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        addCreatureReady(player2, new GrizzlyBears()).tap();
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, jurin)).isZero();
    }

    @Test
    @DisplayName("Creatures attacking without Jurin get no bonus")
    void otherCreaturesAttackingWithoutJurinDoNotReceiveBoost() {
        addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("Jurin can attack the turn it enters thanks to haste")
    void jurinCanAttackTheTurnItEntersTheBattlefield() {
        Permanent jurin = harness.addToBattlefieldAndReturn(player1, new JurinLeadingTheCharge());
        jurin.setSummoningSick(true);
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(jurin.isAttacking()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isEqualTo(1);
    }

    @Test
    @DisplayName("The trigger still boosts the other attackers after Jurin leaves the battlefield")
    void attackTriggerStillBoostsOtherAttackersAfterJurinLeavesBattlefield() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        gd.playerBattlefields.get(player1.getId()).remove(jurin);
        gd.playerGraveyards.get(player1.getId()).add(jurin.getCard());
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("A tapped defender does not have to block Jurin")
    void tappedDefenderDoesNotHaveToBlockJurin() {
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        addCreatureReady(player2, new GrizzlyBears()).tap();
        jurin.setAttacking(true);
        jurin.setAttackTarget(player2.getId());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(CombatHistory.blocked(gd.turnHistory(), jurin.getId())).isFalse();
    }

    @Test
    @DisplayName("Each attacker counts the creatures of the player it attacks")
    void eachAttackerUsesTheCreatureCountOfThePlayerItAttacks() {
        Player thirdPlayer = new Player(UUID.randomUUID(), "Charlie");
        UUID id = thirdPlayer.getId();
        gd.playerIds.add(id);
        gd.orderedPlayerIds.add(id);
        gd.playerNames.add("Charlie");
        gd.playerIdToName.put(id, "Charlie");
        gd.playerDecks.put(id, new ArrayList<>());
        gd.playerHands.put(id, new ArrayList<>());
        gd.playerBattlefields.put(id, new ArrayList<>());
        gd.playerGraveyards.put(id, new ArrayList<>());
        gd.playerCommandZones.put(id, new ArrayList<>());
        gd.playerManaPools.put(id, new ManaPool());
        gd.playerLifeTotals.put(id, 20);
        Permanent jurin = addCreatureReady(player1, new JurinLeadingTheCharge());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(thirdPlayer, new GrizzlyBears());
        addCreatureReady(thirdPlayer, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0, 1),
                Map.of(0, player2.getId(), 1, thirdPlayer.getId()));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, jurin)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, otherAttacker)).isEqualTo(2);
    }
}
