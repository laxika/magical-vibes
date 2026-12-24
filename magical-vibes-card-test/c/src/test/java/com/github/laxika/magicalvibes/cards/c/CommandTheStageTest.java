package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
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

@CardUsed({CommandTheStage.class, ProdigalSorcerer.class, Shock.class})
class CommandTheStageTest extends BaseCardTest {

    private void castCommandTheStage() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new CommandTheStage()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Creates a Cadet token without a counter on it")
    void createsCadet() {
        castCommandTheStage();

        List<Permanent> cadets = findPermanents(player1, "Cadet");
        assertThat(cadets).hasSize(1);
        assertThat(cadets.getFirst().getCard().isToken()).isTrue();
        assertThat(cadets.getFirst().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Puts a +1/+1 counter on each other Wizard token you control, but not on nontoken Wizards")
    void countersOnOtherWizardTokens() {
        castCommandTheStage();
        Permanent firstCadet = findPermanents(player1, "Cadet").getFirst();
        Permanent sorcerer = harness.addToBattlefieldAndReturn(player1, new ProdigalSorcerer());

        castCommandTheStage();

        List<Permanent> cadets = findPermanents(player1, "Cadet");
        assertThat(cadets).hasSize(2);
        assertThat(firstCadet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(cadets).filteredOn(c -> c != firstCadet)
                .allSatisfy(c -> assertThat(c.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
        assertThat(sorcerer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Returns to hand from the graveyard at upkeep if an opponent was dealt noncombat damage last turn")
    void returnsToHandAfterOpponentDealtNoncombatDamage() {
        CommandTheStage card = new CommandTheStage();
        harness.setGraveyard(player1, List.of(card));
        LastTurnFixtures.noncombatDamage(gd, player2.getId(), 2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    @DisplayName("Triggers during an opponent's upkeep too")
    void triggersDuringOpponentsUpkeep() {
        CommandTheStage card = new CommandTheStage();
        harness.setGraveyard(player1, List.of(card));
        LastTurnFixtures.noncombatDamage(gd, player2.getId(), 2);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    @DisplayName("Does not trigger when only the controller was dealt noncombat damage last turn")
    void doesNotTriggerForControllerDamage() {
        CommandTheStage card = new CommandTheStage();
        harness.setGraveyard(player1, List.of(card));
        LastTurnFixtures.noncombatDamage(gd, player1.getId(), 2);

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    @DisplayName("Does not trigger for an opponent's life loss that wasn't noncombat damage")
    void doesNotTriggerForPlainLifeLoss() {
        CommandTheStage card = new CommandTheStage();
        harness.setGraveyard(player1, List.of(card));
        LastTurnFixtures.lifeLost(gd, player2.getId(), 3);

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    @DisplayName("Noncombat damage dealt to an opponent this turn returns it at the next turn's upkeep")
    void shockThisTurnReturnsNextUpkeep() {
        CommandTheStage card = new CommandTheStage();
        harness.setGraveyard(player1, List.of(card));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
    }
}
