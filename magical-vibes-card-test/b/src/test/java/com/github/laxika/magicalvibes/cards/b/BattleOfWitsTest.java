package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BattleOfWits.class, PlatinumAngel.class})
class BattleOfWitsTest extends BaseCardTest {

    @Test
    @DisplayName("Wins the game at upkeep with exactly 200 cards in library")
    void winsWithExactlyTwoHundredCards() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Battle of Wits");

        harness.passBothPriorities(); // Resolve trigger

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
        assertThat(gameLogContains("wins the game")).isTrue();
    }

    @Test
    @DisplayName("Wins the game at upkeep with more than 200 cards in library")
    void winsWithMoreThanTwoHundredCards() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 250);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // Resolve trigger

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Does not trigger at upkeep with fewer than 200 cards in library")
    void doesNotTriggerWithOneHundredNinetyNineCards() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 199);

        advanceToUpkeep(player1);

        // Intervening-if fails: no trigger on the stack
        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Does not trigger during opponent's upkeep")
    void doesNotTriggerOnOpponentsUpkeep() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Condition re-checked on resolution — no win if library drops below 200")
    void interveningIfCheckedOnResolution() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        // Drop below 200 before the trigger resolves
        setLibrarySize(player1, 199);

        harness.passBothPriorities(); // Resolve trigger

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Wins on resolution even if Battle of Wits left the battlefield after triggering")
    void winsAfterSourceLeavesBattlefield() {
        Permanent battleOfWits = harness.addToBattlefieldAndReturn(player1, new BattleOfWits());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(battleOfWits);

        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The second player wins using their own library during their upkeep")
    void secondPlayerWinsWithTheirOwnLibrary() {
        harness.addToBattlefield(player2, new BattleOfWits());
        setLibrarySize(player1, 199);
        setLibrarySize(player2, 200);

        advanceToUpkeep(player2);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("An opponent's large library does not satisfy the controller's condition")
    void opponentsLibraryDoesNotSatisfyCondition() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 199);
        setLibrarySize(player2, 250);

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Wins if the library recovers to 200 before the trigger resolves")
    void winsWhenLibraryRecoversBeforeResolution() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        setLibrarySize(player1, 199);
        setLibrarySize(player1, 200);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Does not trigger if the library reaches 200 cards only after the upkeep has begun")
    void doesNotTriggerWhenLibraryReachesThresholdDuringUpkeep() {
        harness.addToBattlefield(player1, new BattleOfWits());
        setLibrarySize(player1, 199);

        advanceToUpkeep(player1);
        setLibrarySize(player1, 200);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @CardUsed(PlatinumAngel.class)
    @DisplayName("Does not win while an opponent controls Platinum Angel")
    void doesNotWinAgainstPlatinumAngel() {
        harness.addToBattlefield(player1, new BattleOfWits());
        harness.addToBattlefield(player2, new PlatinumAngel());
        setLibrarySize(player1, 200);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    private void setLibrarySize(Player player, int count) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            library.add(new BattleOfWits());
        }
        harness.setLibrary(player, library);
    }
}
