package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.FlyingMen;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({Dragonstorm.class, DragonWhelp.class, FlyingMen.class})
class DragonstormTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving presents only Dragon permanent cards")
    void resolvingPresentsOnlyDragons() {
        castDragonstorm();
        setupLibrary();

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        List<Card> offered = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        assertThat(offered).extracting(Card::getName).containsExactly("Dragon Whelp");
        assertThat(offered).allMatch(c -> c.getSubtypes().contains(CardSubtype.DRAGON));
    }

    @Test
    @DisplayName("Choosing a Dragon puts it onto the battlefield")
    void choosingDragonPutsItOntoBattlefield() {
        castDragonstorm();
        setupLibrary();

        resolveAllTriggers();

        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Dragon Whelp");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Flying Men");
    }

    @Test
    @DisplayName("The search may fail to find a Dragon")
    void searchMayFailToFindDragon() {
        Card nonDragon = new FlyingMen();
        harness.setLibrary(player1, List.of(nonDragon));
        castDragonstorm();

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Dragon Whelp");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonDragon);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Storm copies the spell once for each spell cast before it this turn")
    void stormCopiesForEachPriorSpell() {
        castEarlierThisTurn(gd, player1.getId(), new FlyingMen());
        castEarlierThisTurn(gd, player2.getId(), new FlyingMen());

        castDragonstorm();

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(2);
        assertThat(gd.stack.stream().filter(StackEntry::isCopy))
                .allMatch(e -> e.getCard().getName().equals("Dragonstorm"));
    }

    @Test
    @DisplayName("Cast as the first spell of the turn, Storm creates no copies")
    void stormWithNoPriorSpellsCreatesNoCopies() {
        castDragonstorm();

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).isEmpty();
        assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Dragonstorm"));
    }

    @Test
    @DisplayName("Each Storm copy resolves Dragonstorm's library search")
    void stormCopiesResolveLibrarySearch() {
        Card firstDragon = new DragonWhelp();
        Card secondDragon = new DragonWhelp();
        harness.setLibrary(player1, List.of(firstDragon, secondDragon));
        castEarlierThisTurn(gd, player1.getId(), new FlyingMen());

        castDragonstorm();
        resolveAllTriggers();

        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Dragon Whelp", "Dragon Whelp");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A Dragon may be left in the library even when one can be found")
    void mayDeclineAvailableDragon() {
        Card dragon = new DragonWhelp();
        harness.setLibrary(player1, List.of(dragon));
        castDragonstorm();
        resolveAllTriggers();

        harness.handleCardChosen(player1, -1);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(dragon);
        harness.assertNotOnBattlefield(player1, "Dragon Whelp");
        harness.assertInGraveyard(player1, "Dragonstorm");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Storm does not count spells cast after Dragonstorm")
    void stormCountIsFixedWhenCast() {
        castEarlierThisTurn(gd, player2.getId(), new FlyingMen());
        castDragonstorm();
        castEarlierThisTurn(gd, player2.getId(), new FlyingMen());

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(1);
    }

    @Test
    @DisplayName("Storm copies and the original resolve normally with an empty library")
    void stormResolvesWithEmptyLibrary() {
        harness.setLibrary(player1, List.of());
        castEarlierThisTurn(gd, player1.getId(), new FlyingMen());
        castDragonstorm();

        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Dragonstorm");
    }

    private void castDragonstorm() {
        harness.castFromHand(player1, new Dragonstorm(), "{8}{R}");
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new DragonWhelp(), new FlyingMen()));
    }
}
