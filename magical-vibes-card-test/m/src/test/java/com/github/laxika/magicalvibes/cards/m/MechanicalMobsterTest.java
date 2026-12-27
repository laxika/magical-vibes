package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MechanicalMobster.class, GrizzlyBears.class, LightningBolt.class, Mountain.class, GroundSeal.class})
class MechanicalMobsterTest extends BaseCardTest {

    private Permanent bears;
    private final LightningBolt graveyardCard = new LightningBolt();

    @Test
    @DisplayName("The chosen graveyard card is exiled, then the target creature connives")
    void entersExilesGraveyardCardThenTargetCreatureConnives() {
        harness.setGraveyard(player2, List.of(graveyardCard));
        castMobster(new Mountain(), new GrizzlyBears());

        chooseTargets(List.of(graveyardCard.getId()));
        harness.assertInGraveyard(player2, "Lightning Bolt");
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(graveyardCard);
        discardByName("Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertInHand(player1, "Mountain");
    }

    @Test
    @DisplayName("Discarding a land puts no counter on the conniving creature")
    void landDiscardDoesNotPutCounterOnTarget() {
        harness.setGraveyard(player2, List.of(graveyardCard));
        castMobster(new GrizzlyBears(), new Mountain());

        chooseTargets(List.of(graveyardCard.getId()));
        harness.passBothPriorities();
        discardByName("Mountain");

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Without a graveyard target nothing is exiled and the creature still connives")
    void mayTargetNoGraveyardCard() {
        harness.setGraveyard(player2, List.of(graveyardCard));
        castMobster(new Mountain(), new GrizzlyBears());

        chooseTargets(List.of());
        harness.passBothPriorities();
        discardByName("Grizzly Bears");

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The graveyard card is still exiled when the target creature is gone")
    void exilesTheCardWhenTheCreatureIsGone() {
        harness.setGraveyard(player2, List.of(graveyardCard));
        castMobster(new Mountain(), new GrizzlyBears());

        chooseTargets(List.of(graveyardCard.getId()));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(graveyardCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Mountain");
    }

    @Test
    @DisplayName("Only a creature you control can be the target that connives")
    void entersAbilityCannotTargetOpponentCreature() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castMobster(new Mountain(), new GrizzlyBears());

        assertThat(creatureChoice().validPermanentIds()).contains(bears.getId()).doesNotContain(opponentCreature.getId());
    }

    @Test
    @DisplayName("The creature connives when every graveyard is empty")
    void connivesWhenEveryGraveyardIsEmpty() {
        castMobster(new Mountain(), new GrizzlyBears());

        chooseCreature();
        harness.passBothPriorities();
        discardByName("Grizzly Bears");

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertInHand(player1, "Mountain");
    }

    @Test
    @DisplayName("The graveyard card is a target: where graveyard cards can't be targeted none is exiled")
    void groundSealKeepsTheGraveyardCardFromBeingExiled() {
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setGraveyard(player2, List.of(graveyardCard));
        castMobster(new Mountain(), new GrizzlyBears());

        chooseCreature();
        harness.passBothPriorities();
        discardByName("Grizzly Bears");

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertInGraveyard(player2, "Lightning Bolt");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    /** Casts Mechanical Mobster beside a creature, with {@code inHand} left in hand and {@code drawn} on the library. */
    private void castMobster(Card inHand, Card drawn) {
        bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MechanicalMobster(), inHand));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private PendingInteraction.PermanentChoice creatureChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
    }

    private void chooseCreature() {
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bears.getId());
    }

    /** Chooses the targets as the ability goes on the stack: the graveyard cards {@code cards}, {@link #bears}. */
    private void chooseTargets(List<UUID> cards) {
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, cards);
        chooseCreature();
        assertThat(gd.stack).hasSize(1);
    }

    private void discardByName(String cardName) {
        List<Card> hand = gd.playerHands.get(player1.getId());
        int index = -1;
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getName().equals(cardName)) {
                index = i;
                break;
            }
        }
        assertThat(index).as("card '%s' is in hand", cardName).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, index);
    }
}
