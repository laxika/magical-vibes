package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.c.CourierHawk;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({StinkweedImp.class, CourierHawk.class, Forest.class, SnappingDrake.class, ThoughtReflection.class})
class StinkweedImpTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage to a creature destroys that creature")
    void combatDamageToCreatureDestroysIt() {
        Permanent imp = addCreatureReady(player1, new StinkweedImp());
        imp.setAttacking(true);
        addCreatureReady(player2, new CourierHawk());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        resolveCombat();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Courier Hawk");
        harness.assertInGraveyard(player2, "Courier Hawk");
    }

    @Test
    @DisplayName("Combat damage to a player does not destroy a creature")
    void combatDamageToPlayerDoesNotTrigger() {
        Permanent imp = addCreatureReady(player1, new StinkweedImp());
        imp.setAttacking(true);
        addCreatureReady(player2, new CourierHawk());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        assertThat(findPermanent(player2, "Courier Hawk")).isNotNull();
    }

    @Test
    @DisplayName("May dredge Stinkweed Imp instead of drawing")
    void dredgesInsteadOfDrawing() {
        StinkweedImp imp = new StinkweedImp();
        List<Card> milled = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest());
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, milled);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(imp);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(milled);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Can decline dredge and draw normally")
    void declinesDredge() {
        StinkweedImp imp = new StinkweedImp();
        Card topCard = new Forest();
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(topCard, new Forest(), new Forest(), new Forest(), new Forest()));

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(imp);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot dredge when the library has fewer than five cards")
    void cannotDredgeWithTooFewLibraryCards() {
        StinkweedImp imp = new StinkweedImp();
        Card topCard = new Forest();
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(topCard, new Forest(), new Forest(), new Forest()));

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(imp);
    }

    @Test
    @DisplayName("Returns the selected Stinkweed Imp when multiple dredgers are in the graveyard")
    void choosesSelectedDredger() {
        StinkweedImp firstImp = new StinkweedImp();
        StinkweedImp selectedImp = new StinkweedImp();
        List<Card> milled = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(firstImp, selectedImp));
        harness.setLibrary(player1, milled);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(selectedImp);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(
                List.of(firstImp, milled.get(0), milled.get(1), milled.get(2), milled.get(3), milled.get(4)));
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    private void resolveDraw() {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
    }

    @Test
    @DisplayName("Blocking Imp destroys the attacker it damages")
    void blockingImpDestroysAttacker() {
        Permanent attacker = addCreatureReady(player1, new CourierHawk());
        attacker.setAttacking(true);
        addCreatureReady(player2, new StinkweedImp());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Courier Hawk");
        harness.assertInGraveyard(player1, "Courier Hawk");
        harness.assertOnBattlefield(player2, "Stinkweed Imp");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Imp's destruction trigger survives its death in the same combat")
    void destroysDamagedCreatureAfterImpDies() {
        Permanent imp = addCreatureReady(player1, new StinkweedImp());
        imp.setAttacking(true);
        addCreatureReady(player2, new SnappingDrake());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Stinkweed Imp");
        harness.assertInGraveyard(player1, "Stinkweed Imp");
        harness.assertNotOnBattlefield(player2, "Snapping Drake");
        harness.assertInGraveyard(player2, "Snapping Drake");
    }

    @Test
    @DisplayName("Dredge mills only five cards and leaves the next card in the library")
    void dredgeLeavesRemainingLibraryCards() {
        StinkweedImp imp = new StinkweedImp();
        List<Card> milled = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest());
        Card remaining = new Forest();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(milled.get(0), milled.get(1), milled.get(2),
                milled.get(3), milled.get(4), remaining));

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(imp);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(milled);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("With a draw doubler, doubling first offers dredge for each of the two draws")
    void doublerAppliedFirstOffersDredgeForEachDraw() {
        StinkweedImp imp = new StinkweedImp();
        Card lastCard = new CourierHawk();
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(),
                lastCard));

        resolveDraw();
        harness.handleListChoice(player1, "Thought Reflection");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(imp, lastCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("With a draw doubler, declining dredge for both doubled draws draws two cards")
    void decliningDredgeForBothDoubledDraws() {
        StinkweedImp imp = new StinkweedImp();
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest()));

        resolveDraw();
        harness.handleListChoice(player1, "Thought Reflection");
        harness.handleGraveyardCardChosen(player1, -1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).doesNotContain(imp);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(imp);
    }

    @Test
    @DisplayName("With a draw doubler, dredging first leaves no draw to double")
    void dredgeAppliedFirstLeavesNothingToDouble() {
        StinkweedImp imp = new StinkweedImp();
        Card lastCard = new CourierHawk();
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(),
                lastCard));

        resolveDraw();
        harness.handleListChoice(player1, "Dredge 5 \u2014 Stinkweed Imp");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(imp);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(lastCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }
}
