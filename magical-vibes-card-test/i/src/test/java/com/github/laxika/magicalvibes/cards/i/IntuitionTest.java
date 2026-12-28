package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.t.TrainedArmodon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Intuition.class, TrainedArmodon.class, PsychogenicProbe.class,
        ObNixilisUnshackled.class, AvenMindcensor.class, OppositionAgent.class})
class IntuitionTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving prompts the controller to pick three library cards")
    void resolvingPromptsSearchForThree() {
        setupAndCast();
        setLibrary(5);

        harness.passBothPriorities();

        PendingInteraction.CardPick search =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.playerId()).isEqualTo(player1.getId());
        assertThat(search.count().max()).isEqualTo(3);
        assertThat(search.cards()).hasSize(5);
    }

    @Test
    @DisplayName("Opponent's pick goes to hand, the other two to the graveyard, library shuffled")
    void opponentPickGoesToHandRestToGraveyard() {
        setupAndCast();
        List<Card> library = setLibrary(5);

        harness.passBothPriorities();

        List<UUID> revealed = List.of(library.get(0).getId(), library.get(1).getId(), library.get(2).getId());
        harness.handleMultipleCardsChosen(player1, revealed);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMultipleCardsChosen(player2, List.of(revealed.get(1)));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(revealed.get(1));
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(revealed.get(0), revealed.get(2));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Controller must reveal exactly three cards")
    void controllerMustRevealExactlyThree() {
        setupAndCast();
        List<Card> library = setLibrary(5);

        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(library.get(0).getId(), library.get(1).getId())))
                .hasMessageContaining("exactly 3");
    }

    @Test
    @DisplayName("A library of two cards is searched for both, and the opponent still chooses")
    void smallLibrarySearchesForWhatIsThere() {
        setupAndCast();
        List<Card> library = setLibrary(2);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).count().max())
                .isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(library.get(0).getId(), library.get(1).getId()));
        harness.handleMultipleCardsChosen(player2, List.of(library.get(0).getId()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(library.get(0).getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(library.get(1).getId());
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("An empty library is still shuffled")
    void emptyLibraryStillShuffles() {
        setupAndCast();
        harness.setLibrary(player1, List.of());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);

        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    @Test
    @CardUsed(ObNixilisUnshackled.class)
    @DisplayName("Searching triggers an opponent's search ability")
    void searchTriggersOpponentSearchAbilities() {
        setupAndCast();
        List<Card> library = setLibrary(3);
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 20);

        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, library.stream().map(Card::getId).toList());
        harness.handleMultipleCardsChosen(player2, List.of(library.get(0).getId()));
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("A single-card library needs no opponent choice — that card goes to hand")
    void singleCardLibraryNeedsNoChoice() {
        setupAndCast();
        Card only = new TrainedArmodon();
        harness.setLibrary(player1, List.of(only));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(only.getId());
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The caster cannot target themselves")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new Intuition()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot be cast without targeting an opponent")
    void cannotBeCastWithoutATarget() {
        harness.setHand(player1, List.of(new Intuition()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The same physical library card cannot be revealed more than once")
    void cannotChooseDuplicateCardIds() {
        setupAndCast();
        List<Card> library = setLibrary(5);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(library.get(0).getId(), library.get(0).getId(), library.get(1).getId())))
                .hasMessageContaining("Duplicate");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library);
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("An opponent's Aven Mindcensor prevents finding cards below the top four")
    void mindcensorRestrictsSearchToTopFour() {
        setupAndCast();
        List<Card> library = setLibrary(6);
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(library.get(0).getId(), library.get(1).getId(), library.get(4).getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1,
                List.of(library.get(0).getId(), library.get(1).getId(), library.get(3).getId()));
        harness.handleMultipleCardsChosen(player2, List.of(library.get(3).getId()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactly(library.get(3).getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(library.get(2).getId(), library.get(4).getId(), library.get(5).getId());
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Opposition Agent's controller chooses all three found cards and exiles them")
    void oppositionAgentControlsSearchAndExilesFoundCards() {
        setupAndCast();
        List<Card> library = setLibrary(5);
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.passBothPriorities();

        List<UUID> found = List.of(library.get(0).getId(), library.get(1).getId(), library.get(2).getId());
        harness.handleMultipleCardsChosen(player2, found);

        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrderElementsOf(found);
        for (UUID cardId : found) {
            assertThat(ExilePlayPermissions.holder(gd, cardId)).isEqualTo(player2.getId());
            assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(cardId);
        }
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .doesNotContain(found.toArray(UUID[]::new));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Opposition Agent exiles even the only card found in a one-card library")
    void oppositionAgentExilesOnlyLibraryCard() {
        setupAndCast();
        Card only = new TrainedArmodon();
        harness.setLibrary(player1, List.of(only));
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId)
                .containsExactly(only.getId());
        assertThat(ExilePlayPermissions.holder(gd, only.getId())).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void setupAndCast() {
        harness.setHand(player1, List.of(new Intuition()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0, player2.getId());
    }

    private List<Card> setLibrary(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new TrainedArmodon());
        }
        harness.setLibrary(player1, cards);
        return cards;
    }
}
