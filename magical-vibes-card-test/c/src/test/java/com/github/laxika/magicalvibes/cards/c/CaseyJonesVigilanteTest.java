package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CaseyJonesVigilante.class})
class CaseyJonesVigilanteTest extends BaseCardTest {

    @Test
    @DisplayName("Entering draws three cards and schedules a random discard")
    void enteringDrawsAndSchedulesRandomDiscard() {
        castCasey();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP).getFirst().controllerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The random discard waits for the controller's next upkeep")
    void randomDiscardResolvesAtControllersNextUpkeep() {
        castCasey();

        StepTriggerService stepTriggerService = GameTestEngineContext.get().getBean(StepTriggerService.class);
        gd.turnNumber++;
        gd.activePlayerId = player2.getId();
        harness.inMutationScope(() -> stepTriggerService.handleUpkeepTriggers(gd));

        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);

        gd.turnNumber++;
        gd.activePlayerId = player1.getId();
        harness.inMutationScope(() -> stepTriggerService.handleUpkeepTriggers(gd));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().isNonTargeting()).isTrue();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void castCasey() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new CaseyJonesVigilante(), "{1}{R}{R}");
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Delayed discard still resolves after Casey leaves the battlefield")
    void delayedDiscardSurvivesSourceLeaving() {
        castCasey();
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.setHand(player1, List.of(new CaseyJonesVigilante(), new CaseyJonesVigilante()));
        gd.playerGraveyards.get(player1.getId()).clear();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Delayed discard removes exactly three cards without asking for a choice")
    void delayedDiscardRemovesExactlyThreeCards() {
        castCasey();
        var cards = List.of(new CaseyJonesVigilante(), new CaseyJonesVigilante(),
                new CaseyJonesVigilante(), new CaseyJonesVigilante(), new CaseyJonesVigilante());
        harness.setHand(player1, List.copyOf(cards));
        gd.playerGraveyards.get(player1.getId()).clear();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3).isSubsetOf(cards);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Delayed discard with an empty hand does nothing")
    void delayedDiscardWithEmptyHand() {
        castCasey();
        harness.setHand(player1, List.of());
        gd.playerGraveyards.get(player1.getId()).clear();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
