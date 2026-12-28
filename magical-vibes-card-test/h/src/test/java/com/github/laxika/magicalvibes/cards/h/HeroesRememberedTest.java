package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.p.PithingNeedle;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HeroesRemembered.class, PithingNeedle.class})
class HeroesRememberedTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Heroes Remembered gains 20 life")
    void castingGainsTwentyLife() {
        HeroesRemembered card = new HeroesRemembered();
        harness.setLife(player1, 5);

        harness.castFromHand(player1, card, "{6}{W}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player1, 25);
        harness.assertInGraveyard(player1, "Heroes Remembered");
    }

    @Test
    @DisplayName("Suspend exiles Heroes Remembered with ten time counters and later offers a free cast")
    void suspendOffersFreeCastAfterTenUpkeeps() {
        HeroesRemembered card = suspendCard();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 10);

        advanceThroughSuspendCountdown();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertLife(player1, 25);
        harness.assertInGraveyard(player1, "Heroes Remembered");
    }

    @Test
    @DisplayName("Declining the suspend cast leaves Heroes Remembered exiled")
    void decliningSuspendCastLeavesCardExiled() {
        HeroesRemembered card = suspendCard();

        advanceThroughSuspendCountdown();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        harness.assertLife(player1, 5);
        harness.assertNotInGraveyard(player1, "Heroes Remembered");
    }

    @Test
    @DisplayName("Opponent upkeeps do not remove suspend counters")
    void opponentUpkeepDoesNotRemoveTimeCounter() {
        HeroesRemembered card = suspendCard();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 10);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        harness.assertLife(player1, 5);
    }

    @Test
    @DisplayName("Nine owner upkeeps leave one counter and do not cast the spell")
    void nineUpkeepsDoNotCastSpellEarly() {
        HeroesRemembered card = suspendCard();

        for (int i = 0; i < 9; i++) {
            advanceToUpkeep(player1);
            harness.passBothPriorities();
        }

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 5);
    }

    @Test
    @DisplayName("Pithing Needle does not prevent the suspend special action")
    void pithingNeedleDoesNotPreventSuspend() {
        harness.addToBattlefieldAndReturn(player2, new PithingNeedle())
                .setChosenName("Heroes Remembered");

        HeroesRemembered card = suspendCard();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 10);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 5);
    }

    private HeroesRemembered suspendCard() {
        HeroesRemembered card = new HeroesRemembered();
        harness.setHand(player1, List.of(card));
        harness.setLife(player1, 5);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateHandAbility(player1, 0, null);
        return card;
    }

    private void advanceThroughSuspendCountdown() {
        for (int i = 0; i < 10; i++) {
            advanceToUpkeep(player1);
            resolveAllTriggers();
        }
    }
}
