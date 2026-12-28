package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.BearerOfMemory;
import com.github.laxika.magicalvibes.cards.i.InvokeTheWinds;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RoguesPassage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KotoseTheSilentSpider.class, GrizzlyBears.class, Plains.class, RoguesPassage.class,
        BearerOfMemory.class, InvokeTheWinds.class})
class KotoseTheSilentSpiderTest extends BaseCardTest {

    @Test
    void exilesTargetEvenWhenNoAdditionalCopiesAreSelected() {
        Card target = new BearerOfMemory();
        Card handCopy = new BearerOfMemory();
        Card libraryCopy = new BearerOfMemory();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player2, List.of(handCopy));
        harness.setLibrary(player2, List.of(libraryCopy));
        harness.castFromHand(player1, new KotoseTheSilentSpider(), "{3}{U}{B}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(target);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        Permanent kotose = findPermanent(player1, "Kotose, the Silent Spider");
        assertThat(gd.getCardsExiledByPermanent(kotose.getId())).containsExactly(target);
        assertThat(gd.playerHands.get(player2.getId())).contains(handCopy);
        assertThat(gd.playerDecks.get(player2.getId())).contains(libraryCopy);
    }

    @Test
    @DisplayName("The search prompt offers only cards it shows, and the card exiled first stays linked to Kotose")
    void searchPromptDoesNotOfferTheCardAlreadyExiled() {
        Card target = new BearerOfMemory();
        Card handCopy = new BearerOfMemory();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player2, List.of(handCopy, new Plains()));
        harness.setLibrary(player2, List.of(new RoguesPassage()));
        harness.castFromHand(player1, new KotoseTheSilentSpider(), "{3}{U}{B}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.getConn1().clearMessages();
        harness.passBothPriorities();

        var choice = gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.validCardIds()).containsExactly(handCopy.getId());
        assertThat(choice.count().max()).isEqualTo(1);
        assertThat(harness.getConn1().getMessagesContaining("MULTI_CARD_PICK")).isNotEmpty()
                .allSatisfy(prompt -> assertThat(prompt)
                        .contains(handCopy.getId().toString(), "Plains", "Passage", "\"maxCount\":1")
                        .doesNotContain(target.getId().toString()));

        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        Permanent kotose = findPermanent(player1, "Kotose, the Silent Spider");
        assertThat(gd.getCardsExiledByPermanent(kotose.getId())).containsExactly(target);
    }

    @Test
    void losingAndRegainingControlDoesNotRestorePlayPermission() {
        Card target = new BearerOfMemory();
        Permanent kotose = resolveKotose(target, List.of(), List.of());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new InvokeTheWinds()));
        harness.addMana(player2, ManaColor.BLUE, 5);
        harness.castAndResolveSorcery(player2, 0, kotose.getId());

        harness.addMana(player2, ManaColor.WHITE, 3);
        assertThatThrownBy(() -> harness.castFromExile(player2, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No permission to play this exiled card");

        prepareMainPhase();
        harness.setHand(player1, List.of(new InvokeTheWinds()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castAndResolveSorcery(player1, 0, kotose.getId());
        harness.addMana(player1, ManaColor.WHITE, 3);
        assertThatThrownBy(() -> harness.castFromExile(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No permission to play this exiled card");
    }

    @Test
    void permissionDoesNotAllowCastingCreaturesDuringOpponentsTurn() {
        Card target = new BearerOfMemory();
        resolveKotose(target, List.of(), List.of());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castFromExile(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getCardsExiledByPermanent(
                findPermanent(player1, "Kotose, the Silent Spider").getId())).contains(target);
        harness.assertNotOnBattlefield(player1, "Bearer of Memory");
    }

    @Test
    void permissionStillRequiresPayingTheManaCost() {
        Card target = new BearerOfMemory();
        Permanent kotose = resolveKotose(target, List.of(), List.of());
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromExile(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getCardsExiledByPermanent(kotose.getId())).contains(target);
        harness.assertNotOnBattlefield(player1, "Bearer of Memory");
    }

    @Test
    void exilesSelectedCardsWithTheSameNameAndTracksThemToKotose() {
        Card target = new GrizzlyBears();
        Card handCopy = new GrizzlyBears();
        Card libraryCopy = new GrizzlyBears();

        Permanent kotose = resolveKotose(target, List.of(handCopy), List.of(libraryCopy));

        assertThat(gd.getCardsExiledByPermanent(kotose.getId()))
                .containsExactlyInAnyOrder(target, handCopy, libraryCopy);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .noneMatch(card -> card.getName().equals("Grizzly Bears"));
        assertThat(gd.playerDecks.get(player2.getId()))
                .noneMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    void allowsPlayingExactlyOneExiledCard() {
        Card target = new GrizzlyBears();
        Card secondCopy = new GrizzlyBears();
        Permanent kotose = resolveKotose(target, List.of(secondCopy), List.of());

        prepareMainPhase();
        harness.addMana(player1, ManaColor.WHITE, 2);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(target.getId()).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getCardsExiledByPermanent(kotose.getId())).contains(secondCopy);

        prepareMainPhase();
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(secondCopy.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No permission to play this exiled card");
    }

    @Test
    void canPlayOneNonbasicLandFromExile() {
        Card target = new RoguesPassage();
        Card secondCopy = new RoguesPassage();
        resolveKotose(target, List.of(secondCopy), List.of());

        prepareMainPhase();
        gs.playCardFromExile(gd, player1, CastRequest.forCard(target.getId()).build());

        harness.assertOnBattlefield(player1, "Rogue's Passage");

        prepareMainPhase();
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(secondCopy.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No permission to play this exiled card");
    }

    @Test
    void doesNotOfferBasicLandCardsAsTargets() {
        Card plains = new Plains();
        harness.setGraveyard(player2, new ArrayList<>(List.of(plains)));
        harness.castFromHand(player1, new KotoseTheSilentSpider(), "{3}{U}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(plains);
    }

    private Permanent resolveKotose(Card target, List<Card> handCopies, List<Card> libraryCopies) {
        harness.setGraveyard(player2, new ArrayList<>(List.of(target)));
        harness.setHand(player2, new ArrayList<>(handCopies));
        harness.setLibrary(player2, libraryCopies);
        harness.castFromHand(player1, new KotoseTheSilentSpider(), "{3}{U}{B}");
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        // The first sentence exiled the target, so the search can't find it (CR 701.23a).
        List<Card> found = new ArrayList<>(handCopies);
        found.addAll(libraryCopies);
        if (found.isEmpty()) {
            // The searched hand and library are still looked at, with nothing to find.
            assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).validCardIds()).isEmpty();
            harness.handleMultipleCardsChosen(player1, List.of());
        } else {
            harness.handleMultipleCardsChosen(player1, found.stream().map(Card::getId).toList());
            harness.passBothPriorities();
        }
        return findPermanent(player1, "Kotose, the Silent Spider");
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
