package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
import com.github.laxika.magicalvibes.cards.d.DrudgeReavers;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;

@CardUsed({PrematureBurial.class, AshcoatBear.class, DrudgeReavers.class, Island.class})
class PrematureBurialTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a nonblack creature that entered this turn")
    void destroysCreatureThatEnteredThisTurn() {
        Card creature = new AshcoatBear();
        addCreatureEnteredThisTurn(creature);

        castPrematureBurial(creature);

        harness.assertNotOnBattlefield(player2, "Ashcoat Bear");
    }

    @Test
    @DisplayName("Destroys a nonblack creature that entered the preceding turn")
    void destroysCreatureThatEnteredThePrecedingTurn() {
        Card creature = new AshcoatBear();
        endATurnOfEachPlayer();
        harness.addToBattlefield(player2, creature);
        LastTurnFixtures.entered(gd, player2.getId(), creature);

        castPrematureBurial(creature);

        harness.assertNotOnBattlefield(player2, "Ashcoat Bear");
    }

    @Test
    @DisplayName("Cannot target a black creature")
    void cannotTargetBlackCreature() {
        Card creature = new DrudgeReavers();
        addCreatureEnteredThisTurn(creature);

        assertThatThrownBy(() -> castPrematureBurial(creature))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nonblack creature");
    }

    @Test
    @DisplayName("Cannot target a creature that entered before the previous turn")
    void cannotTargetOlderCreature() {
        Card creature = new AshcoatBear();
        endATurnOfEachPlayer();
        harness.addToBattlefield(player2, creature);

        assertThatThrownBy(() -> castPrematureBurial(creature))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("entered since your last turn ended");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Card land = new Island();
        harness.addToBattlefield(player2, land);
        enteredEarlierThisTurn(gd, player2.getId(), new ArrayList<>(List.of(land)));

        assertThatThrownBy(() -> castPrematureBurial(land))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nonblack creature");

        harness.assertOnBattlefield(player2, "Island");
    }

    @Test
    @DisplayName("Cannot target a creature before your first turn ends")
    void cannotTargetCreatureBeforeYourFirstTurnEnds() {
        Card creature = new AshcoatBear();
        harness.addToBattlefield(player2, creature);
        enteredEarlierThisTurn(gd, player2.getId(), creature);

        assertThatThrownBy(() -> castPrematureBurial(creature))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("entered since your last turn ended");
    }

    @Test
    @DisplayName("Cannot target a creature from your previous turn during an extra turn")
    void cannotTargetCreatureFromOwnPreviousTurnDuringExtraTurn() {
        prepareTurnProgression();
        harness.castFromHand(player2, new AshcoatBear(), "{1}{G}");
        harness.passBothPriorities();
        UUID creatureId = harness.getPermanentId(player2, "Ashcoat Bear");

        gd.addExtraTurn(player1.getId());
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new PrematureBurial()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creatureId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("entered since your last turn ended");
        harness.assertOnBattlefield(player2, "Ashcoat Bear");
    }

    @Test
    @DisplayName("Can target a creature from the opponent's first of two consecutive turns")
    void destroysCreatureFromOpponentTurnBeforeTheirExtraTurn() {
        prepareTurnProgression();
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new AshcoatBear(), "{1}{G}");
        harness.passBothPriorities();
        UUID creatureId = harness.getPermanentId(player2, "Ashcoat Bear");

        gd.addExtraTurn(player2.getId());
        harness.passUntilWithNoAttackers(player2, TurnStep.END_STEP);
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new PrematureBurial()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, creatureId);

        harness.assertNotOnBattlefield(player2, "Ashcoat Bear");
        harness.assertInGraveyard(player2, "Ashcoat Bear");
    }

    @Test
    @DisplayName("Can destroy your own creature that entered this turn")
    void destroysOwnCreatureThatEnteredThisTurn() {
        endATurnOfEachPlayer();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AshcoatBear(), "{1}{G}");
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new PrematureBurial()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, harness.getPermanentId(player1, "Ashcoat Bear"));

        harness.assertNotOnBattlefield(player1, "Ashcoat Bear");
        harness.assertInGraveyard(player1, "Ashcoat Bear");
    }

    private void endATurnOfEachPlayer() {
        LastTurnFixtures.turnOf(gd, player1.getId());
        LastTurnFixtures.turnOf(gd, player2.getId());
    }

    private void prepareTurnProgression() {
        endATurnOfEachPlayer();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island(), new Island()));
        harness.setLibrary(player2, List.of(new Island(), new Island(), new Island(), new Island()));
    }

    private void addCreatureEnteredThisTurn(Card creature) {
        endATurnOfEachPlayer();
        harness.addToBattlefield(player2, creature);
        enteredEarlierThisTurn(gd, player2.getId(), creature);
    }

    private void castPrematureBurial(Card creature) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new PrematureBurial()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, harness.getPermanentId(player2, creature.getName()));
    }
}
