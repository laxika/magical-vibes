package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MassacreGirlMostWanted.class, GrizzlyBears.class, Shock.class})
class MassacreGirlMostWantedTest extends BaseCardTest {

    @Test
    @DisplayName("Another creature you control dying deals 1 damage to target opponent, gains 1 life, and the damage grows her")
    void allyDeathDrainsAndGrows() {
        Permanent girl = harness.addToBattlefieldAndReturn(player1, new MassacreGirlMostWanted());
        harness.addToBattlefield(player1, new GrizzlyBears());

        shockAsOpponent(harness.getPermanentId(player1, "Grizzly Bears"));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 21);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(girl.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's creature dying does not trigger her")
    void opponentCreatureDeathDoesNotTrigger() {
        harness.addToBattlefield(player1, new MassacreGirlMostWanted());
        harness.addToBattlefield(player2, new GrizzlyBears());

        shockAsOpponent(harness.getPermanentId(player2, "Grizzly Bears"));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Her own death does not trigger her drain")
    void ownDeathDoesNotTrigger() {
        Permanent girl = harness.addToBattlefieldAndReturn(player1, new MassacreGirlMostWanted());
        girl.setMarkedDamage(3);

        shockAsOpponent(harness.getPermanentId(player1, "Massacre Girl, Most Wanted"));

        harness.assertInGraveyard(player1, "Massacre Girl, Most Wanted");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent being dealt noncombat damage puts a +1/+1 counter on her")
    void opponentNoncombatDamageAddsCounter() {
        Permanent girl = harness.addToBattlefieldAndReturn(player1, new MassacreGirlMostWanted());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(girl.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Noncombat damage to you does not put a counter on her")
    void damageToControllerDoesNotAddCounter() {
        Permanent girl = harness.addToBattlefieldAndReturn(player1, new MassacreGirlMostWanted());

        shockAsOpponent(player1.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(girl.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Combat damage to an opponent does not put a counter on her")
    void combatDamageDoesNotAddCounter() {
        Permanent girl = harness.addToBattlefieldAndReturn(player1, new MassacreGirlMostWanted());
        girl.setSummoningSick(false);
        girl.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);

        harness.resolveCombatDamage();

        harness.assertLife(player2, 16);
        assertThat(gd.stack).isEmpty();
        assertThat(girl.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void shockAsOpponent(java.util.UUID targetId) {
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveInstant(player2, 0, targetId);
    }
}
