package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.InspiringRefrain;
import com.github.laxika.magicalvibes.cards.r.RoryWilliams;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmyPond.class, RoryWilliams.class, InspiringRefrain.class, Forest.class})
class AmyPondTest extends BaseCardTest {

    @Test
    @DisplayName("The owner may cast the suspended card for free once Amy removes its last time counter")
    void removingLastCounterLetsOwnerCastTheCardForFree() {
        addCreatureReady(player1, new AmyPond());
        InspiringRefrain refrain = new InspiringRefrain();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setExile(player1, List.of(refrain));
        gd.setExiledCardCounters(refrain.getId(), CounterType.TIME, 2);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(refrain.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2)
                .allMatch(card -> card instanceof Forest);
        assertThat(gd.exiledCardsWithCounter(CounterType.TIME))
                .containsExactly(Map.entry(refrain.getId(), 3));
    }

    @Test
    @DisplayName("The target player may search and choose not to find Rory Williams")
    void targetPlayerMayFailToFindRory() {
        RoryWilliams rory = new RoryWilliams();
        Forest decoy = new Forest();
        harness.setLibrary(player2, List.of(decoy, rory));
        harness.setHand(player1, List.of(new AmyPond()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, -1);

        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyInAnyOrder(decoy, rory);
        harness.assertNotInHand(player2, "Rory Williams");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Partner with lets the target player put Rory Williams from their library into their hand")
    void partnerWithRoryLetsTargetPlayerSearchTheirLibrary() {
        RoryWilliams rory = new RoryWilliams();
        Forest decoy = new Forest();
        harness.setLibrary(player2, List.of(decoy, rory));
        harness.setHand(player1, List.of(new AmyPond()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).contains(rory);
    }

    @Test
    @DisplayName("Combat damage removes that many time counters from the chosen suspended card")
    void combatDamageRemovesThatManyCountersFromOneOwnedSuspendedCard() {
        AmyPond amy = new AmyPond();
        addCreatureReady(player1, amy);
        InspiringRefrain vision = new InspiringRefrain();
        harness.setExile(player1, List.of(vision));
        gd.setExiledCardCounters(vision.getId(), CounterType.TIME, 5);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.SuspendedCardTimeCounterChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(vision.getId()));

        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).containsEntry(vision.getId(), 3);
    }

    @Test
    @DisplayName("The target player may decline to search for Rory Williams")
    void targetPlayerMayDeclinePartnerSearch() {
        RoryWilliams rory = new RoryWilliams();
        harness.setLibrary(player2, List.of(rory));
        harness.setHand(player1, List.of(new AmyPond()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castCreature(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(rory);
        harness.assertNotInHand(player2, "Rory Williams");
    }

    @Test
    @DisplayName("Only one suspended card its controller owns can be chosen")
    void choosesOnlyOneOwnedSuspendedCard() {
        addCreatureReady(player1, new AmyPond());
        InspiringRefrain first = new InspiringRefrain();
        InspiringRefrain second = new InspiringRefrain();
        InspiringRefrain opposing = new InspiringRefrain();
        InspiringRefrain withoutCounters = new InspiringRefrain();
        harness.setExile(player1, List.of(first, second, withoutCounters));
        harness.setExile(player2, List.of(opposing));
        gd.setExiledCardCounters(first.getId(), CounterType.TIME, 5);
        gd.setExiledCardCounters(second.getId(), CounterType.TIME, 4);
        gd.setExiledCardCounters(opposing.getId(), CounterType.TIME, 5);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.SuspendedCardTimeCounterChoice.class);
        var choice = (PendingInteraction.SuspendedCardTimeCounterChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).containsEntry(first.getId(), 5)
                .containsEntry(second.getId(), 2).containsEntry(opposing.getId(), 5);
    }

    @Test
    @DisplayName("The combat damage trigger does nothing without a suspended card")
    void noSuspendedCardsMakesCombatTriggerDoNothing() {
        addCreatureReady(player1, new AmyPond());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An exiled card with time counters but without suspend can't be chosen")
    void exiledCardsWithTimeCountersButWithoutSuspendCannotBeChosen() {
        addCreatureReady(player1, new AmyPond());
        AmyPond exiled = new AmyPond();
        harness.setExile(player1, List.of(exiled));
        gd.setExiledCardCounters(exiled.getId(), CounterType.TIME, 3);
        gd.exiledCardsWithNonSuspendTimeCounters.add(exiled.getId());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).containsEntry(exiled.getId(), 3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Amy can remove time counters from Rory Williams suspended by his own cast trigger")
    void canRemoveCountersFromRorySuspendedByHisCastTrigger() {
        addCreatureReady(player1, new AmyPond());
        RoryWilliams rory = new RoryWilliams();
        harness.setHand(player1, List.of(rory));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0, player2.getId());
        resolveAllTriggers();
        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).contains(
                Map.entry(rory.getId(), 3));

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.SuspendedCardTimeCounterChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(rory.getId()));

        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).contains(
                Map.entry(rory.getId(), 1));
    }

    @Test
    @DisplayName("Removing the last time counter puts the suspend cast trigger on the stack, even with excess damage")
    void removingLastCounterCreatesRespondableSuspendCastTrigger() {
        addCreatureReady(player1, new AmyPond());
        InspiringRefrain refrain = new InspiringRefrain();
        harness.setExile(player1, List.of(refrain));
        gd.setExiledCardCounters(refrain.getId(), CounterType.TIME, 1);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(refrain.getId()));

        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).doesNotContainKey(refrain.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.findExiledCard(refrain.getId())).isNotNull();
    }

    @Test
    @DisplayName("Removing the last time counter from a card that gained suspend puts its cast trigger on the stack")
    void removingLastGrantedSuspendCounterCreatesRespondableCastTrigger() {
        addCreatureReady(player1, new AmyPond());
        RoryWilliams rory = new RoryWilliams();
        harness.setExile(player1, List.of(rory));
        gd.setExiledCardCounters(rory.getId(), CounterType.TIME, 1);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(rory.getId()));

        assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.findExiledCard(rory.getId())).isNotNull();
    }
}
