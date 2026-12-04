package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FortunateFew.class, DarksteelRelic.class, GrizzlyBears.class, Millstone.class, Forest.class})
class FortunateFewTest extends BaseCardTest {

    @Test
    @DisplayName("You choose first, then the opponent; each chooses a nonland permanent they don't control, and the"
            + " other nonland permanents are destroyed")
    void eachChoosesOneTheyDontControlAndTheRestAreDestroyed() {
        Permanent player1Bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player1Millstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent player1Forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent player2Bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent player2Relic = harness.addToBattlefieldAndReturn(player2, new DarksteelRelic());
        Permanent player2Forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        cast();

        PendingInteraction.PermanentChoice player1Choice = activeChoice();
        assertThat(player1Choice.playerId()).isEqualTo(player1.getId());
        assertThat(player1Choice.validPermanentIds()).containsExactlyInAnyOrder(player2Bear.getId(),
                player2Relic.getId());
        harness.handlePermanentChosen(player1, player2Relic.getId());

        PendingInteraction.PermanentChoice player2Choice = activeChoice();
        assertThat(player2Choice.playerId()).isEqualTo(player2.getId());
        assertThat(player2Choice.validPermanentIds()).containsExactlyInAnyOrder(player1Bear.getId(),
                player1Millstone.getId());
        harness.handlePermanentChosen(player2, player1Bear.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(player1Bear, player1Forest)
                .doesNotContain(player1Millstone);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .contains(player2Relic, player2Forest)
                .doesNotContain(player2Bear);
    }

    @Test
    @DisplayName("A player whose opponents control no nonland permanent chooses nothing, and lands are never destroyed")
    void nothingToChooseKeepsNothingOfTheirs() {
        Permanent player1Bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player1Millstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent player2Forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        cast();

        PendingInteraction.PermanentChoice player2Choice = activeChoice();
        assertThat(player2Choice.playerId()).isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, player1Millstone.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(player1Millstone)
                .doesNotContain(player1Bear);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(player2Forest);
    }

    @Test
    @DisplayName("A later player can't choose a permanent an earlier player chose")
    void laterPlayerIsNotOfferedAnEarlierChoice() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent player1Bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent player2Millstone = harness.addToBattlefieldAndReturn(player2, new Millstone());
        Permanent player3Bear = harness.addToBattlefieldAndReturn(player3, new GrizzlyBears());

        cast();

        assertThat(activeChoice().playerId()).isEqualTo(player1.getId());
        harness.handlePermanentChosen(player1, player3Bear.getId());

        // Player 2's only option, player 1's Grizzly Bears, is chosen unasked; player 3 can't choose it or their own.
        PendingInteraction.PermanentChoice player3Choice = activeChoice();
        assertThat(player3Choice.playerId()).isEqualTo(player3.getId());
        assertThat(player3Choice.validPermanentIds()).containsExactlyInAnyOrder(player2Bear.getId(),
                player2Millstone.getId());
        harness.handlePermanentChosen(player3, player2Bear.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(player1Bear);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .contains(player2Bear)
                .doesNotContain(player2Millstone);
        assertThat(gd.playerBattlefields.get(player3.getId())).contains(player3Bear);
    }

    private PendingInteraction.PermanentChoice activeChoice() {
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        return choice;
    }

    private void cast() {
        harness.setHand(player1, List.of(new FortunateFew()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
    }
}
