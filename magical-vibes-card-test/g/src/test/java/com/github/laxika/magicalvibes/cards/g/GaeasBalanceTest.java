package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.Taiga;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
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

@CardUsed({GaeasBalance.class, Forest.class, GrizzlyBears.class, Island.class, Mountain.class,
        Plains.class, Swamp.class, Taiga.class, ObNixilisUnshackled.class, OppositionAgent.class})
class GaeasBalanceTest extends BaseCardTest {

    @Test
    @DisplayName("Casting sacrifices exactly five lands")
    void castingSacrificesFiveLands() {
        List<Card> sacrificedCards = List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest());
        List<UUID> sacrificeIds = addLandsToBattlefield(sacrificedCards);
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrderElementsOf(sacrificedCards);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Sacrifices only five lands when more than five are available")
    void sacrificesOnlyFiveSelectedLands() {
        List<Card> availableLands = List.of(new Plains(), new Island(), new Swamp(), new Mountain(),
                new Forest(), new Forest());
        List<UUID> availableLandIds = addLandsToBattlefield(availableLands);
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, availableLandIds.subList(0, 5));

        assertThat(gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard))
                .containsExactly(availableLands.get(5));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(availableLands.subList(0, 5));
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot pay the additional cost with fewer than five lands")
    void cannotCastWithoutFiveLands() {
        List<Card> sacrificeCards = List.of(new Plains(), new Island(), new Swamp(), new Mountain());
        List<UUID> sacrificeIds = addLandsToBattlefield(sacrificeCards);
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sacrifice");
    }

    @Test
    @DisplayName("Cannot pay the additional cost with a nonland permanent")
    void cannotCastBySacrificingNonlandPermanent() {
        List<Card> sacrificeCards = List.of(new Plains(), new Island(), new Swamp(), new Mountain(),
                new GrizzlyBears());
        List<UUID> sacrificeIds = addLandsToBattlefield(sacrificeCards);
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("matching");

        assertThat(gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard))
                .containsExactlyElementsOf(sacrificeCards);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Searches for a land of each basic land type and puts the lands onto the battlefield")
    void searchesForEachBasicLandType() {
        List<Card> sacrificedCards = List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest());
        List<UUID> sacrificeIds = addLandsToBattlefield(sacrificedCards);
        List<Card> searchedLands = List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest());
        Card nonland = new GrizzlyBears();
        harness.setLibrary(player1, new ArrayList<>(List.of(
                searchedLands.get(0), nonland, searchedLands.get(1), searchedLands.get(2), searchedLands.get(3),
                searchedLands.get(4))));
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();

        for (Card searchedLand : searchedLands) {
            PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search).isNotNull();
            assertThat(search.params().cards()).containsExactly(searchedLand);
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard))
                .containsExactlyInAnyOrderElementsOf(searchedLands);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonland);
    }

    @Test
    @DisplayName("Searches nonbasic lands with basic land types")
    void searchesNonbasicLandWithBasicLandType() {
        List<Card> sacrificedCards = List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest());
        List<UUID> sacrificeIds = addLandsToBattlefield(sacrificedCards);
        Card taiga = new Taiga();
        List<Card> searchedLands = List.of(new Plains(), new Island(), new Swamp(), taiga, new Forest());
        harness.setLibrary(player1, new ArrayList<>(searchedLands));
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();

        for (int i = 0; i < searchedLands.size(); i++) {
            PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search).isNotNull();
            assertThat(search.params().cards()).containsExactly(searchedLands.get(i));
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard))
                .containsExactlyInAnyOrderElementsOf(searchedLands);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("All selected lands enter together after the search finishes")
    void selectedLandsWaitUntilSearchCompletes() {
        List<UUID> sacrificeIds = addLandsToBattlefield(List.of(
                new Plains(), new Island(), new Swamp(), new Mountain(), new Forest()));
        List<Card> searchedLands = List.of(new Plains(), new Island(), new Swamp(), new Mountain(), new Forest());
        harness.setLibrary(player1, searchedLands);
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();

        for (int i = 0; i < searchedLands.size(); i++) {
            assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
            PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search).isNotNull();
            harness.handleCardChosen(player1, search.params().cards().indexOf(searchedLands.get(i)));
        }

        assertThat(gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard))
                .containsExactlyInAnyOrderElementsOf(searchedLands);
        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(p -> !p.isTapped());
    }

    @Test
    @DisplayName("Searching an empty library triggers an opponent's search ability only once")
    void searchesLibraryOnlyOnce() {
        List<UUID> sacrificeIds = addLandsToBattlefield(List.of(
                new Plains(), new Island(), new Swamp(), new Mountain(), new Forest()));
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("May fail to find a matching land even when one is present")
    void mayFailToFindAvailableLand() {
        List<UUID> sacrificeIds = addLandsToBattlefield(List.of(
                new Plains(), new Island(), new Swamp(), new Mountain(), new Forest()));
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("Under an opposing Opposition Agent the Agent's controller picks and the found lands are exiled")
    void oppositionAgentExilesFoundLands() {
        List<UUID> sacrificeIds = addLandsToBattlefield(List.of(
                new Plains(), new Island(), new Swamp(), new Mountain(), new Forest()));
        harness.addToBattlefield(player2, new OppositionAgent());
        Card plains = new Plains();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(plains, forest));
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorceryWithSacrifices(player1, 0, null, sacrificeIds);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(plains);
        assertThat(search.decidingPlayerId()).isEqualTo(player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(plains, forest);
        assertThat(ExilePlayPermissions.holder(gd, plains.getId())).isEqualTo(player2.getId());
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot sacrifice the same land more than once")
    void rejectsDuplicateSacrificeSelection() {
        List<UUID> sacrificeIds = addLandsToBattlefield(List.of(
                new Plains(), new Island(), new Swamp(), new Mountain(), new Forest()));
        harness.setHand(player1, List.of(new GaeasBalance()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifices(player1, 0, null,
                List.of(sacrificeIds.get(0), sacrificeIds.get(1), sacrificeIds.get(2),
                        sacrificeIds.get(3), sacrificeIds.get(3))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(5);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    private List<UUID> addLandsToBattlefield(List<Card> lands) {
        List<UUID> ids = new ArrayList<>();
        for (Card land : lands) {
            ids.add(harness.addToBattlefieldAndReturn(player1, land).getId());
        }
        return ids;
    }
}
