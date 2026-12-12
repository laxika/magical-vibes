package com.github.laxika.magicalvibes.cards.e;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.c.CaribouRange;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.c.CanoptekWraith;
import com.github.laxika.magicalvibes.cards.n.NevinyrralsDisk;
import com.github.laxika.magicalvibes.cards.n.NotionThief;
import com.github.laxika.magicalvibes.cards.o.OutOfTheTombs;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({EnduringRenewal.class, ElvishHealer.class, BalduvianBears.class, Forest.class, Plains.class,
        CaribouRange.class, NevinyrralsDisk.class})
class EnduringRenewalTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent sees the controller's hand; controller does not see the opponent's")
    void onlyControllerHandRevealed() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setHand(player1, List.of(new ElvishHealer()));
        harness.setHand(player2, List.of(new BalduvianBears()));
        harness.clearMessages();

        harness.passPriority(player1);

        List<String> p2Messages = harness.getConn2().getSentMessages();
        assertThat(p2Messages).anyMatch(m -> m.contains("\"opponentHand\"") && m.contains("Elvish Healer"));

        List<String> p1Messages = harness.getConn1().getSentMessages();
        assertThat(p1Messages).anyMatch(m -> m.contains("\"opponentHand\":[]"));
        assertThat(p1Messages).noneMatch(m -> m.contains("\"opponentHand\"") && m.contains("Balduvian Bears"));
    }

    @Test
    @DisplayName("Revealed creature card goes to the graveyard instead of being drawn")
    void revealedCreatureGoesToGraveyard() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setHand(player1, new ArrayList<>());
        harness.setLibrary(player1, new ArrayList<>(List.of(new BalduvianBears(), new Forest())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.assertInGraveyard(player1, "Balduvian Bears");
        harness.assertNotInHand(player1, "Balduvian Bears");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gameLogContains("reveals")).isTrue();
    }

    @Test
    @DisplayName("Revealed non-creature is drawn normally")
    void revealedNonCreatureIsDrawn() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setHand(player1, new ArrayList<>());
        harness.setLibrary(player1, new ArrayList<>(List.of(new Plains(), new Forest())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.assertInHand(player1, "Plains");
        harness.assertNotInGraveyard(player1, "Plains");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("Does not replace an opponent's draw")
    void opponentDrawIsNotReplaced() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setHand(player2, new ArrayList<>());
        harness.setLibrary(player2, new ArrayList<>(List.of(new BalduvianBears(), new Forest())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        harness.assertInHand(player2, "Balduvian Bears");
        harness.assertNotInGraveyard(player2, "Balduvian Bears");
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("An empty library still causes a draw attempt and a loss")
    void emptyLibraryStillLoses() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setLibrary(player1, new ArrayList<>());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @CardUsed(NotionThief.class)
    @DisplayName("The card Enduring Renewal has its controller draw is still replaced by another replacement")
    void itsDrawGoesThroughTheOtherReplacements() {
        harness.addToBattlefield(player2, new EnduringRenewal());
        harness.addToBattlefield(player1, new NotionThief());
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>());
        harness.setLibrary(player1, new ArrayList<>(List.of(new Forest())));
        harness.setLibrary(player2, new ArrayList<>(List.of(new Plains(), new Forest())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        harness.handleListChoice(player2, "Enduring Renewal");

        harness.assertInHand(player1, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName).containsExactly("Plains", "Forest");
    }

    @Test
    @CardUsed({OutOfTheTombs.class, CanoptekWraith.class})
    @DisplayName("With an empty library its draw is replaced by Out of the Tombs")
    void itsEmptyLibraryDrawIsReplacedByOutOfTheTombs() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.addToBattlefield(player1, new OutOfTheTombs());
        harness.setLibrary(player1, new ArrayList<>());
        harness.setGraveyard(player1, new ArrayList<>(List.of(new CanoptekWraith())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.handleListChoice(player1, "Enduring Renewal");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Canoptek Wraith");
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Creature milled by the draw replacement is not returned to hand")
    void milledCreatureNotReturnedToHand() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.setHand(player1, new ArrayList<>());
        harness.setLibrary(player1, new ArrayList<>(List.of(new BalduvianBears())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Balduvian Bears");
        harness.assertNotInHand(player1, "Balduvian Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature put into the graveyard from the battlefield returns to hand")
    void creatureDiesReturnsToHand() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Balduvian Bears");
        harness.assertNotInGraveyard(player1, "Balduvian Bears");
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Returns a creature owned by the controller when an opponent controls it at death")
    void creatureOwnedByControllerReturnsWhenOpponentControlsIt() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        gd.playerBattlefields.get(player2.getId()).add(bears);
        gd.stolenCreatures.put(bears.getId(), player1.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Balduvian Bears");
        harness.assertNotInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Does not trigger for a creature put into an opponent's graveyard")
    void creaturePutIntoOpponentsGraveyardDoesNotTrigger() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        gd.playerBattlefields.get(player2.getId()).remove(bears);
        gd.playerBattlefields.get(player1.getId()).add(bears);
        gd.stolenCreatures.put(bears.getId(), player2.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears));

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Balduvian Bears");
        harness.assertNotInHand(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Return fizzles if the creature leaves the graveyard in response")
    void returnFizzlesIfRemovedFromGraveyard() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears));

        assertThat(gd.stack).isNotEmpty();
        Card dead = gd.playerGraveyards.get(player1.getId()).stream()
                .filter(c -> c.getName().equals("Balduvian Bears"))
                .findFirst()
                .orElseThrow();
        gd.playerGraveyards.get(player1.getId()).remove(dead);
        gd.addToExile(player1.getId(), dead);

        harness.passBothPriorities();

        harness.assertNotInHand(player1, "Balduvian Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(dead);
        assertThat(gameLogContains("into their hand")).isFalse();
    }

    @Test
    @CardUsed({CaribouRange.class})
    @DisplayName("A creature token ceases to exist before the return trigger resolves")
    void tokenCreatureIsNotReturnedToHand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent range = harness.addToBattlefieldAndReturn(player1, new CaribouRange());
        harness.addToBattlefield(player1, new EnduringRenewal());
        range.setAttachedTo(forest.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Caribou");
        String tokenId = token.getCard().getId().toString();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, token));

        assertThat(gd.stack).isNotEmpty();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(card -> card.getId().toString().equals(tokenId));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().toString().equals(tokenId));
        assertThat(gameLogContains("into their hand")).isFalse();
    }

    @Test
    @CardUsed({NevinyrralsDisk.class})
    @DisplayName("Creatures return when Enduring Renewal is destroyed at the same time")
    void simultaneousDestructionStillReturnsCreature() {
        harness.addToBattlefield(player1, new EnduringRenewal());
        harness.addToBattlefield(player1, new BalduvianBears());
        Permanent disk = harness.addToBattlefieldAndReturn(player1, new NevinyrralsDisk());
        disk.untap();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 2, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Enduring Renewal");
        harness.assertInHand(player1, "Balduvian Bears");
        harness.assertNotInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("An old return trigger cannot find a creature that left and re-entered its graveyard")
    void oldTriggerDoesNotReturnNewGraveyardObject() {
        Permanent renewal = harness.addToBattlefieldAndReturn(player1, new EnduringRenewal());
        BalduvianBears card = new BalduvianBears();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        harness.setHand(player1, List.of());

        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
            harness.getPermanentRemovalService().removePermanentToExile(gd, renewal);
            harness.getPermanentRemovalService().removeCardFromGraveyardById(gd, card.getId());
        });
        Permanent returnedBears = harness.addToBattlefieldAndReturn(player1, card);
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, returnedBears));

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Balduvian Bears");
        harness.assertNotInHand(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("A face-down Enduring Renewal has no text, so a creature on top is drawn")
    void faceDownRenewalDoesNotReplaceDraws() {
        harness.addToBattlefieldAndReturn(player1, new EnduringRenewal()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, new ArrayList<>());
        harness.setLibrary(player1, new ArrayList<>(List.of(new BalduvianBears(), new Forest())));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.assertInHand(player1, "Balduvian Bears");
        harness.assertNotInGraveyard(player1, "Balduvian Bears");
    }
}
