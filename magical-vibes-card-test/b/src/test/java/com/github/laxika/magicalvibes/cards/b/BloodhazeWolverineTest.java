package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodhazeWolverine.class, Mountain.class})
class BloodhazeWolverineTest extends BaseCardTest {

    @Test
    @DisplayName("Drawing the second card each turn gives Bloodhaze Wolverine +1/+1 and first strike")
    void secondDrawGivesBoostAndFirstStrike() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());
        addCardsToDeck(3);

        drawCard(player1);
        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isZero();
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isFalse();

        drawCard(player1);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("The ability does not trigger again on the third card drawn that turn")
    void triggersOnlyOnSecondDraw() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());
        addCardsToDeck(3);

        drawCard(player1);
        drawCard(player1);
        resolveAllTriggers();
        drawCard(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isEqualTo(1);
    }

    @Test
    @DisplayName("The boost and first strike wear off at end of turn")
    void boostAndFirstStrikeWearOffAtEndOfTurn() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());
        addCardsToDeck(2);

        drawCard(player1);
        drawCard(player1);
        resolveAllTriggers();

        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd));

        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isZero();
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("The controller's second draw triggers during the opponent's turn")
    void triggersDuringOpponentsTurn() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());
        addCardsToDeck(2);
        gd.activePlayerId = player2.getId();

        drawCard(player1);
        drawCard(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isZero();
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isFalse();
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Opponent draws do not trigger the ability or count toward the controller's second draw")
    void drawCountsAreIndependentForEachPlayer() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());
        addCardsToDeck(2);
        harness.setLibrary(player2, java.util.List.of(new Mountain(), new Mountain()));

        drawCard(player2);
        drawCard(player2);
        drawCard(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isZero();
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isFalse();

        drawCard(player1);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Drawing before Wolverine enters still counts toward the second draw")
    void firstDrawBeforeEnteringCounts() {
        addCardsToDeck(2);
        drawCard(player1);
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());

        drawCard(player1);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Entering after the second draw does not trigger on a later draw")
    void enteringAfterSecondDrawDoesNotTrigger() {
        addCardsToDeck(3);
        drawCard(player1);
        drawCard(player1);
        Permanent wolverine = harness.addToBattlefieldAndReturn(player1, new BloodhazeWolverine());

        drawCard(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, wolverine)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wolverine)).isZero();
        assertThat(gqs.hasKeyword(gd, wolverine, Keyword.FIRST_STRIKE)).isFalse();
    }

    private void addCardsToDeck(int count) {
        harness.setLibrary(player1, IntStream.range(0, count).mapToObj(i -> new Mountain()).toList());
    }
}
