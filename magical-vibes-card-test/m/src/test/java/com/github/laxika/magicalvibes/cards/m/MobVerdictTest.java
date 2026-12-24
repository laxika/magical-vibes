package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.w.WarElemental;
import com.github.laxika.magicalvibes.cards.u.UrzasArmor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TheValeyard;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MobVerdict.class, Forest.class, GrizzlyBears.class, TheValeyard.class, UrzasArmor.class, WarElemental.class})
class MobVerdictTest extends BaseCardTest {

    @Test
    void damagesEachOpponentVoteRecipientAndDrawsForVotesReceived() {
        Forest draw = new Forest();
        harness.setLibrary(player1, List.of(draw));
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(card -> card.getId())
                .contains(creature.getCard().getId());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(draw);
    }

    @Test
    void damagesAllOpposingCreaturesButLeavesControllersCreaturesAndNoncreaturesUnharmed() {
        Forest draw = new Forest();
        harness.setLibrary(player1, List.of(draw));
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownCreature);
        assertThat(ownCreature.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(land);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .containsExactlyInAnyOrder(firstCreature.getCard(), secondCreature.getCard());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(draw);
    }

    @Test
    void additionalVoteFromTheValeyardIncreasesDamageToTheOnlyOpponent() {
        harness.addToBattlefield(player1, new TheValeyard());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();

        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
    }

    @Test
    void declinedAdditionalVoteFromTheValeyardKeepsOneVote() {
        harness.addToBattlefield(player1, new TheValeyard());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();

        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Each player's only other player is voted for unasked, and the secret votes are revealed together")
    void onlyCandidateIsVotedForUnaskedAndVotesAreRevealedTogether() {
        harness.setLibrary(player1, List.of(new Forest()));

        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gameLogContains("The votes for Mob Verdict are revealed: " + player1.getUsername() + " votes for "
                + player2.getUsername() + ", " + player2.getUsername() + " votes for " + player1.getUsername()
                + ".")).isTrue();
    }

    @Test
    @DisplayName("The damage for several votes one opponent received is dealt at once, as one event of 2 for each vote")
    void damageForSeveralVotesIsOneEvent() {
        // Our reading: one instruction's "for each" is processed at once (CR 608.2f). No ruling of the card settles it.
        harness.addToBattlefield(player1, new TheValeyard());
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        harness.addToBattlefield(player2, new UrzasArmor());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.castFromHand(player1, new MobVerdict(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);

        harness.assertLife(player2, 17);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }
}
