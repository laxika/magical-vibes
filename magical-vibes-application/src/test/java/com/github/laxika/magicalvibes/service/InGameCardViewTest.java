package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.networking.service.GameLogViewFactory;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Every view of a card in a game shows its perpetual changes and the color chosen for it as a commander")
class InGameCardViewTest extends BaseCardTest {

    private Card changed() {
        Card card = creature("Changed");
        gd.setPerpetualColors(card.getId(), List.of(CardColor.RED));
        gd.setPerpetualManaCost(card, "{R}");
        gd.perpetualCardPowerToughnessModifiers.put(card.getId(), new CardPowerToughnessModifier(3, 1));
        return card;
    }

    private Card blueCommander() {
        Card card = creature("Chooser");
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        card.setCardText("If Chooser is your commander, choose a color before the game begins. Chooser is the chosen color.");
        gd.commanderColorChoices.put(card.getId(), CardColor.BLUE);
        return card;
    }

    private Card creature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{2}");
        card.setPower(2);
        card.setToughness(2);
        card.setOwnerId(player1.getId());
        return card;
    }

    private static void assertChanged(CardView view) {
        assertThat(view.name()).isEqualTo("Changed");
        assertThat(view.colors()).containsExactly(CardColor.RED);
        assertThat(view.manaCost()).isEqualTo("{R}");
        assertThat(view.power()).isEqualTo(5);
        assertThat(view.toughness()).isEqualTo(3);
    }

    private static void assertPrinted(CardView view) {
        assertThat(view.name()).isEqualTo("Changed");
        assertThat(view.colors()).isEmpty();
        assertThat(view.manaCost()).isEqualTo("{2}");
        assertThat(view.power()).isEqualTo(2);
    }

    private List<CardView> prompted(PendingInteraction interaction) {
        InteractionPromptProjectionRegistry projections = new InteractionPromptProjectionRegistry(new CardViewFactory(), gqs);
        return ((InteractionPromptMessage) projections.project(gd, interaction, player1.getId()).orElseThrow()).cards();
    }

    @Test
    @DisplayName("A prompt over looked-at cards shows them as they are in the game")
    void lookedAtCardsPrompt() {
        List<CardView> cards = prompted(new PendingInteraction.Scry(player1.getId(), List.of(changed(), blueCommander())));

        assertChanged(cards.getFirst());
        assertThat(cards.getLast().colors()).containsExactly(CardColor.BLUE);
        assertThat(cards.getLast().color()).isEqualTo(CardColor.BLUE);
    }

    @Test
    @DisplayName("A search over several zones shows the cards as they are in the game")
    void multiZoneSearchPrompt() {
        Card card = changed();
        gd.playerHands.get(player2.getId()).clear();
        gd.playerGraveyards.get(player2.getId()).add(card);

        assertChanged(prompted(PendingInteraction.CardPick.upTo(1, player1.getId(), List.of(card),
                GameText.plain("Choose."), new CardChoiceContext.ExileFoundCards(player2.getId(), "Changed", null, null,
                        List.of(), new CardChoiceContext.ExileFoundCards.SearchedZones(
                                Set.of(Zone.HAND, Zone.GRAVEYARD), 0), false)))
                .getFirst());
    }

    @Test
    @DisplayName("An exiled card is shown as it is in the game, and one the player may not look at stays a nameless placeholder")
    void exiledCardPrompt() {
        Card faceUp = changed();
        gd.addToExile(player2.getId(), faceUp);
        Card hidden = changed();
        gd.addToExile(player2.getId(), hidden, null, true);

        List<CardView> cards = prompted(PendingInteraction.CardPick.one(player1.getId(),
                List.of(faceUp, hidden), GameText.plain("Choose."), new CardChoiceContext.EnterAsCopy()));

        assertChanged(cards.getFirst());
        assertThat(cards.getLast().name()).isEqualTo("Face-down card");
        assertThat(cards.getLast().colors()).isNullOrEmpty();
        assertThat(cards.getLast().manaCost()).isNull();
    }

    @Test
    @DisplayName("A graveyard card offered as a target is shown as it is in the game")
    void graveyardTargetPrompt() {
        Card card = changed();
        gd.playerGraveyards.get(player2.getId()).add(card);

        assertChanged(prompted(new PendingInteraction.PermanentChoice(player1.getId(), List.of(card.getId()), List.of(), null,
                "Choose.")).getFirst());
    }

    @Test
    @DisplayName("A spell on the stack, and a card exiled with a permanent, are shown as they are in the game")
    void stackAndExiledWithPermanent() {
        Card spell = changed();
        gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, spell, player1.getId(), "Changed", List.of()));
        Permanent jailer = harness.addToBattlefieldAndReturn(player1, creature("Jailer"));
        gd.addToExile(player2.getId(), changed(), jailer.getId());

        var state = harness.publishedGameState(player2);

        assertChanged(state.stack().getLast().card());
        assertChanged(shown(jailer).exiledWithCards().getFirst());
    }

    @Test
    @DisplayName("A permanent is shown in the color it perpetually became or that was chosen for it as a commander")
    void permanentShowsItsColors() {
        Permanent commander = harness.addToBattlefieldAndReturn(player1, blueCommander());
        Permanent changed = harness.addToBattlefieldAndReturn(player1, changed());

        assertThat(shown(commander).card().colors()).containsExactly(CardColor.BLUE);
        assertChanged(shown(changed).card().toBuilder().power(5).toughness(3).build());
        assertThat(shown(changed).effectivePower()).isEqualTo(5);
    }

    private PermanentView shown(Permanent permanent) {
        return harness.publishedGameState(player2).battlefields().stream().flatMap(List::stream)
                .filter(view -> view.id().equals(permanent.getId())).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("A log line and an ability show a visible source's changes, but no perpetual change of a card that is hidden now")
    void placesThatNameACardThatMovedOnHideItsChangesWhileItIsHidden() {
        Card card = changed();
        gd.playerGraveyards.get(player1.getId()).add(card);
        gd.stack.add(new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, player1.getId(), "Changed's ability", List.of()));
        assertChanged(logged(card));
        assertChanged(harness.publishedGameState(player2).stack().getLast().card());

        gd.playerGraveyards.get(player1.getId()).remove(card);
        gd.playerHands.get(player1.getId()).add(card);
        assertPrinted(logged(card));
        assertPrinted(harness.publishedGameState(player2).stack().getLast().card());

        Card commander = blueCommander();
        gd.playerDecks.get(player1.getId()).add(commander);
        assertThat(logged(commander).colors()).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("A log line doesn't give a face-down permanent away by the perpetual changes of its card")
    void logLineHidesTheChangesOfAFaceDownPermanentsCard() {
        Card card = changed();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        assertChanged(logged(card));

        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        assertPrinted(logged(card));
    }

    private CardView logged(Card card) {
        List<GameLogEntry> log = new ArrayList<>(List.of(GameLog.cardThen(card, " is named.")));
        return new GameLogViewFactory(new CardViewFactory()).createAll(log, player2.getId(),
                        (named, view) -> GameViewProjectionFactory.withPublicCharacteristics(gd, named, view))
                .getFirst().segments().getFirst().card();
    }
}
