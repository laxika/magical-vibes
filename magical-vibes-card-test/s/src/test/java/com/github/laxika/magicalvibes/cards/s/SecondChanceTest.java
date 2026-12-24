package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SecondChance.class})
class SecondChanceTest extends BaseCardTest {

    @Test
    @DisplayName("At 5 or less life, the upkeep trigger sacrifices Second Chance and queues an extra turn")
    void lowLifeSacrificesAndQueuesExtraTurn() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 5);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Second Chance");
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("\"Sacrifice ... and take an extra turn\": the turn is taken even if Second Chance left before resolution")
    void extraTurnEvenIfNotSacrificed() {
        Permanent secondChance = harness.addToBattlefieldAndReturn(player1, new SecondChance());
        harness.setLife(player1, 5);

        advanceToUpkeep(player1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .destroyPermanentToGraveyard(gd, secondChance));
        harness.passBothPriorities();

        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    void lifeIncreaseBeforeResolutionStopsAbility() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 5);

        advanceToUpkeep(player1);
        harness.setLife(player1, 6);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Above 5 life, the upkeep trigger does nothing")
    void aboveThresholdDoesNothing() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 6);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Second Chance");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Second Chance triggers only during its controller's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 5);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Second Chance");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    void losingLifeAfterUpkeepBeginsDoesNotCreateTrigger() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 6);

        advanceToUpkeep(player1);
        assertThat(gd.stack).isEmpty();
        harness.setLife(player1, 5);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Second Chance");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    void eachCopySacrificesItselfAndGrantsAnExtraTurn() {
        harness.addToBattlefield(player1, new SecondChance());
        harness.addToBattlefield(player1, new SecondChance());
        harness.setLife(player1, 4);

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Second Chance");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId(), player1.getId());
    }

    @Test
    void usesItsControllersLifeAndGrantsThatControllerTheTurn() {
        harness.addToBattlefield(player2, new SecondChance());
        harness.setLife(player1, 20);
        harness.setLife(player2, 1);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Second Chance");
        harness.assertInGraveyard(player2, "Second Chance");
        assertThat(extraTurnPlayers(gd)).containsExactly(player2.getId());
    }
}
