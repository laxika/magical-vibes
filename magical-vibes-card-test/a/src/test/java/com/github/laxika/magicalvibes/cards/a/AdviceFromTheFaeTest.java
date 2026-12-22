package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.SafeholdSentry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdviceFromTheFae.class, SafeholdSentry.class})
class AdviceFromTheFaeTest extends BaseCardTest {

    private List<Card> setupTopFive() {
        List<Card> top = List.of(
                new SafeholdSentry(), new SafeholdSentry(), new SafeholdSentry(),
                new SafeholdSentry(), new SafeholdSentry());
        harness.setLibrary(player1, top);
        harness.setHand(player1, List.of(new AdviceFromTheFae()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        return top;
    }

    @Test
    @DisplayName("Controlling more creatures than each other player keeps two cards")
    void keepsTwoWhenControllingMoreCreatures() {
        addCreatureReady(player1, new SafeholdSentry()); // player1: 1 creature, player2: 0
        List<Card> top = setupTopFive();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(top.get(0).getId(), top.get(1).getId()));
        // The remaining three are ordered onto the bottom of the library.
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2)));

        assertThat(gd.playerHands.get(player1.getId())).contains(top.get(0), top.get(1));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3)
                .containsExactlyInAnyOrder(top.get(2), top.get(3), top.get(4));
    }

    @Test
    @DisplayName("Not controlling more creatures keeps only one card")
    void keepsOneWhenNotControllingMore() {
        addCreatureReady(player1, new SafeholdSentry());
        addCreatureReady(player2, new SafeholdSentry()); // equal counts -> not "more"
        List<Card> top = setupTopFive();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(top.get(0).getId()));
        // The remaining four are ordered onto the bottom of the library.
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2, 3)));

        assertThat(gd.playerHands.get(player1.getId())).contains(top.get(0));
        assertThat(gd.playerHands.get(player1.getId()))
                .doesNotContain(top.get(1), top.get(2), top.get(3), top.get(4));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Controlling fewer creatures than another player keeps only one card")
    void keepsOneWhenOpponentControlsMoreCreatures() {
        addCreatureReady(player2, new SafeholdSentry());
        addCreatureReady(player2, new SafeholdSentry());
        List<Card> top = setupTopFive();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(top.get(0).getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2, 3)));

        assertThat(gd.playerHands.get(player1.getId())).contains(top.get(0));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4)
                .containsExactlyInAnyOrder(top.get(1), top.get(2), top.get(3), top.get(4));
    }

    @Test
    @DisplayName("Unchosen cards go below the untouched library in the chosen order")
    void putsUnchosenCardsBelowUntouchedLibraryInChosenOrder() {
        List<Card> top = setupTopFive();
        Card untouched = new SafeholdSentry();
        List<Card> library = new ArrayList<>(top);
        library.add(untouched);
        harness.setLibrary(player1, library);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(top.get(3).getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(3, 1, 0, 2)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top.get(3));
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(untouched, top.get(4), top.get(1), top.get(0), top.get(2));
    }

    @Test
    @DisplayName("A one-card library goes to hand when two cards would be kept")
    void putsAllAvailableCardsIntoHandWhenLibraryHasFewerThanTwo() {
        addCreatureReady(player1, new SafeholdSentry());
        List<Card> top = setupTopFive();
        harness.setLibrary(player1, List.of(top.get(0)));

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top.get(0));
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Resolves with an empty library without putting anything into hand")
    void resolvesWithAnEmptyLibraryWithoutDrawing() {
        setupTopFive();
        harness.setLibrary(player1, List.of());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Exactly two cards must be put into hand when controlling more creatures")
    void mustKeepExactlyTwoWhenControllingMoreCreatures() {
        addCreatureReady(player1, new SafeholdSentry());
        List<Card> top = setupTopFive();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(top.get(0).getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(top.get(0).getId(), top.get(1).getId(), top.get(2).getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(top.get(1).getId(), top.get(4).getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(top.get(1), top.get(4));
    }

    @Test
    @DisplayName("Exactly one card must be put into hand when not controlling more creatures")
    void mustKeepExactlyOneWhenNotControllingMoreCreatures() {
        List<Card> top = setupTopFive();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(top.get(0).getId(), top.get(1).getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(top.get(2).getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top.get(2));
    }

    @Test
    @DisplayName("Creatures are counted as the spell resolves, not as it is cast")
    void countsCreaturesOnResolution() {
        addCreatureReady(player1, new SafeholdSentry());
        List<Card> top = setupTopFive();

        harness.castSorcery(player1, 0, 0);
        addCreatureReady(player2, new SafeholdSentry());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(top.get(0).getId(), top.get(1).getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(top.get(0).getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top.get(0));
    }

    @Test
    @DisplayName("Can be cast for three blue mana")
    void castForThreeBlueMana() {
        harness.setHand(player1, List.of(new AdviceFromTheFae()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Each hybrid symbol can be paid a different way")
    void castWithMixedHybridPayment() {
        harness.setHand(player1, List.of(new AdviceFromTheFae()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
