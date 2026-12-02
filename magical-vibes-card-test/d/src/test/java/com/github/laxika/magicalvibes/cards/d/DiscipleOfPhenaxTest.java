package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DiscipleOfPhenax.class, BlackKnight.class, GrizzlyBears.class, HillGiant.class, DarkBetrayal.class})
class DiscipleOfPhenaxTest extends BaseCardTest {

    private PendingInteraction.MultiGraveyardChoice activeChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private void chooseFromHand(Player chooser, int... handIndices) {
        List<Card> hand = gd.playerHands.get(chooser.getId());
        harness.handleMultipleCardsChosen(chooser,
                Arrays.stream(handIndices).mapToObj(index -> hand.get(index).getId()).toList());
    }

    private void chooseRevealed(Player chooser, int index) {
        harness.handleMultipleCardsChosen(chooser, List.of(activeChoice().cards().get(index).getId()));
    }

    private void castDisciple() {
        harness.setHand(player1, List.of(new DiscipleOfPhenax()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("ETB reveals cards equal to black devotion and discards the controller's choice")
    void etbUsesBlackDevotion() {
        harness.setHand(player2, List.of(new GrizzlyBears(), new HillGiant(), new GrizzlyBears()));

        castDisciple();

        PendingInteraction.MultiGraveyardChoice reveal = activeChoice();
        assertThat(reveal.playerId()).isEqualTo(player2.getId());
        assertThat(reveal.maxCount()).isEqualTo(2);

        chooseFromHand(player2, 0, 1);

        assertThat(activeChoice().playerId()).isEqualTo(player1.getId());
        chooseRevealed(player1, 1);

        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Additional black devotion increases the number of revealed cards")
    void additionalBlackDevotionIncreasesRevealCount() {
        harness.addToBattlefield(player1, new BlackKnight());
        harness.setHand(player2, List.of(
                new GrizzlyBears(), new HillGiant(), new GrizzlyBears(), new HillGiant(), new GrizzlyBears()));

        castDisciple();

        assertThat(activeChoice().maxCount()).isEqualTo(4);
        chooseFromHand(player2, 0, 1, 2, 3);
        chooseRevealed(player1, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(4);
    }

    @Test
    @DisplayName("The ETB ability cannot target a permanent")
    void cannotTargetPermanent() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DiscipleOfPhenax()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, permanent.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("This spell can only target players");
    }

    @Test
    @DisplayName("A hand no larger than the devotion is revealed in full and its lone card discarded")
    void revealsEntireSmallHandAndDiscardsOneCard() {
        DiscipleOfPhenax card = new DiscipleOfPhenax();
        harness.setHand(player2, List.of(card));

        castDisciple();

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(card);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An empty target hand needs no choice")
    void emptyHandDoesNotRequireAChoice() {
        harness.setHand(player2, List.of());

        castDisciple();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The ability can target its controller")
    void canTargetItsController() {
        DiscipleOfPhenax card = new DiscipleOfPhenax();
        harness.setHand(player1, List.of(new DiscipleOfPhenax(), card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0, 0, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
    }

    @Test
    @DisplayName("Devotion is counted as the ability resolves, after the Disciple left")
    void sourceLeavingBeforeResolutionReducesDevotionToZero() {
        DiscipleOfPhenax card = new DiscipleOfPhenax();
        harness.setHand(player2, List.of(new DarkBetrayal(), card));
        harness.setHand(player1, List.of(new DiscipleOfPhenax()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player2, 0,
                harness.getPermanentId(player1, "Disciple of Phenax"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Disciple of Phenax");
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(card);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The controller discards one of the revealed cards; an opponent's devotion doesn't count")
    void discardChoiceIsAmongRevealedCardsAndIgnoresOpponentsDevotion() {
        DiscipleOfPhenax hidden = new DiscipleOfPhenax();
        DiscipleOfPhenax chosen = new DiscipleOfPhenax();
        DiscipleOfPhenax other = new DiscipleOfPhenax();
        harness.setHand(player2, List.of(hidden, chosen, other));
        harness.addToBattlefield(player2, new DiscipleOfPhenax());

        castDisciple();

        assertThat(activeChoice().maxCount()).isEqualTo(2);
        chooseFromHand(player2, 2, 1);
        assertThat(activeChoice().cards()).extracting(Card::getId).containsExactly(chosen.getId(), other.getId());
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(chosen);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(hidden, other);
    }
}
