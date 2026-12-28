package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.cards.b.BrassGnat;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IvoryGiant.class, AshcoatBear.class, BenalishCavalry.class, BrassGnat.class, Forest.class})
class IvoryGiantTest extends BaseCardTest {

    @Test
    @DisplayName("Enters by tapping all nonwhite creatures")
    void entersByTappingAllNonwhiteCreatures() {
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new AshcoatBear());
        Permanent ownLions = harness.addToBattlefieldAndReturn(player1, new BenalishCavalry());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new AshcoatBear());
        Permanent opposingLions = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        Permanent ownForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingForest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.castFromHand(player1, new IvoryGiant(), "{5}{W}{W}");

        resolveAllTriggers();

        assertThat(ownBears.isTapped()).isTrue();
        assertThat(opposingBears.isTapped()).isTrue();
        assertThat(ownLions.isTapped()).isFalse();
        assertThat(opposingLions.isTapped()).isFalse();
        assertThat(ownForest.isTapped()).isFalse();
        assertThat(opposingForest.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Suspend exiles Ivory Giant with five time counters")
    void suspendExilesWithFiveTimeCounters() {
        IvoryGiant card = new IvoryGiant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateHandAbility(player1, 0, null);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 5);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Suspend counters are removed only during Ivory Giant's owner's upkeep")
    void suspendCountersRemainThroughOpponentsUpkeep() {
        IvoryGiant card = suspendCard();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 5);
    }

    @Test
    @DisplayName("The last suspend counter offers a free cast")
    void lastCounterOffersFreeCast() {
        IvoryGiant card = suspendCard();

        for (int i = 0; i < 4; i++) {
            removeOneTimeCounter();
        }

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent permanent = findPermanent(player1, "Ivory Giant");
        assertThat(permanent).isNotNull();
        assertThat(gqs.hasKeyword(gd, permanent, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Declining the suspend cast leaves Ivory Giant in exile")
    void decliningCastLeavesCardInExile() {
        IvoryGiant card = suspendCard();

        for (int i = 0; i < 4; i++) {
            removeOneTimeCounter();
        }

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .doesNotContain(card);
    }

    @Test
    @DisplayName("The enter trigger taps colorless creatures and leaves Ivory Giant untapped")
    void enterTriggerTapsColorlessCreatures() {
        Permanent gnat = harness.addToBattlefieldAndReturn(player2, new BrassGnat());
        harness.castFromHand(player1, new IvoryGiant(), "{5}{W}{W}");

        resolveAllTriggers();

        assertThat(gnat.isTapped()).isTrue();
        assertThat(findPermanent(player1, "Ivory Giant").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Ivory Giant cast through suspend still taps nonwhite creatures on entry")
    void suspendedGiantTriggersOnEntry() {
        suspendCard();
        for (int i = 0; i < 4; i++) {
            removeOneTimeCounter();
        }
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new AshcoatBear());
        Permanent cavalry = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(bear.isTapped()).isTrue();
        assertThat(cavalry.isTapped()).isFalse();
        Permanent giant = findPermanent(player1, "Ivory Giant");
        assertThat(giant.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, giant, Keyword.HASTE)).isTrue();
    }

    private IvoryGiant suspendCard() {
        IvoryGiant card = new IvoryGiant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateHandAbility(player1, 0, null);
        return card;
    }

    private void removeOneTimeCounter() {
        advanceToUpkeep(player1);
        harness.passBothPriorities();
    }
}
