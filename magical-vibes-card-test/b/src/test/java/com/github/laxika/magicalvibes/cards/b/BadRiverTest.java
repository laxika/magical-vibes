package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.c.CrystalVein;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.Taiga;
import com.github.laxika.magicalvibes.cards.u.UndergroundSea;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BadRiver.class, CrystalVein.class, Forest.class, Island.class, Mountain.class, Swamp.class,
        Taiga.class, UndergroundSea.class})
class BadRiverTest extends BaseCardTest {

    @Test
    @DisplayName("Bad River enters the battlefield tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new BadRiver()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        Permanent river = findPermanent(player1, "Bad River");
        assertThat(river.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Search ability cannot be activated while Bad River is tapped")
    void searchRequiresUntappedSource() {
        Permanent river = harness.addToBattlefieldAndReturn(player1, new BadRiver());
        river.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(river);
    }

    @Test
    @DisplayName("Search ability sacrifices Bad River and presents only Island or Swamp cards")
    void searchPresentsOnlyIslandOrSwamp() {
        activateSearch();

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Bad River");
        harness.assertInGraveyard(player1, "Bad River");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .allMatch(c -> c.getName().equals("Island") || c.getName().equals("Swamp"))
                .anyMatch(c -> c.getName().equals("Island"))
                .anyMatch(c -> c.getName().equals("Swamp"))
                .noneMatch(c -> c.getName().equals("Forest") || c.getName().equals("Mountain"));

        Card found = takeFirstOffered(player1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == found && !permanent.isTapped());
    }

    @Test
    @DisplayName("Search resolves without a choice when the library has no Island or Swamp")
    void searchWithNoMatchingCards() {
        harness.addToBattlefield(player1, new BadRiver());
        harness.setLibrary(player1, List.of(new Forest(), new Mountain(), new CrystalVein()));
        harness.activateAbility(player1, 0, null, null);

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Bad River");
        harness.assertInGraveyard(player1, "Bad River");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Chosen land enters the battlefield untapped")
    void chosenLandEntersUntapped() {
        activateSearch();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Island") && !p.isTapped());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Player may fail to find")
    void canFailToFind() {
        activateSearch();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Bad River is sacrificed as a cost before its search resolves")
    void sacrificeIsPaidBeforeResolution() {
        activateSearch();

        harness.assertNotOnBattlefield(player1, "Bad River");
        harness.assertInGraveyard(player1, "Bad River");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);
    }

    @Test
    @DisplayName("Chosen Swamp enters untapped and only that card leaves the library")
    void canFindSwamp() {
        Swamp swamp = new Swamp();
        Island island = new Island();
        harness.addToBattlefield(player1, new BadRiver());
        harness.setLibrary(player1, List.of(swamp, island));
        harness.activateAbility(player1, 0, null, null);

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        Permanent found = findPermanent(player1, "Swamp");
        assertThat(found.getCard()).isSameAs(swamp);
        assertThat(found.isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(island);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({BadRiver.class, Taiga.class, UndergroundSea.class})
    @DisplayName("Can find a nonbasic land with the Island or Swamp type, but not one with other basic land types")
    void canFindNonbasicIslandOrSwamp() {
        Taiga taiga = new Taiga();
        UndergroundSea sea = new UndergroundSea();
        harness.addToBattlefield(player1, new BadRiver());
        harness.setLibrary(player1, List.of(taiga, sea));
        harness.activateAbility(player1, 0, null, null);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(sea);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Underground Sea").isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(taiga);
    }

    @Test
    @DisplayName("Search resolves normally with an empty library")
    void searchEmptyLibrary() {
        harness.addToBattlefield(player1, new BadRiver());
        harness.setLibrary(player1, List.of());
        harness.activateAbility(player1, 0, null, null);

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Bad River");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void activateSearch() {
        harness.addToBattlefield(player1, new BadRiver());
        setupLibrary();
        harness.activateAbility(player1, 0, null, null);
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new Island(), new Swamp(), new Forest(), new Mountain(), new CrystalVein()));
    }
}
