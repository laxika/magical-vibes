package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.m.MarneusCalgar;
import com.github.laxika.magicalvibes.cards.m.ModelOfUnity;
import com.github.laxika.magicalvibes.cards.p.PleaForPower;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TivitSellerOfSecrets.class, SwordsToPlowshares.class, PleaForPower.class, MarneusCalgar.class, ModelOfUnity.class})
class TivitSellerOfSecretsTest extends BaseCardTest {

    @Test
    void controllerMayVoteAgainAndCreatesTokensForAllVotes() {
        castTivit();

        assertThat(activeVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);

        assertThat(activeAdditionalVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);

        assertThat(activeVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, TivitSellerOfSecrets.BRIBERY);

        assertThat(activeVote().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, TivitSellerOfSecrets.EVIDENCE);

        assertThat(countPermanents(player1, "Clue")).isEqualTo(2);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    void controllerMayDeclineTheAdditionalVote() {
        castTivit();

        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        assertThat(activeAdditionalVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);

        assertThat(activeVote().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);

        assertThat(countPermanents(player1, "Clue")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    void combatDamageAlsoStartsTheCouncilDilemma() {
        Permanent tivit = addCreatureReady(player1, new TivitSellerOfSecrets());
        tivit.setAttacking(true);

        resolveCombat();

        assertThat(activeVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);

        assertThat(countPermanents(player1, "Clue")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    void noAdditionalVoteWhenTivitLeavesBeforeItsTriggerResolves() {
        Permanent tivit = harness.enterBattlefieldAndReturn(player1, new TivitSellerOfSecrets());
        harness.setHand(player1, java.util.List.of(new SwordsToPlowshares()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, tivit.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tivit);
        resolveAllTriggers();

        assertThat(activeVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        assertThat(activeVote().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);

        assertThat(countPermanents(player1, "Clue")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    void additionalVoteAppliesToAnotherCardsVote() {
        harness.addToBattlefield(player1, new TivitSellerOfSecrets());
        harness.setHand(player1, java.util.List.of(new PleaForPower()));
        harness.setLibrary(player1, java.util.List.of(
                new TivitSellerOfSecrets(), new TivitSellerOfSecrets(), new TivitSellerOfSecrets()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        harness.handleListChoice(player1, PleaForPower.TIME);
        assertThat(activeAdditionalVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactlyElementsOf(List.of(PleaForPower.TIME, PleaForPower.KNOWLEDGE));
        harness.handleListChoice(player1, PleaForPower.TIME);
        harness.handleListChoice(player2, PleaForPower.KNOWLEDGE);

        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    void additionalVoteInAnotherCardsVoteMayBeDeclined() {
        harness.addToBattlefield(player1, new TivitSellerOfSecrets());
        harness.setHand(player1, java.util.List.of(new PleaForPower()));
        harness.setLibrary(player1, java.util.List.of(
                new TivitSellerOfSecrets(), new TivitSellerOfSecrets(), new TivitSellerOfSecrets()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        harness.handleListChoice(player1, PleaForPower.TIME);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, PleaForPower.KNOWLEDGE);

        assertThat(gd.extraTurns).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    void opponentsAreNotOfferedAnAdditionalVote() {
        harness.addToBattlefield(player1, new TivitSellerOfSecrets());
        harness.setHand(player1, java.util.List.of(new PleaForPower()));
        harness.setLibrary(player1, java.util.List.of(
                new TivitSellerOfSecrets(), new TivitSellerOfSecrets(), new TivitSellerOfSecrets()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        harness.handleListChoice(player1, PleaForPower.KNOWLEDGE);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);
        harness.handleListChoice(player2, PleaForPower.TIME);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    void eachEvidenceVoteCreatesItsClueSeparately() {
        harness.addToBattlefield(player1, new MarneusCalgar());
        harness.setLibrary(player1, java.util.List.of(
                new TivitSellerOfSecrets(), new TivitSellerOfSecrets(), new TivitSellerOfSecrets()));
        castTivit();

        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);
        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        harness.handleListChoice(player2, TivitSellerOfSecrets.EVIDENCE);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Clue")).isEqualTo(3);
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    void eachBriberyVoteCreatesItsTreasureSeparately() {
        harness.addToBattlefield(player1, new MarneusCalgar());
        harness.setLibrary(player1, java.util.List.of(
                new TivitSellerOfSecrets(), new TivitSellerOfSecrets(), new TivitSellerOfSecrets()));
        castTivit();

        harness.handleListChoice(player1, TivitSellerOfSecrets.BRIBERY);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);
        harness.handleListChoice(player1, TivitSellerOfSecrets.BRIBERY);
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Clue")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    void finishingCouncilDilemmaTriggersVotingAbilities() {
        harness.addToBattlefield(player1, new ModelOfUnity());
        castTivit();

        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);
        harness.handleListChoice(player1, ChoiceContext.AdditionalVoteChoice.CONTINUE);
        harness.handleListChoice(player2, TivitSellerOfSecrets.EVIDENCE);
        resolveAllTriggers();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        choice = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void opponentsTriggerStartsWithOpponentAndGivesOpponentTheTokens() {
        Permanent tivit = harness.enterBattlefieldAndReturn(player2, new TivitSellerOfSecrets());
        resolveAllTriggers();

        assertThat(activeVote().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);
        assertThat(activeAdditionalVote().playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN);
        harness.handleListChoice(player2, TivitSellerOfSecrets.BRIBERY);
        assertThat(activeVote().playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, TivitSellerOfSecrets.EVIDENCE);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(tivit);
        assertThat(countPermanents(player2, "Clue")).isEqualTo(1);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(2);
        assertThat(countPermanents(player1, "Clue")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    private void castTivit() {
        harness.setHand(player1, java.util.List.of(new TivitSellerOfSecrets()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    private PendingInteraction.ColorChoice activeVote() {
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyElementsOf(List.of(TivitSellerOfSecrets.EVIDENCE, TivitSellerOfSecrets.BRIBERY));
        return choice;
    }

    private PendingInteraction.ColorChoice activeAdditionalVote() {
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options())
                .containsExactlyElementsOf(ChoiceContext.AdditionalVoteChoice.OPTIONS);
        return choice;
    }

    @Test
    @CardUsed({TivitSellerOfSecrets.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {3}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new TivitSellerOfSecrets());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
