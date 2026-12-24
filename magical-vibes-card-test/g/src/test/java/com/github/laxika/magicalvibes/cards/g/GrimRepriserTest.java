package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GrimRepriser.class, Shock.class})
class GrimRepriserTest extends BaseCardTest {

    private void addAbilityMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

    @Test
    @DisplayName("Returns from the graveyard with a finality counter after an opponent is dealt noncombat damage")
    void returnsWithFinalityCounterAfterNoncombatDamageToOpponent() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        addAbilityMana();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        Permanent returned = findPermanent(player1, "Grim Repriser");
        assertThat(returned.getCounterCount(CounterType.FINALITY)).isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Grim Repriser");
    }

    @Test
    @DisplayName("Can be activated during an opponent's turn")
    void canActivateDuringOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        addAbilityMana();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        findPermanent(player1, "Grim Repriser");
    }

    @Test
    @DisplayName("Cannot be activated when no opponent has been dealt damage this turn")
    void cannotActivateWithoutDamage() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grim Repriser");
    }

    @Test
    @DisplayName("Noncombat damage dealt to yourself does not enable the ability")
    void damageToSelfDoesNotQualify() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());

        addAbilityMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grim Repriser");
    }

    @Test
    @DisplayName("Combat damage dealt to an opponent does not enable the ability")
    void combatDamageDoesNotQualify() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        DamageHistoryFixtures.combatDamageToPlayer(gd, player2.getId(), 3);
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grim Repriser");
    }

    @Test
    @DisplayName("Noncombat damage dealt last turn no longer enables the ability")
    void lastTurnDamageDoesNotQualify() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        LastTurnFixtures.noncombatDamage(gd, player2.getId(), 2);
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The returned creature is exiled instead of dying because of its finality counter")
    void returnedCreatureIsExiledWhenItWouldDie() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(new GrimRepriser()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        addAbilityMana();
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        Permanent returned = findPermanent(player1, "Grim Repriser");

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, returned));

        harness.assertNotInGraveyard(player1, "Grim Repriser");
        assertThat(gd.exiledCards).anyMatch(e -> e.card().getName().equals("Grim Repriser"));
    }
}
