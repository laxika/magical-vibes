package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CunningAdvisor.class})
class CunningAdvisorTest extends BaseCardTest {

    @Test
    @DisplayName("Target opponent discards a card when the ability resolves")
    void targetOpponentDiscards() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new CunningAdvisor()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Cunning Advisor");
    }

    @Test
    @DisplayName("Taps the advisor when the ability is activated")
    void tapsOnActivation() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(findPermanent(player1, "Cunning Advisor").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can activate during the beginning of combat, before attackers are declared")
    void canActivateBeforeAttackers() {
        setupAdvisorOnMyTurn(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot activate before attackers are declared during a later combat phase")
    void cannotActivateBeforeLaterCombatPhase() {
        setupAdvisorOnMyTurn(TurnStep.BEGINNING_OF_COMBAT);
        PhaseFixtures.setCombatPhasesBegun(gd, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("Cannot activate once the declare attackers step begins")
    void cannotActivateAtDeclareAttackersStep() {
        setupAdvisorOnMyTurn(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("Does not prompt when the target opponent has no cards")
    void emptyHandDoesNotPrompt() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate during an opponent's turn")
    void cannotActivateOnOpponentTurn() {
        addCreatureReady(player1, new CunningAdvisor());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("during your turn");
    }

    @Test
    @DisplayName("Cannot target yourself")
    void cannotTargetYourself() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("The opponent chooses exactly one card from a larger hand")
    void opponentChoosesOneCard() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);
        CunningAdvisor keptCard = new CunningAdvisor();
        CunningAdvisor discardedCard = new CunningAdvisor();
        harness.setHand(player2, List.of(keptCard, discardedCard));
        harness.setHand(player1, List.of(new CunningAdvisor()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 1);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(keptCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discardedCard);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate while summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new CunningAdvisor());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(findPermanent(player1, "Cunning Advisor").isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate again while tapped")
    void cannotActivateAgainWhileTapped() {
        setupAdvisorOnMyTurn(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, null, player2.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot activate during the postcombat main phase")
    void cannotActivatePostcombat() {
        setupAdvisorOnMyTurn(TurnStep.POSTCOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
        assertThat(findPermanent(player1, "Cunning Advisor").isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
    private void setupAdvisorOnMyTurn(TurnStep step) {
        addCreatureReady(player1, new CunningAdvisor());
        harness.forceActivePlayer(player1);
        harness.forceStep(step);
    }
}
