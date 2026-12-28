package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.h.HedgeTroll;
import com.github.laxika.magicalvibes.cards.u.UrborgTombOfYawgmoth;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FungalBehemoth.class, HedgeTroll.class, UrborgTombOfYawgmoth.class})
class FungalBehemothTest extends BaseCardTest {

    @Test
    void powerAndToughnessEqualPlusOneCountersOnCreaturesYouControl() {
        Permanent behemoth = harness.addToBattlefieldAndReturn(player1, new FungalBehemoth());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new HedgeTroll());
        ally.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent noncreature = harness.addToBattlefieldAndReturn(
                player1, new UrborgTombOfYawgmoth());
        noncreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());
        opposingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);

        assertThat(gqs.getEffectivePower(gd, behemoth)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, behemoth)).isEqualTo(2);

        behemoth.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.getEffectivePower(gd, behemoth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, behemoth)).isEqualTo(4);
    }

    @Test
    void suspendUsesChosenXAsTimeCounters() {
        FungalBehemoth card = suspendCard(3);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 3);
    }

    @Test
    void suspendXCannotBeZero() {
        FungalBehemoth card = new FungalBehemoth();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
    }

    @Test
    void removingTimeCounterMayPutCounterOnTargetCreature() {
        suspendCard(2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());
        UUID targetId = target.getId();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsValue(1);
    }

    @Test
    void removingTimeCounterMayBeDeclined() {
        suspendCard(2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsValue(1);
    }

    @Test
    void lastTimeCounterMayCastFungalBehemothWithHaste() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HedgeTroll());
        ownCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());
        FungalBehemoth card = suspendCard(1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        Permanent behemoth = findPermanent(player1, "Fungal Behemoth");
        assertThat(gqs.hasKeyword(gd, behemoth, Keyword.HASTE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(card);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void characteristicPowerAndToughnessUpdateWhileInHandAndExile() {
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new HedgeTroll());
        ally.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        FungalBehemoth card = new FungalBehemoth();
        harness.setHand(player1, List.of(card));

        assertThat(gqs.getEffectiveCardPower(gd, card)).isEqualTo(2);
        assertThat(gqs.getEffectiveCardToughness(gd, card)).isEqualTo(2);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateHandAbility(player1, 0, null, 2);
        ally.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        assertThat(gqs.getEffectiveCardPower(gd, card)).isEqualTo(3);
        assertThat(gqs.getEffectiveCardToughness(gd, card)).isEqualTo(3);
    }

    @Test
    void normallyCastBehemothDiesWhenNoCreaturesHavePlusOneCounters() {
        harness.setHand(player1, List.of(new FungalBehemoth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Fungal Behemoth");
        harness.assertInGraveyard(player1, "Fungal Behemoth");
    }

    @Test
    void opponentsUpkeepDoesNotRemoveTimeCounters() {
        FungalBehemoth card = suspendCard(2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 2);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void decliningLastCounterCastStillAllowsCounterOnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HedgeTroll());
        FungalBehemoth card = suspendCard(1);

        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        for (int prompt = 0; prompt < 2; prompt++) {
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            var may = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
            harness.handleMayAbilityChosen(player1, may.description().renderPublic().contains("+1/+1 counter"));
            resolveAllTriggers();
        }

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(card.getId());
        harness.assertNotOnBattlefield(player1, "Fungal Behemoth");
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private FungalBehemoth suspendCard(int xValue) {
        FungalBehemoth card = new FungalBehemoth();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, xValue);
        harness.activateHandAbility(player1, 0, null, xValue);
        return card;
    }
}
