package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DrannithStinger;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshBarrens.class, DrannithStinger.class, Forest.class, GrizzlyBears.class})
class AshBarrensTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping Ash Barrens adds one colorless mana")
    void tapsForColorlessMana() {
        Permanent ashBarrens = harness.addToBattlefieldAndReturn(player1, new AshBarrens());
        ashBarrens.setSummoningSick(false);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(ashBarrens.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Basic landcycling searches for a basic land and discards Ash Barrens")
    void basicLandcyclingSearchesForBasicLand() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ash Barrens");
        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");
        assertThat(search.params().reveals()).isTrue();

        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic landcycling pays {1} and discards the card up front, and doesn't find a nonbasic land")
    void cyclingPaysCostsBeforeResolutionAndExcludesNonbasicLands() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new AshBarrens(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateHandAbility(player1, 0, null);

        harness.assertInGraveyard(player1, "Ash Barrens");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Ash Barrens");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Basic landcycling may find nothing even with a basic land in the library")
    void cyclingCanFailToFindWithBasicLandAvailable() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        harness.assertInGraveyard(player1, "Ash Barrens");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Basic landcycling can't be activated without mana and leaves the card in hand")
    void cyclingRequiresMana() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new Forest()));

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Ash Barrens");
        harness.assertNotInGraveyard(player1, "Ash Barrens");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Basic landcycling triggers abilities that watch for cycling a card")
    void basicLandcyclingCountsAsCycling() {
        harness.addToBattlefield(player1, new DrannithStinger());
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertNotInHand(player1, "Forest");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Forest");
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Basic landcycling resolves with an empty library")
    void cyclingWithEmptyLibrary() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ash Barrens");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Basic landcycling finds and draws nothing when the library has no basic lands")
    void cyclingWithNoBasicLandsDoesNotDraw() {
        harness.setHand(player1, List.of(new AshBarrens()));
        harness.setLibrary(player1, List.of(new AshBarrens()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        harness.assertInGraveyard(player1, "Ash Barrens");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }
}
