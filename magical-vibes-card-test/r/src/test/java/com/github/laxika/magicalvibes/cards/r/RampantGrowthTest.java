package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AdarkarWastes;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RampantGrowth.class, Plains.class, Forest.class, Island.class, AdarkarWastes.class})
class RampantGrowthTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Rampant Growth puts it on the stack")
    void castingPutsItOnStack() {
        harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Resolving Rampant Growth presents only basic lands and destination is battlefield tapped")
    void resolvingPresentsBasicLandsToBattlefieldTapped() {
        setupAndCast();
        List<Card> basicLands = setupLibrary();

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactlyInAnyOrderElementsOf(basicLands);

        Card found = takeFirstOffered(player1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == found && permanent.isTapped());
    }

    @Test
    @DisplayName("Chosen basic land enters battlefield tapped")
    void chosenBasicLandEntersTapped() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        Card chosenCard = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().getFirst();
        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore + 1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(chosenCard.getId()) && p.isTapped());
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(chosenCard);
        assertThat(gameLogContains("shuffles their library.")).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Player can fail to find with Rampant Growth")
    void canFailToFind() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();
        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore);
        assertThat(gameLogContains("shuffles their library.")).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Resolving with no basic lands does not prompt for library choice")
    void noBasicLandsNoPrompt() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new AdarkarWastes(), new RampantGrowth()));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gameLogContains("finds no basic land cards")).isTrue();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Resolving with empty library does not prompt for library choice")
    void emptyLibraryNoPrompt() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gameLogContains("it is empty")).isTrue();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Rampant Growth searches only its controller's library and puts exactly one land under their control")
    void searchesOnlyControllersLibrary() {
        Card forest = new Forest();
        Card plains = new Plains();
        Card opposingIsland = new Island();
        harness.setLibrary(player1, List.of(forest, plains));
        harness.setLibrary(player2, List.of(opposingIsland));
        int controllerBattlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        int opponentBattlefieldBefore = gd.playerBattlefields.get(player2.getId()).size();
        setupAndCast();

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(forest, plains);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(controllerBattlefieldBefore + 1)
                .anyMatch(p -> p.getCard().getId().equals(forest.getId()) && p.isTapped());
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(opponentBattlefieldBefore);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(plains);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingIsland);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Rampant Growth");
    }

    @Test
    @DisplayName("Rampant Growth puts a land onto the battlefield after the normal land play is used")
    void putsLandOntoBattlefieldAfterLandPlay() {
        harness.setHand(player1, List.of(new Plains()));
        harness.playLand(player1, 0);
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        setupAndCast();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2)
                .anyMatch(p -> p.getCard().getId().equals(forest.getId()) && p.isTapped());
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Rampant Growth");
    }

    private void setupAndCast() {
        harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");
    }

    private List<Card> setupLibrary() {
        Card plains = new Plains();
        Card forest = new Forest();
        Card island = new Island();
        harness.setLibrary(player1, List.of(plains, forest, island, new AdarkarWastes(), new RampantGrowth()));
        return List.of(plains, forest, island);
    }
}
