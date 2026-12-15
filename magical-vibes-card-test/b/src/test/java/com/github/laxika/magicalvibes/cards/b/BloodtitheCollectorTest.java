package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodtitheCollector.class})
class BloodtitheCollectorTest extends BaseCardTest {

    @Test
    @DisplayName("Does nothing when no opponent lost life this turn")
    void noTriggerWithoutOpponentLifeLoss() {
        harness.setHand(player2, List.of(new BloodtitheCollector()));

        castBloodtitheCollector();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Each opponent discards a card after an opponent lost life")
    void eachOpponentDiscardsAfterOpponentLifeLoss() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);
        harness.setHand(player2, List.of(new BloodtitheCollector(), new BloodtitheCollector()));

        castBloodtitheCollector();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does nothing when only you lost life this turn")
    void noTriggerFromControllerLifeLoss() {
        LifeHistoryFixtures.lostLife(gd, player1.getId(), 1);
        harness.setHand(player2, List.of(new BloodtitheCollector()));

        castBloodtitheCollector();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does nothing when the opponent has no cards in hand")
    void noDiscardWithEmptyOpponentHand() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);
        harness.setHand(player2, List.of());

        castBloodtitheCollector();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Life loss after entry does not create a discard trigger")
    void lifeLossAfterEntryDoesNotTrigger() {
        harness.setHand(player2, List.of(new BloodtitheCollector()));

        castBloodtitheCollector();

        assertThat(gd.stack).isEmpty();
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player2.getId(), 1, "Test life loss"));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Regaining lost life does not prevent the discard trigger")
    void regainingLostLifeDoesNotPreventDiscard() {
        harness.setHand(player2, List.of(new BloodtitheCollector()));
        harness.setLife(player2, 20);
        harness.inMutationScope(() -> {
            harness.getLifeSupport().applyLifeLoss(gd, player2.getId(), 1, "Test life loss");
            harness.getLifeSupport().applyGainLife(gd, player2.getId(), 1);
        });

        castBloodtitheCollector();
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player2.getId(), 1));
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void castBloodtitheCollector() {
        harness.setHand(player1, List.of(new BloodtitheCollector()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
