package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.ObstinateBaloth;
import com.github.laxika.magicalvibes.cards.b.BogRats;
import com.github.laxika.magicalvibes.cards.d.DarkSphere;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.m.MazeOfIth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ObstinateBaloth.class, Amnesia.class, BogRats.class, DarkSphere.class, MazeOfIth.class,
        LibraryOfLeng.class})
class AmnesiaTest extends BaseCardTest {

    @Test
    @DisplayName("A discard replacement applies to the cards the spell discards")
    void discardReplacementApplies() {
        harness.setHand(player2, List.of(new ObstinateBaloth()));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertOnBattlefield(player2, "Obstinate Baloth");
        harness.assertNotInGraveyard(player2, "Obstinate Baloth");
    }

    @Test
    @DisplayName("Library of Leng's controller decides for each discarded card whether it goes on top of the library")
    void libraryOfLengIsChosenPerCard() {
        BogRats rats = new BogRats();
        DarkSphere sphere = new DarkSphere();
        MazeOfIth maze = new MazeOfIth();
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setLibrary(player2, List.of(new MazeOfIth()));
        harness.setHand(player2, List.of(maze, rats, sphere));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId()).getFirst()).isSameAs(rats);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(sphere);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(maze);
    }

    @Test
    @DisplayName("A player putting several discarded cards on top with Library of Leng chooses their order")
    void libraryOfLengCardsAreOrderedByTheirOwner() {
        BogRats rats = new BogRats();
        DarkSphere sphere = new DarkSphere();
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setLibrary(player2, List.of(new MazeOfIth()));
        harness.setHand(player2, List.of(rats, sphere));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.playerId()).isEqualTo(player2.getId());
        assertThat(reorder.cards()).containsExactlyInAnyOrder(rats, sphere);
    }

    @Test
    @DisplayName("Reveals the target player's hand and discards all nonland cards")
    void discardsAllNonlandCards() {
        harness.setHand(player2, List.of(new MazeOfIth(), new BogRats(), new DarkSphere()));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertInGraveyard(player2, "Bog Rats");
        harness.assertInGraveyard(player2, "Dark Sphere");
        assertThat(gd.playerHands.get(player2.getId()))
                .singleElement()
                .matches(card -> card.getName().equals("Maze of Ith"));
        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("reveals their hand"));
    }

    @Test
    @DisplayName("Leaves lands in the target player's hand")
    void leavesLandsInHand() {
        harness.setHand(player2, List.of(new MazeOfIth(), new MazeOfIth()));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can target itself and discard its own nonland cards")
    void canTargetItself() {
        harness.setHand(player1, List.of(new MazeOfIth(), new DarkSphere(), new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 2, player1.getId());

        harness.assertInGraveyard(player1, "Dark Sphere");
        harness.assertInHand(player1, "Maze of Ith");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Discards the entire hand when every card is a nonland")
    void discardsEntireNonlandHand() {
        harness.setHand(player2, List.of(new BogRats(), new BogRats(), new DarkSphere()));
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Bog Rats", "Bog Rats", "Dark Sphere");
        harness.assertInGraveyard(player1, "Amnesia");
    }

    @Test
    @DisplayName("Resolves normally when the target player's hand is empty")
    void resolvesWithEmptyHand() {
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new Amnesia()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Amnesia");
        assertThat(gd.stack).isEmpty();
    }
}
