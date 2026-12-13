package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MabelValleyHero.class, GrizzlyBears.class})
class MabelValleyHeroTest extends BaseCardTest {

    @Test
    @DisplayName("Mabel entering puts a +1/+1 counter on a creature that entered this turn")
    void ownEntryPutsCounter() {
        harness.castFromHand(player1, new MabelValleyHero(), "{1}{R}{W}");
        harness.passBothPriorities();
        chooseTargetIfAsked(player1, findPermanent(player1, "Mabel, Valley Hero"));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Mabel, Valley Hero").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Another creature you control entering triggers it and only creatures that entered this turn are legal")
    void anotherCreatureEntryTargetsOnlyNewCreatures() {
        Permanent mabel = addCreatureReady(player1, new MabelValleyHero());
        Permanent oldBears = addCreatureReady(player2, new GrizzlyBears());

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        Permanent newBears = gd.playerBattlefields.get(player1.getId()).getLast();
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (choice != null) {
            assertThat(choice.validPermanentIds()).containsExactly(newBears.getId());
            harness.handlePermanentChosen(player1, newBears.getId());
        }
        harness.passBothPriorities();

        assertThat(newBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(mabel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(oldBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can target an opponent's creature that entered this turn")
    void canTargetOpponentsNewCreature() {
        Permanent opponentBears = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.castFromHand(player1, new MabelValleyHero(), "{1}{R}{W}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).contains(opponentBears.getId());
        harness.handlePermanentChosen(player1, opponentBears.getId());
        harness.passBothPriorities();

        assertThat(opponentBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's creature entering does not trigger it")
    void opponentCreatureEntryDoesNotTrigger() {
        addCreatureReady(player1, new MabelValleyHero());

        Permanent opponentBears = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(opponentBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void chooseTargetIfAsked(Player player, Permanent target) {
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player, target.getId());
        }
    }
}
