package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.FlameRift;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MasterOfBarbs.class, GreenwoodSentinel.class, Shock.class, FlameRift.class})
class MasterOfBarbsTest extends BaseCardTest {

    @Test
    @DisplayName("Noncombat damage to an opponent gives creatures you control +1/+0")
    void opponentNoncombatDamageBoostsOwnCreatures() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new MasterOfBarbs());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());

        shock(player2.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, master)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bears)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, opponentBears)).isZero();
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new MasterOfBarbs());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());

        shock(player2.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isZero();
    }

    @Test
    @DisplayName("Damage to you does not trigger it")
    void damageToControllerDoesNotTrigger() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new MasterOfBarbs());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, master)).isZero();
    }

    @Test
    @DisplayName("Damage to an opponent's creature does not trigger it")
    void damageToOpponentCreatureDoesNotTrigger() {
        Permanent master = harness.addToBattlefieldAndReturn(player1, new MasterOfBarbs());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, master)).isZero();
    }

    private void shock(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Noncombat damage dealt to two opponents at once triggers it once")
    void damageToTwoOpponentsAtOnceTriggersOnce() {
        harness.addOpponent("Charlie");
        Permanent master = harness.addToBattlefieldAndReturn(player1, new MasterOfBarbs());
        harness.setHand(player1, List.of(new FlameRift()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, master)).isEqualTo(1);
    }
}
