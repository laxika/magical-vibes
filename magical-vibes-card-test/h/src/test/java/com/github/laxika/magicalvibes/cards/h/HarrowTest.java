package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.b.BloodstoneCameo;
import com.github.laxika.magicalvibes.cards.c.CoastalTower;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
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

@CardUsed({Harrow.class, BloodstoneCameo.class, CoastalTower.class, Forest.class, Mountain.class, Plains.class})
class HarrowTest extends BaseCardTest {

    @Test
    @DisplayName("Casting sacrifices a land as an additional cost")
    void castSacrificesLand() {
        Permanent land = castHarrow();

        assertThat(gd.stack).hasSize(1);
        harness.assertNotOnBattlefield(player1, land.getCard().getName());
        harness.assertInGraveyard(player1, "Mountain");
    }

    @Test
    @DisplayName("Resolving offers only basic lands, destination untapped battlefield")
    void offersOnlyBasicLands() {
        castHarrow();
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards())
                .allMatch(c -> c.hasType(CardType.LAND) && c.getSupertypes().contains(CardSupertype.BASIC))
                .noneMatch(c -> c.getName().equals("Coastal Tower"));
        assertThat(search.params().remainingCount()).isEqualTo(2);
        assertThat(search.params().canFailToFind()).isTrue();

        Card found = takeFirstOffered(player1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == found && !permanent.isTapped());
    }

    @Test
    @DisplayName("Both chosen basic lands enter the battlefield untapped")
    void bothChosenLandsEnterUntapped() {
        castHarrow();
        harness.passBothPriorities();

        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore + 2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().hasType(CardType.LAND))
                .noneMatch(Permanent::isTapped);
        assertThat(gd.playerDecks.get(player1.getId()))
                .noneMatch(c -> c.getName().equals("Forest") || c.getName().equals("Plains"));
        harness.assertInGraveyard(player1, "Harrow");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("May choose only one basic land")
    void mayChooseOnlyOneBasicLand() {
        castHarrow();
        harness.passBothPriorities();

        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore + 1);
        harness.assertOnBattlefield(player1, "Plains");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("With no basic lands, search puts nothing onto the battlefield")
    void noBasicLandsToFind() {
        castHarrow();
        harness.setLibrary(player1, List.of(new CoastalTower(), new BloodstoneCameo()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Harrow");
    }

    @Test
    @DisplayName("Player may fail to find")
    void canFailToFind() {
        castHarrow();
        harness.passBothPriorities();

        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Cannot cast without a land to sacrifice")
    void cannotCastWithoutLand() {
        harness.setHand(player1, List.of(new Harrow()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstantWithSacrifice(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sacrifice");
    }

    @Test
    @DisplayName("Cannot sacrifice a non-land permanent")
    void cannotSacrificeNonLand() {
        Permanent nonLandPermanent = harness.addToBattlefieldAndReturn(player1, new BloodstoneCameo());

        harness.setHand(player1, List.of(new Harrow()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstantWithSacrifice(player1, 0, null, nonLandPermanent.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Chosen lands wait until the search is complete before entering together")
    void chosenLandsEnterAfterSearchCompletes() {
        castHarrow();
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        harness.assertNotOnBattlefield(player1, "Plains");
        harness.assertNotOnBattlefield(player1, "Forest");

        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Plains");
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("A single basic land in the library enters without requiring another choice")
    void onlyOneBasicLandAvailable() {
        castHarrow();
        harness.setLibrary(player1, List.of(new Forest(), new CoastalTower()));
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Harrow");
    }

    @Test
    @DisplayName("A tapped nonbasic land can pay the sacrifice cost")
    void canSacrificeTappedNonbasicLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new CoastalTower());
        land.tap();
        harness.setHand(player1, List.of(new Harrow()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castInstantWithSacrifice(player1, 0, null, land.getId());

        harness.assertNotOnBattlefield(player1, "Coastal Tower");
        harness.assertInGraveyard(player1, "Coastal Tower");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's land cannot pay the sacrifice cost")
    void cannotSacrificeOpponentsLand() {
        harness.addToBattlefield(player1, new Mountain());
        Permanent opponentsLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new Harrow()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstantWithSacrifice(player1, 0, null, opponentsLand.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Forest");
    }

    private Permanent castHarrow() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Mountain());

        harness.setHand(player1, List.of(new Harrow()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstantWithSacrifice(player1, 0, null, land.getId());

        harness.setLibrary(player1, List.of(new Plains(), new Forest(), new CoastalTower()));
        return land;
    }
}
