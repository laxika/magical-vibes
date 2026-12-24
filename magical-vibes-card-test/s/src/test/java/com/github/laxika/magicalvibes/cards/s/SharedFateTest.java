package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TomorrowAzamisFamiliar;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SharedFate.class, Forest.class, AlphaMyr.class, Divination.class, GrizzlyBears.class,
        TomorrowAzamisFamiliar.class, SagesOfTheAnima.class})
class SharedFateTest extends BaseCardTest {

    @Test
    @DisplayName("A draw exiles the top card of an opponent's library face down")
    void drawIsReplacedByOpponentLibraryExile() {
        SharedFate source = new SharedFate();
        harness.addToBattlefield(player1, source);
        CardSetup setup = prepareDraw(player1, new AlphaMyr());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(setup.drawerLibraryCard());
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(setup.remainingOpponentCard());
        assertThat(gd.playerHands.get(player1.getId())).noneMatch(c -> c.getId().equals(setup.exiledCard().getId()));

        ExiledCardEntry entry = gd.findExiledCard(setup.exiledCard().getId());
        assertThat(entry.ownerId()).isEqualTo(player2.getId());
        assertThat(entry.sourcePermanentId()).isEqualTo(harness.getPermanentId(player1, "Shared Fate"));
        assertThat(entry.faceDown()).isTrue();
        assertThat(entry.exilerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("With two opponents, the drawer chooses whose library each replaced draw exiles from")
    void drawerChoosesTheOpponentForEachDraw() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new SharedFate());
        Card ownCard = new Forest();
        Card secondCard = new AlphaMyr();
        Card thirdCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(ownCard));
        harness.setLibrary(player2, List.of(secondCard));
        harness.setLibrary(player3, List.of(thirdCard, new Forest()));
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice first = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        assertThat(first.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.findExiledCard(thirdCard.getId()).exilerId()).isEqualTo(player1.getId());
        PendingInteraction.PermanentChoice second = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(second.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.findExiledCard(secondCard.getId()).exilerId()).isEqualTo(player1.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The other player also exiles from an opponent's library when drawing")
    void eachPlayerUsesAnOpponentsLibrary() {
        SharedFate source = new SharedFate();
        harness.addToBattlefield(player1, source);
        CardSetup setup = prepareDraw(player2, new AlphaMyr());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(setup.drawerLibraryCard());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(setup.remainingOpponentCard());
        assertThat(gd.playerHands.get(player2.getId())).noneMatch(c -> c.getId().equals(setup.exiledCard().getId()));

        ExiledCardEntry entry = gd.findExiledCard(setup.exiledCard().getId());
        assertThat(entry.ownerId()).isEqualTo(player1.getId());
        assertThat(entry.sourcePermanentId()).isEqualTo(harness.getPermanentId(player1, "Shared Fate"));
        assertThat(entry.faceDown()).isTrue();
        assertThat(entry.exilerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The player who exiled a card with Shared Fate can cast it normally")
    void drawerCanCastExiledSpell() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, setup.exiledCard().getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Alpha Myr");
        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNull();
    }

    @Test
    @DisplayName("The player who did not exile a card cannot cast it with Shared Fate")
    void nonExilerCannotCastExiledSpell() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player2, setup.exiledCard().getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
    }

    @Test
    @DisplayName("The player who exiled a land with Shared Fate can play it")
    void drawerCanPlayExiledLand() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new Forest());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, setup.exiledCard().getId());

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNull();
    }

    @Test
    @DisplayName("Shared Fate's permission ends when the enchantment leaves the battlefield")
    void permissionEndsWhenSourceLeaves() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        gd.playerBattlefields.get(player1.getId()).clear();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromExile(player1, setup.exiledCard().getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
    }

    @Test
    @DisplayName("An empty opponent library replaces the draw without losing the game")
    void emptyOpponentLibraryExilesNothing() {
        harness.addToBattlefield(player1, new SharedFate());
        Card remaining = new Forest();
        harness.setLibrary(player1, List.of(remaining));
        harness.setLibrary(player2, List.of());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.winnerPlayerId).isNull();
    }

    @Test
    @DisplayName("The drawing player chooses which Shared Fate replaces a draw")
    void multipleCopiesRequireReplacementChoice() {
        harness.addToBattlefield(player1, new SharedFate());
        harness.addToBattlefield(player2, new SharedFate());
        CardSetup setup = prepareDraw(player2, new AlphaMyr());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(setup.exiledCard(), setup.remainingOpponentCard());
    }

    @Test
    @DisplayName("An empty own library does not prevent Shared Fate from replacing a draw")
    void emptyOwnLibraryStillExilesOpponentCard() {
        harness.addToBattlefield(player1, new SharedFate());
        Card exiled = new AlphaMyr();
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(exiled));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
        assertThat(gd.findExiledCard(exiled.getId()).exilerId()).isEqualTo(player1.getId());
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.winnerPlayerId).isNull();
    }

    @Test
    @DisplayName("Shared Fate does not waive an exiled spell's mana cost")
    void exiledSpellRequiresManaPayment() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, setup.exiledCard().getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Alpha Myr");
    }

    @Test
    @DisplayName("A new Shared Fate cannot grant access to cards exiled by a departed copy")
    void replacementSourceDoesNotRestoreOldPermission() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.addToBattlefield(player1, new SharedFate());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, setup.exiledCard().getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Each draw of a two-card draw exiles the next top card of the opponent's library")
    void eachDrawOfASequenceExilesTheNextTopCard() {
        harness.addToBattlefield(player1, new SharedFate());
        Card own = new Forest();
        Card first = new AlphaMyr();
        Card second = new GrizzlyBears();
        Card third = new Forest();
        harness.setLibrary(player1, List.of(own));
        harness.setLibrary(player2, List.of(first, second, third));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));

        assertThat(gd.findExiledCard(first.getId()).exilerId()).isEqualTo(player1.getId());
        assertThat(gd.findExiledCard(second.getId()).exilerId()).isEqualTo(player1.getId());
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(third);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(own);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(first, second, own);
    }

    @Test
    @DisplayName("The second draw of a sequence waits until the first replaced draw's opponent is chosen")
    void secondDrawWaitsForTheFirstReplacementsChoice() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new SharedFate());
        Card secondCard = new AlphaMyr();
        Card thirdCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(secondCard));
        harness.setLibrary(player3, List.of(thirdCard));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        assertThat(gd.findExiledCard(secondCard.getId())).isNull();
        assertThat(gd.findExiledCard(thirdCard.getId())).isNull();
        assertThat(gd.pendingCardDraws).isNotEmpty();
    }

    @Test
    @DisplayName("An opponent with an empty library can't be chosen while another opponent has a card")
    void opponentWithEmptyLibraryIsNotOffered() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new SharedFate());
        Card exiled = new AlphaMyr();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of());
        harness.setLibrary(player3, List.of(exiled));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.findExiledCard(exiled.getId()).ownerId()).isEqualTo(player3.getId());
        assertThat(gd.findExiledCard(exiled.getId()).exilerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Only the player who exiled a card may look at it, and still may after Shared Fate leaves")
    void exilerMayLookAtTheCardForAsLongAsItIsExiled() {
        harness.addToBattlefield(player1, new SharedFate());
        CardSetup setup = prepareDraw(player2, new AlphaMyr());
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(FaceDownVisibility.exileViewers(gd, setup.exiledCard().getId()))
                .containsExactly(player2.getId());

        gd.playerBattlefields.get(player1.getId()).clear();

        assertThat(FaceDownVisibility.exileViewers(gd, setup.exiledCard().getId()))
                .containsExactly(player2.getId());
    }

    @Test
    @DisplayName("With two Shared Fates of one player the drawer chooses which one exiles the card and tracks it")
    void drawerChoosesWhichOfTwoSharedFatesTracksTheCard() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new SharedFate());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactly("Shared Fate (1)", "Shared Fate (2)");
        harness.handleListChoice(player1, "Shared Fate (2)");

        assertThat(gd.findExiledCard(setup.exiledCard().getId()).sourcePermanentId()).isEqualTo(second.getId());
        gd.playerBattlefields.get(player1.getId()).remove(second);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(first);
        assertThatThrownBy(() -> harness.castFromExile(player1, setup.exiledCard().getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
    }

    @Test
    @DisplayName("The drawing player chooses between Shared Fate and a look-at-the-top replacement of their own")
    void competesWithALookAtTopReplacement() {
        harness.addToBattlefield(player1, new TomorrowAzamisFamiliar());
        harness.addToBattlefield(player2, new SharedFate());
        CardSetup setup = prepareDraw(player1, new AlphaMyr());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactlyInAnyOrder("Shared Fate", "Tomorrow, Azami's Familiar");
        assertThat(gd.findExiledCard(setup.exiledCard().getId())).isNull();

        harness.handleListChoice(player1, "Shared Fate");

        assertThat(gd.findExiledCard(setup.exiledCard().getId()).exilerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The drawing player chooses between Shared Fate and Sages of the Anima before either applies")
    void competesWithSagesOfTheAnima() {
        harness.addToBattlefield(player1, new SagesOfTheAnima());
        harness.addToBattlefield(player2, new SharedFate());
        Card ownCreature = new GrizzlyBears();
        Card ownLand = new Forest();
        Card opponentsTop = new AlphaMyr();
        Card opponentsSecond = new Forest();
        harness.setLibrary(player1, List.of(ownCreature, ownLand));
        harness.setLibrary(player2, List.of(opponentsTop, opponentsSecond));
        harness.setHand(player1, List.of());

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder("Sages of the Anima", "Shared Fate");
        assertThat(gd.findExiledCard(opponentsTop.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownCreature, ownLand);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleListChoice(player1, "Sages of the Anima");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCreature);
        assertThat(gd.findExiledCard(opponentsTop.getId())).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsTop, opponentsSecond);
    }

    private CardSetup prepareDraw(com.github.laxika.magicalvibes.model.Player drawer, Card exiledCard) {
        Card drawerLibraryCard = new Forest();
        Card remainingOpponentCard = new Forest();
        com.github.laxika.magicalvibes.model.Player opponent = drawer.getId().equals(player1.getId())
                ? player2 : player1;
        harness.setLibrary(drawer, List.of(drawerLibraryCard));
        harness.setLibrary(opponent, List.of(exiledCard, remainingOpponentCard));
        return new CardSetup(drawerLibraryCard, remainingOpponentCard, exiledCard);
    }

    private record CardSetup(Card drawerLibraryCard, Card remainingOpponentCard, Card exiledCard) {
    }

    @Test
    @DisplayName("A face-down Shared Fate has no text, so its controller draws normally")
    void faceDownSharedFateDoesNotReplaceDraws() {
        harness.addToBattlefieldAndReturn(player1, new SharedFate()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Card own = new AlphaMyr();
        Card opponents = new Forest();
        harness.setLibrary(player1, List.of(own));
        harness.setLibrary(player2, List.of(opponents));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(own);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponents);
    }
}
