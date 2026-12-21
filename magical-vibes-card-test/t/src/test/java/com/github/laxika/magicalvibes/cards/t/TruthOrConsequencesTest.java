package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.ModelOfUnity;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TruthOrConsequences.class, Forest.class, ModelOfUnity.class, TheValeyard.class})
class TruthOrConsequencesTest extends BaseCardTest {

    @Test
    @DisplayName("Truth votes draw one card per truth vote")
    void truthVotesDrawCards() {
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second));

        cast();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, TruthOrConsequences.TRUTH);
        harness.handleListChoice(player2, TruthOrConsequences.TRUTH);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Consequences votes deal three damage per consequences vote to a random opponent")
    void consequencesVotesDealDamage() {
        cast();

        harness.handleListChoice(player1, TruthOrConsequences.CONSEQUENCES);
        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Mixed votes draw for truth and deal damage for consequences")
    void mixedVotesApplyBothResults() {
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));

        cast();

        harness.handleListChoice(player1, TruthOrConsequences.TRUTH);
        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Votes stay secret and do nothing until every player has voted, then are revealed together")
    void votesStaySecretAndHaveNoEffectUntilEveryoneHasVoted() {
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));

        cast();
        harness.handleListChoice(player1, TruthOrConsequences.TRUTH);

        assertThat(gameLogContains("votes for Truth")).isFalse();
        assertThat(gameLogContains("votes for Consequences")).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        assertThat(gameLogContains("votes for Truth")).isTrue();
        assertThat(gameLogContains("votes for Consequences")).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Finishing the secret vote triggers Model of Unity for the voters who matched")
    void finishingSecretVotingTriggersModelOfUnityForMatchingVoters() {
        harness.enterBattlefieldAndReturn(player1, new ModelOfUnity());

        cast();
        harness.handleListChoice(player1, TruthOrConsequences.CONSEQUENCES);
        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        harness.assertLife(player2, 14);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The Valeyard's controller may cast an additional secret vote")
    void valeyardControllerMayCastAnAdditionalSecretVote() {
        harness.addToBattlefield(player1, new TheValeyard());
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));

        cast();
        harness.handleListChoice(player1, TruthOrConsequences.TRUTH);
        PendingInteraction.ColorChoice offer = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(offer).isNotNull();
        assertThat(offer.playerId()).isEqualTo(player1.getId());
        assertThat(offer.options()).containsExactlyElementsOf(ChoiceContext.AdditionalVoteChoice.OPTIONS);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, TruthOrConsequences.CONSEQUENCES);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("The Valeyard's controller may decline the additional secret vote")
    void valeyardControllerMayDeclineTheAdditionalSecretVote() {
        harness.addToBattlefield(player1, new TheValeyard());

        cast();
        harness.handleListChoice(player1, TruthOrConsequences.CONSEQUENCES);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, TruthOrConsequences.CONSEQUENCES);
        resolveAllTriggers();

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("A vote for no offered option is refused before any additional vote is offered")
    void unofferedVoteIsRefusedBeforeTheAdditionalVoteOffer() {
        harness.addToBattlefield(player1, new TheValeyard());

        cast();
        PendingInteraction.ColorChoice vote = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);

        assertThatThrownBy(() -> harness.handleListChoice(player1, "Mercy"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(gd.interaction.activeInteraction()).isSameAs(vote);
    }

    private void cast() {
        harness.castFromHand(player1, new TruthOrConsequences(), "{2}{U}{R}");
        harness.passBothPriorities();
    }
}
