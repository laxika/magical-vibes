package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HelmOfAwakening;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AsylumVisitor.class, GrizzlyBears.class, HelmOfAwakening.class, RavensCrime.class})
class AsylumVisitorTest extends BaseCardTest {

    /** Force player1 to discard Asylum Visitor via Raven's Crime from player2. */
    private AsylumVisitor discardVisitorViaRavensCrime() {
        AsylumVisitor visitor = new AsylumVisitor();
        harness.setHand(player1, List.of(visitor));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        // player1 chooses the only card in hand to discard
        harness.handleCardChosen(player1, 0);
        return visitor;
    }

    @Test
    @DisplayName("Your upkeep with empty hand: draw a card and lose 1 life")
    void ownUpkeepEmptyHandDrawsAndLosesLife() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Your upkeep with cards in hand does nothing")
    void ownUpkeepWithCardsDoesNothing() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Opponent's upkeep with empty hand: you draw and lose 1 life")
    void opponentUpkeepEmptyHandControllerDrawsAndLoses() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player2, List.of());
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setLibrary(player1, List.of(drawn));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int handBefore = gd.playerHands.get(player1.getId()).size();
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(drawn.getId()));
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore);
    }

    @Test
    @DisplayName("Opponent's upkeep with cards in hand does nothing")
    void opponentUpkeepWithCardsDoesNothing() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Intervening-if fails if active player gains a card before resolution")
    void interveningIfCheckedAtResolution() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player2);
        gd.playerHands.get(player2.getId()).add(new GrizzlyBears());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Discarding Asylum Visitor exiles it and offers madness cast")
    void discardTriggersMadness() {
        AsylumVisitor visitor = discardVisitorViaRavensCrime();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(visitor.getId()));
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getDescription()).contains("madness");

        harness.passBothPriorities(); // resolve madness trigger → cast prompt
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Declining madness cast puts the card into the graveyard")
    void decliningMadnessGoesToGraveyard() {
        AsylumVisitor visitor = discardVisitorViaRavensCrime();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(visitor.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(visitor.getId()));
    }

    @Test
    @DisplayName("Accepting madness cast pays {1}{B} and puts the creature on the battlefield")
    void acceptingMadnessCastsCreature() {
        AsylumVisitor visitor = discardVisitorViaRavensCrime();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities(); // resolve creature spell

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(visitor.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A madness cast under Helm of Awakening costs {1} less")
    void madnessCastAppliesCostReduction() {
        harness.addToBattlefield(player2, new HelmOfAwakening());
        AsylumVisitor visitor = discardVisitorViaRavensCrime();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(visitor.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Multiple Visitors on your upkeep only draw once while the drawn card stays in hand")
    void multipleVisitorsOnOwnUpkeepOnlyDrawOnce() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new AsylumVisitor(), new AsylumVisitor()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Multiple Visitors on an empty-handed opponent's upkeep each draw and lose life")
    void multipleVisitorsOnOpponentUpkeepEachDraw() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new AsylumVisitor(), new AsylumVisitor()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore);
    }

    @Test
    @DisplayName("When both players control a Visitor, the nonactive player's ability resolves first and both draw")
    void nonactivePlayersVisitorResolvesFirst() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.addToBattlefield(player2, new AsylumVisitor());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new AsylumVisitor()));
        harness.setLibrary(player2, List.of(new AsylumVisitor()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore - 1);
    }

    @Test
    @DisplayName("An upkeep that begins with a card in hand never triggers even if the hand empties later")
    void emptyingHandAfterUpkeepBeginsDoesNotTrigger() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of(new AsylumVisitor()));
        harness.setLibrary(player1, List.of(new AsylumVisitor()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        assertThat(gd.stack).isEmpty();
        harness.setHand(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Gaining a card before your own upkeep trigger resolves prevents both effects")
    void gainingCardOnOwnUpkeepPreventsDrawAndLifeLoss() {
        harness.addToBattlefield(player1, new AsylumVisitor());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new AsylumVisitor()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        AsylumVisitor gained = new AsylumVisitor();
        harness.setHand(player1, List.of(gained));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(gained);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }
}
