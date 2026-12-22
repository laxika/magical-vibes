package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.Tarfire;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdderStaffBoggart.class, Forest.class, GrizzlyBears.class, Tarfire.class})
class AdderStaffBoggartTest extends BaseCardTest {

    private Permanent castAdderStaffBoggart() {
        return castAdderStaffBoggart(true);
    }

    private Permanent castAdderStaffBoggart(boolean completeChoices) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AdderStaffBoggart(), "{1}{R}");
        harness.passBothPriorities(); // resolve creature spell (ETB clash trigger placed)
        harness.passBothPriorities(); // resolve ETB clash effect

        if (completeChoices) {
            while (gd.interaction.activeInteraction(com.github.laxika.magicalvibes.model.PendingInteraction.Scry.class) != null) {
                var choice = gd.interaction.activeInteraction(com.github.laxika.magicalvibes.model.PendingInteraction.Scry.class);
                gs.handleInteractionAnswer(gd, choice.playerId().equals(player1.getId()) ? player1 : player2,
                        new com.github.laxika.magicalvibes.service.interaction.InteractionAnswer.ScryOrder(List.of(0), List.of()));
            }
        }
        return findPermanent(player1, "Adder-Staff Boggart");
    }

    @Test
    @DisplayName("Winning the clash puts a +1/+1 counter on Adder-Staff Boggart")
    void wonClashAddsCounter() {
        // Higher mana value on top for player1 (Grizzly Bears MV 2 > Forest MV 0) → player1 wins.
        gd.playerDecks.get(player1.getId()).addFirst(new GrizzlyBears());
        gd.playerDecks.get(player2.getId()).addFirst(new Forest());

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, boggart)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, boggart)).isEqualTo(2);
    }

    @Test
    @DisplayName("Losing the clash leaves Adder-Staff Boggart without a counter")
    void lostClashAddsNoCounter() {
        // Lower mana value on top for player1 (Forest MV 0 < Grizzly Bears MV 2) → player1 loses.
        gd.playerDecks.get(player1.getId()).addFirst(new Forest());
        gd.playerDecks.get(player2.getId()).addFirst(new GrizzlyBears());

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
        assertThat(gqs.getEffectivePower(gd, boggart)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, boggart)).isEqualTo(1);
    }

    @Test
    @DisplayName("An equal mana value tie is not a win, so no counter is added")
    void tiedClashAddsNoCounter() {
        // Equal mana values (both Grizzly Bears MV 2) → no one wins the clash.
        gd.playerDecks.get(player1.getId()).addFirst(new GrizzlyBears());
        gd.playerDecks.get(player2.getId()).addFirst(new GrizzlyBears());

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Clashing players must be offered the choice to bottom their revealed cards")
    void clashOffersLibraryPlacementChoice() {
        harness.setLibrary(player1, List.of(new AdderStaffBoggart(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new AdderStaffBoggart()));

        castAdderStaffBoggart(false);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("The active player decides first and both revealed cards move only after both players decided")
    void revealedCardsMoveTogetherInApnapOrder() {
        AdderStaffBoggart ownTop = new AdderStaffBoggart();
        Forest ownNext = new Forest();
        Forest opposingTop = new Forest();
        AdderStaffBoggart opposingNext = new AdderStaffBoggart();
        harness.setLibrary(player1, List.of(ownTop, ownNext));
        harness.setLibrary(player2, List.of(opposingTop, opposingNext));

        Permanent boggart = castAdderStaffBoggart(false);

        PendingInteraction.Scry first = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(), List.of(0)));

        PendingInteraction.Scry second = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(second.playerId()).isEqualTo(player2.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownTop, ownNext);
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.ScryOrder(List.of(), List.of(0)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownNext, ownTop);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingNext, opposingTop);
        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AdderStaffBoggart.class, Forest.class, Tarfire.class})
    @DisplayName("The clash still happens if Adder-Staff Boggart dies before its ability resolves")
    void clashesAfterBoggartDies() {
        AdderStaffBoggart ownTop = new AdderStaffBoggart();
        Forest ownNext = new Forest();
        Forest opposingTop = new Forest();
        harness.setLibrary(player1, List.of(ownTop, ownNext));
        harness.setLibrary(player2, List.of(opposingTop));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AdderStaffBoggart(), "{1}{R}");
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Tarfire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Adder-Staff Boggart"));
        harness.assertInGraveyard(player1, "Adder-Staff Boggart");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(), List.of(0)));
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownNext, ownTop);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingTop);
        harness.assertNotOnBattlefield(player1, "Adder-Staff Boggart");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Revealing a land wins against an opponent who reveals no card")
    void landWinsAgainstEmptyLibrary() {
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of());

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An empty controller library cannot win a clash")
    void emptyControllerLibraryDoesNotWin() {
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(new Forest()));

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Neither player wins when both libraries are empty")
    void bothLibrariesEmptyDoesNotWin() {
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of());

        Permanent boggart = castAdderStaffBoggart();

        assertThat(boggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
