package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.b.BloodMoon;
import com.github.laxika.magicalvibes.cards.c.CalciformPools;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.r.RampantGrowth;
import com.github.laxika.magicalvibes.cards.v.Vesuva;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HydroponicsArchitect.class, Forest.class, CalciformPools.class, Vesuva.class, RampantGrowth.class,
        BloodMoon.class})
class HydroponicsArchitectTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking makes a random library land an Island that draws on entry")
    void attackPerpetuallyChangesLandAndAddsEntryDraw() {
        Card nonland = card("Nonland", CardType.CREATURE);
        Card land = card("Utility Land", CardType.LAND);
        Card draw = card("Drawn Card", CardType.CREATURE);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(nonland, land, draw));
        addCreatureReady(player1, new HydroponicsArchitect());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        assertThat(gd.playerHands.get(player1.getId())).contains(nonland).hasSize(2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.playLand(player1, 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(nonland, draw);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Attacking does nothing when the library has no land cards")
    void attackWithNoLandDoesNothing() {
        Card nonland = card("Nonland", CardType.CREATURE);
        harness.setLibrary(player1, List.of(nonland));
        addCreatureReady(player1, new HydroponicsArchitect());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonland);
    }

    @Test
    @DisplayName("Repeated attack triggers give the same land multiple entry draws")
    void repeatedAttacksAccumulateEntryDraws() {
        Card firstDraw = new HydroponicsArchitect();
        Card secondDraw = new HydroponicsArchitect();
        Card remaining = new HydroponicsArchitect();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), firstDraw, secondDraw, remaining));
        addCreatureReady(player1, new HydroponicsArchitect());
        addCreatureReady(player1, new HydroponicsArchitect());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 1));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> harness.playLand(player1, 0));
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw, secondDraw);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        Permanent land = findPermanent(player1, "Forest");
        assertThat(gqs.effectiveBasicLandTypes(gd, land))
                .containsExactlyInAnyOrder(CardSubtype.FOREST, CardSubtype.ISLAND);
        assertThat(gqs.intrinsicBasicLandManaColors(gd, land))
                .containsExactlyInAnyOrder(ManaColor.GREEN, ManaColor.BLUE);
    }

    @Test
    @DisplayName("An opponent's attack changes only that opponent's library")
    void opposingArchitectModifiesItsControllersLibrary() {
        Card unaffected = new Forest();
        Card drawn = new HydroponicsArchitect();
        Card remaining = new HydroponicsArchitect();
        harness.setLibrary(player1, List.of(unaffected));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest(), drawn, remaining));
        addCreatureReady(player2, new HydroponicsArchitect());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 1));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.playLand(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(drawn);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(remaining);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unaffected);
    }

    private Card card(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    @Test
    @DisplayName("The log tells every player a random land card changed without naming it")
    void logNamesNoLibraryCard() {
        Card land = card("Utility Land", CardType.LAND);
        harness.setLibrary(player1, List.of(land));
        addCreatureReady(player1, new HydroponicsArchitect());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Utility Land"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                "A card in " + player1.getUsername() + "'s library is chosen at random."));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                "Each affected card in " + player1.getUsername() + "'s library perpetually becomes a basic Island"
                        + " in addition to its other types."));
    }

    @Test
    @DisplayName("A copy of the changed land copies its printed supertypes, subtypes and abilities")
    void copyOfChangedLandCopiesPrintedValues() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new CalciformPools()));
        addCreatureReady(player1, new HydroponicsArchitect());
        declareAttackers(List.of(0));
        resolveAllTriggers();
        Card changedPools = gd.playerDecks.get(player1.getId()).getFirst();
        assertThat(gqs.cardHasSupertype(changedPools, CardSupertype.BASIC, gd, player1.getId())).isTrue();
        harness.setLibrary(player1, List.of());
        Permanent pools = harness.addToBattlefieldAndReturn(player1, changedPools);

        harness.setHand(player2, List.of(new Vesuva()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.playLand(player2, 0);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, pools.getId());
        resolveAllTriggers();

        Permanent copy = findPermanent(player2, "Calciform Pools");
        assertThat(gqs.hasEffectiveSupertype(gd, copy, CardSupertype.BASIC)).isFalse();
        assertThat(gqs.effectiveBasicLandTypes(gd, copy)).doesNotContain(CardSubtype.ISLAND);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gqs.hasEffectiveSupertype(gd, pools, CardSupertype.BASIC)).isTrue();
        assertThat(gqs.effectiveBasicLandTypes(gd, pools)).contains(CardSubtype.ISLAND);
    }

    @Nested
    @DisplayName("Every zone reads the changed land as a basic Island")
    class ChangedLandReaders {

        @Test
        @DisplayName("In the library Rampant Growth finds it as a basic land card")
        void librarySearchFindsItAsBasic() {
            Card changedPools = changeLibraryLand();
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");
            harness.passBothPriorities();

            PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search.params().cards()).containsExactly(changedPools);
        }

        @Test
        @DisplayName("On the battlefield Blood Moon leaves it an Island, as it is basic")
        void bloodMoonLeavesItAnIsland() {
            Card changedPools = changeLibraryLand();
            harness.setLibrary(player1, List.of());
            Permanent pools = harness.addToBattlefieldAndReturn(player1, changedPools);
            harness.addToBattlefield(player2, new BloodMoon());

            assertThat(gqs.effectiveLandTypes(gd, pools)).containsExactly(CardSubtype.ISLAND);
        }

        private Card changeLibraryLand() {
            harness.setHand(player1, List.of());
            harness.setLibrary(player1, List.of(new CalciformPools()));
            addCreatureReady(player1, new HydroponicsArchitect());
            declareAttackers(List.of(0));
            resolveAllTriggers();
            return gd.playerDecks.get(player1.getId()).getFirst();
        }
    }
}
