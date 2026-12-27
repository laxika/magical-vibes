package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.ThrivingGrove;
import com.github.laxika.magicalvibes.cards.t.TravelPreparations;
import com.github.laxika.magicalvibes.cards.g.GolgariBrownscale;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CultivatorColossus.class, ThrivingGrove.class, Forest.class, Plains.class, TravelPreparations.class, GolgariBrownscale.class})
class CultivatorColossusTest extends BaseCardTest {

    @Test
    @DisplayName("P/T equals number of lands you control")
    void ptEqualsControlledLands() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new Forest());

        Permanent colossus = harness.addToBattlefieldAndReturn(player1, new CultivatorColossus());

        assertThat(gqs.getEffectivePower(gd, colossus)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, colossus)).isEqualTo(3);
    }

    @Test
    @DisplayName("ETB puts a chosen land tapped, draws, and re-offers until declined")
    void etbPutsLandDrawsAndRepeatsUntilDeclined() {
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new TravelPreparations(), new TravelPreparations(),
                new TravelPreparations(), new TravelPreparations(), new TravelPreparations()));
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest(), new Plains()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);

        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Forest") && p.isTapped());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);

        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .count()).isEqualTo(2);
        harness.assertInHand(player1, "Plains");
    }

    @Test
    @DisplayName("Declining the first land put draws nothing")
    void decliningFirstPutDrawsNothing() {
        harness.addToBattlefield(player1, new Forest());
        int libraryBefore = gd.playerDecks.get(player1.getId()).size();
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().getName().equals("Forest"))
                .hasSize(1);
        harness.assertInHand(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(libraryBefore);
    }

    @Test
    @DisplayName("Putting all lands from hand draws that many times and ends when none remain")
    void puttingAllLandsDrawsAndEnds() {
        harness.addToBattlefield(player1, new Forest());
        gd.playerDecks.get(player1.getId()).clear();
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest(), new Plains()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.handleCardChosen(player1, 0); // Forest; draw from empty library
        harness.handleCardChosen(player1, 0); // Plains; no lands left → process ends

        List<Permanent> lands = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .toList();
        assertThat(lands).hasSize(3);
        assertThat(lands.stream().filter(Permanent::isTapped).count()).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A land that asks something as it enters is drawn for and the process repeats after it")
    void repeatsAfterALandThatAsksAsItEnters() {
        Plains drawn = new Plains();
        harness.setLibrary(player1, List.of(drawn, new Forest()));
        harness.setHand(player1, List.of(new CultivatorColossus(), new ThrivingGrove()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "BLUE");

        assertThat(findPermanent(player1, "Thriving Grove").isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        harness.handleCardChosen(player1, gd.playerHands.get(player1.getId()).indexOf(drawn));
        harness.assertOnBattlefield(player1, "Plains");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("P/T grows as lands are put onto the battlefield")
    void ptGrowsAsLandsEnter() {
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new TravelPreparations(), new TravelPreparations(), new TravelPreparations()));
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent colossus = findPermanent(player1, "Cultivator Colossus");
        assertThat(gqs.getEffectivePower(gd, colossus)).isEqualTo(1);

        harness.handleCardChosen(player1, 0); // only land — process ends after draw (no lands left)

        assertThat(gqs.getEffectivePower(gd, colossus)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, colossus)).isEqualTo(2);
    }

    @Test
    @DisplayName("A land drawn by the ability can be put onto the battlefield in the next iteration")
    void canPutNewlyDrawnLand() {
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new Plains(), new TravelPreparations()));
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        harness.assertInHand(player1, "Plains");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().hasType(CardType.LAND)).hasSize(3);
        assertThat(findPermanent(player1, "Plains").isTapped()).isTrue();
        harness.assertInHand(player1, "Travel Preparations");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({GolgariBrownscale.class})
    @DisplayName("The draw replacement choice is completed before the next land is chosen")
    void dredgeChoicePrecedesNextLandChoice() {
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new TravelPreparations(), new TravelPreparations(), new TravelPreparations()));
        harness.setGraveyard(player1, List.of(new GolgariBrownscale()));
        harness.setHand(player1, List.of(new CultivatorColossus(), new Forest(), new Plains()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.assertInHand(player1, "Golgari Brownscale");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);
        harness.handleCardChosen(player1, -1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
