package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.ContagionClasp;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BanditsTalent.class, Forest.class, GrizzlyBears.class, ContagionClasp.class})
class BanditsTalentTest extends BaseCardTest {

    @Test
    @DisplayName("Each opponent may discard a nonland card instead of two cards when it enters")
    void entersOffersNonlandAlternative() {
        Card nonland = new GrizzlyBears();
        harness.setHand(player1, List.of(new BanditsTalent()));
        harness.setHand(player2, List.of(nonland, new Forest()));
        castTalent();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.DiscardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(nonland);
    }

    @Test
    @DisplayName("An opponent without a nonland card discards two cards when it enters")
    void entersForcesTwoCardDiscardWithoutNonland() {
        harness.setHand(player1, List.of(new BanditsTalent()));
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        castTalent();

        PendingInteraction.DiscardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.remainingCount()).isEqualTo(2);
        // The chosen cards stay in hand until every opponent has chosen (CR 101.4).
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 1);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("At level 2, an opponent with one or fewer cards in hand loses 2 life on their upkeep")
    void levelTwoPunishesSmallOpponentHand() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        harness.setHand(player2, List.of(new Forest()));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("At level 3, draws one additional card for the opponent with one card in hand")
    void levelThreeDrawsForSmallOpponentHands() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        levelUp(talent, 1, 3);
        drawWithOpponentHand(List.of(new Forest()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("At level 1, an opponent with an empty hand loses no life on their upkeep")
    void levelOneDoesNotPunishSmallOpponentHand() {
        harness.addToBattlefield(player1, new BanditsTalent());
        harness.setHand(player2, List.of());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("At level 2, an opponent with two cards in hand loses no life on their upkeep")
    void levelTwoDoesNotPunishOpponentWithTwoCards() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("The level 2 ability does nothing if the opponent has two cards in hand as it resolves")
    void upkeepRechecksOpponentHandOnResolution() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        harness.setHand(player2, List.of(new Forest()));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("An opponent may decline the nonland discard and discard two cards")
    void opponentCanDeclineNonlandAlternativeAndDiscardTwo() {
        harness.setHand(player1, List.of(new BanditsTalent()));
        harness.setHand(player2, List.of(new BanditsTalent(), new Forest(), new Forest()));
        castTalent();

        harness.handleMayAbilityChosen(player2, false);
        harness.handleCardChosen(player2, 1);
        harness.handleCardChosen(player2, 2);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An opponent whose only card is a land discards it")
    void opponentWithOnlyOneLandDiscardsIt() {
        harness.setHand(player1, List.of(new BanditsTalent()));
        harness.setHand(player2, List.of(new Forest()));
        castTalent();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player2, 0);
        }

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An opponent with an empty hand is asked nothing when it enters")
    void emptyOpponentHandDoesNotRequireDiscardChoice() {
        harness.setHand(player1, List.of(new BanditsTalent()));
        harness.setHand(player2, List.of());
        castTalent();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("At level 2, its controller draws no additional card")
    void levelTwoDoesNotDrawAdditionalCard() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        drawWithOpponentHand(List.of());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("At level 3, draws one additional card for an opponent with an empty hand")
    void levelThreeDrawsAdditionalCardForEmptyOpponentHand() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        levelUp(talent, 1, 3);
        drawWithOpponentHand(List.of());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("At level 3, draws no additional card for an opponent with two cards in hand")
    void levelThreeDoesNotDrawAdditionalCardForTwoCardOpponentHand() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        levelUp(talent, 1, 3);
        drawWithOpponentHand(List.of(new Forest(), new Forest()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A Class level isn't a counter, so the Class can't be chosen for proliferate")
    void classLevelDoesNotMakeTalentEligibleForProliferate() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        harness.addToBattlefield(player1, new ContagionClasp());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("At level 2, nothing triggers in its controller's draw step")
    void levelTwoHasNoDrawStepTrigger() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        beginDrawWithOpponentHand(List.of());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The level 3 ability triggers in the draw step, after the normal draw, not in the upkeep")
    void levelThreeTriggersInDrawStep() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        levelUp(talent, 1, 3);
        beginDrawWithOpponentHand(List.of());

        // Only the turn-based draw has happened; the additional draw is still on the stack.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("At level 3, the level 2 ability still makes an opponent lose 2 life")
    void levelThreeKeepsLevelTwoAbility() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        levelUp(talent, 0, 0);
        levelUp(talent, 1, 3);
        harness.setHand(player2, List.of());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("The level 3 ability can't be activated at level 1, nor the level 2 ability at level 2")
    void levelsMustBeGainedInOrder() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new BanditsTalent());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        levelUp(talent, 0, 0);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private void drawWithOpponentHand(List<Card> opponentHand) {
        beginDrawWithOpponentHand(opponentHand);
        resolveAllTriggers();
    }

    private void beginDrawWithOpponentHand(List<Card> opponentHand) {
        harness.setHand(player1, List.of());
        harness.setHand(player2, opponentHand);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        gd.turnNumber = 2;
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.DRAW);
    }

    private void castTalent() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();
    }

    private void levelUp(Permanent talent, int abilityIndex, int genericMana) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, genericMana);
        int talentIndex = gd.playerBattlefields.get(player1.getId()).indexOf(talent);
        harness.activateAbility(player1, talentIndex, abilityIndex, null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
    }
}
