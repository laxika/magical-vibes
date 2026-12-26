package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, HagOfCeaselessTorment.class})
class HagOfCeaselessTormentTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent with nothing to sacrifice or discard loses 3 life")
    void opponentWithNothingToSacrificeOrDiscardLosesLife() {
        addCreatureReady(player1, new HagOfCeaselessTorment());
        harness.setHand(player2, List.of());

        advanceToUpkeep(player1);
        resolveAllTriggers();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Each opponent chooses between a nonland permanent, a card and 3 life, then all of it happens (CR 101.4)")
    void everyOpponentChoosesFirst() {
        com.github.laxika.magicalvibes.model.Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player3, 20);
        addCreatureReady(player1, new HagOfCeaselessTorment());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setHand(player3, List.of());

        advanceToUpkeep(player1);
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
        assertThat(harness.optionLabels(player2))
                .containsExactly("Sacrifice a nonland permanent", "Discard a card", "Lose 3 life");
        harness.handleListChoice(player2, "Sacrifice a nonland permanent");

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 20);
        harness.assertLife(player3, 17);
    }
}
