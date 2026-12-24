package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fireshrieker;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AntManElusiveAvenger.class, GrizzlyBears.class, SuntailHawk.class, GiantGrowth.class, Fireshrieker.class})
class AntManElusiveAvengerTest extends BaseCardTest {

    /** The random opening hands could hold a card one of the Treasures pays for, which keeps a priority pass from going on. */
    @BeforeEach
    void emptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    @Test
    @DisplayName("Can't be blocked by a creature with greater power")
    void cannotBeBlockedByCreatureWithGreaterPower() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(0));

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(antMan);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block");
    }

    @Test
    @DisplayName("Can be blocked by a creature with equal power")
    void canBeBlockedByCreatureWithEqualPower() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        Permanent blocker = addCreatureReady(player2, new SuntailHawk());
        declareAttackersAndPrepareBlockers(List.of(0));

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(antMan);
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Can't be blocked by a creature whose power was raised above Ant-Man's this turn")
    void cannotBeBlockedByCreatureBoostedAboveItsPower() {
        addCreatureReady(player1, new AntManElusiveAvenger());
        Permanent blocker = addCreatureReady(player2, new SuntailHawk());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, blocker.getId());
        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(4);

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block");
    }

    @Test
    @DisplayName("Creates Treasure tokens equal to the combat damage dealt to the player")
    void createsTreasureTokensEqualToCombatDamageDealt() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        antMan.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
    }

    @Test
    @DisplayName("Double strike creates Treasure tokens for the damage of each combat damage step")
    void doubleStrikeCreatesTreasureInEachDamageStep() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        antMan.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent fireshrieker = harness.addToBattlefieldAndReturn(player1, new Fireshrieker());
        fireshrieker.setAttachedTo(antMan.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        harness.assertLife(player2, 16);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(4);
    }

    @Test
    @DisplayName("Can be blocked by a creature with less power after Ant-Man's power increases")
    void canBeBlockedByCreatureWithLessPowerAfterPowerIncrease() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        antMan.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Combat damage dealt to a blocker creates no Treasure")
    void blockedCombatDamageDoesNotCreateTreasure() {
        addCreatureReady(player1, new AntManElusiveAvenger());
        addCreatureReady(player2, new SuntailHawk());
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("With zero power, deals no combat damage and creates no Treasure")
    void zeroPowerDoesNotDealDamageOrCreateTreasure() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        antMan.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("The trigger still creates Treasure for the damage dealt after Ant-Man leaves the battlefield")
    void treasureTriggerUsesDamageAmountAfterSourceLeavesBattlefield() {
        Permanent antMan = addCreatureReady(player1, new AntManElusiveAvenger());
        antMan.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        antMan.setAttacking(true);
        antMan.setAttackTarget(player2.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        gd.playerBattlefields.get(player1.getId()).remove(antMan);
        gd.playerGraveyards.get(player1.getId()).add(antMan.getCard());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }
}
