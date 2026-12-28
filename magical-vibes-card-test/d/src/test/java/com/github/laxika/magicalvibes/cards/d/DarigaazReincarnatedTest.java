package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DarigaazReincarnated.class, CruelEdict.class, DeepFreeze.class})
class DarigaazReincarnatedTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Darigaaz Reincarnated resolves onto the battlefield")
    void resolvesOntoBattlefield() {
        harness.setHand(player1, List.of(new DarigaazReincarnated()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    // ===== Death replacement: exile with egg counters =====

    @Test
    @DisplayName("When Darigaaz would die, it is exiled with 3 egg counters instead")
    void exiledWithEggCountersWhenWouldDie() {
        harness.addToBattlefield(player1, new DarigaazReincarnated());

        // Force sacrifice via Cruel Edict
        harness.setHand(player2, List.of(new CruelEdict()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);

        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();

        // Not on battlefield
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
        // NOT in graveyard — replacement effect
        harness.assertNotInGraveyard(player1, "Darigaaz Reincarnated");
        // In exile
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Darigaaz Reincarnated"));
        // Has 3 egg counters tracked
        Card exiledCard = gd.getPlayerExiledCards(player1.getId()).stream()
                .filter(c -> c.getName().equals("Darigaaz Reincarnated"))
                .findFirst().orElseThrow();
        assertThat(gd.exiledCardCounterCount(exiledCard.getId(), CounterType.EGG)).isEqualTo(3);
        // Log confirms replacement
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("Darigaaz Reincarnated") && log.contains("exiled with 3 egg counters"));
    }

    // ===== Upkeep counter removal =====

    @Test
    @DisplayName("At beginning of upkeep, one egg counter is removed")
    void upkeepRemovesOneEggCounter() {
        // Put Darigaaz in exile with 3 egg counters directly
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 3);

        // Trigger upkeep for player1
        triggerUpkeep(player1);

        // Counter decremented to 2
        assertThat(gd.exiledCardCounterCount(card.getId(), CounterType.EGG)).isEqualTo(2);
        // Still in exile
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Darigaaz Reincarnated"));
        // NOT on battlefield yet
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    @Test
    @DisplayName("Darigaaz returns to the battlefield when last egg counter is removed")
    void returnsToBattlefieldWhenLastCounterRemoved() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 1);

        // Trigger upkeep for player1
        triggerUpkeep(player1);

        // Back on battlefield
        harness.assertOnBattlefield(player1, "Darigaaz Reincarnated");
        // Not in exile anymore
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getName().equals("Darigaaz Reincarnated"));
        // Counter tracking removed
        assertThat(ExiledCards.withCounter(gd, CounterType.EGG)).doesNotContainKey(card.getId());
        // Log confirms return
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("Darigaaz Reincarnated") && log.contains("enters the battlefield"));
    }

    // ===== Full cycle: die → exile → 3 upkeeps → return =====

    @Test
    @DisplayName("Full lifecycle: Darigaaz dies, exiled with 3 counters, returns after 3 upkeeps")
    void fullLifecycle() {
        harness.addToBattlefield(player1, new DarigaazReincarnated());

        // Kill Darigaaz
        harness.setHand(player2, List.of(new CruelEdict()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();

        // Verify exiled with 3 counters
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
        Card exiledCard = gd.getPlayerExiledCards(player1.getId()).stream()
                .filter(c -> c.getName().equals("Darigaaz Reincarnated"))
                .findFirst().orElseThrow();
        assertThat(gd.exiledCardCounterCount(exiledCard.getId(), CounterType.EGG)).isEqualTo(3);

        // Upkeep 1: 3 → 2
        triggerUpkeep(player1);
        assertThat(gd.exiledCardCounterCount(exiledCard.getId(), CounterType.EGG)).isEqualTo(2);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");

        // Upkeep 2: 2 → 1
        triggerUpkeep(player1);
        assertThat(gd.exiledCardCounterCount(exiledCard.getId(), CounterType.EGG)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");

        // Upkeep 3: 1 → 0, return to battlefield
        triggerUpkeep(player1);
        harness.assertOnBattlefield(player1, "Darigaaz Reincarnated");
        assertThat(ExiledCards.withCounter(gd, CounterType.EGG)).doesNotContainKey(exiledCard.getId());
    }

    // ===== Edge case: only triggers during controller's upkeep =====

    @Test
    @DisplayName("Egg counter is NOT removed during opponent's upkeep")
    void noCounterRemovalDuringOpponentUpkeep() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 3);

        // Trigger upkeep for player2 (opponent)
        triggerUpkeep(player2);

        // Counter unchanged
        assertThat(gd.exiledCardCounterCount(card.getId(), CounterType.EGG)).isEqualTo(3);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    // ===== Edge case: Darigaaz can die and be exiled again after returning =====

    @Test
    @DisplayName("After returning, Darigaaz can die and be exiled with egg counters again")
    void canDieAndExileAgainAfterReturning() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 1);

        // Return via upkeep
        triggerUpkeep(player1);
        harness.assertOnBattlefield(player1, "Darigaaz Reincarnated");

        // Kill it again
        harness.setHand(player2, List.of(new CruelEdict()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();

        // Exiled again with 3 counters
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
        harness.assertNotInGraveyard(player1, "Darigaaz Reincarnated");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Darigaaz Reincarnated"));
        Card reExiledCard = gd.getPlayerExiledCards(player1.getId()).stream()
                .filter(c -> c.getName().equals("Darigaaz Reincarnated"))
                .findFirst().orElseThrow();
        assertThat(gd.exiledCardCounterCount(reExiledCard.getId(), CounterType.EGG)).isEqualTo(3);
    }

    // ===== Helpers =====

    @Test
    @DisplayName("Darigaaz without its abilities goes to the graveyard when sacrificed")
    void abilityLossDisablesDeathReplacement() {
        harness.addToBattlefield(player1, new DarigaazReincarnated());
        Permanent darigaaz = findPermanent(player1, "Darigaaz Reincarnated");
        harness.setHand(player2, List.of(new DeepFreeze(), new CruelEdict()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.castEnchantment(player2, 0, darigaaz.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
        harness.assertInGraveyard(player1, "Darigaaz Reincarnated");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(darigaaz.getCard());
        assertThat(ExiledCards.withCounter(gd, CounterType.EGG)).doesNotContainKey(darigaaz.getCard().getId());
    }

    @Test
    @DisplayName("Exiling Darigaaz without egg counters does not trigger a return")
    void exileWithoutEggCountersDoesNotTrigger() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        gd.addToExile(player1.getId(), card);

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    @Test
    @DisplayName("Removing all egg counters before resolution prevents Darigaaz from returning")
    void noReturnIfLastCounterRemovedBeforeResolution() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 1);
        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        gd.setExiledCardCounters(card.getId(), CounterType.EGG, 0);

        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    @Test
    @DisplayName("Darigaaz leaving exile before resolution prevents its return")
    void noReturnIfCardLeavesExileBeforeResolution() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 1);
        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        gd.removeFromExile(card.getId());
        gd.playerHands.get(player1.getId()).add(card);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(card);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
        assertThat(ExiledCards.withCounter(gd, CounterType.EGG)).doesNotContainKey(card.getId());
    }

    @Test
    @DisplayName("Darigaaz exiled again before its upkeep ability resolves is a new object the ability doesn't touch")
    void reExiledDarigaazIsANewObject() {
        DarigaazReincarnated card = new DarigaazReincarnated();
        exileWithEggCounters(player1.getId(), card, 1);
        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        gd.removeFromExile(card.getId());
        exileWithEggCounters(player1.getId(), card, 1);

        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.exiledCardCounterCount(card.getId(), CounterType.EGG)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Darigaaz Reincarnated");
    }

    private void exileWithEggCounters(UUID playerId, Card card, int counters) {
        gd.addToExile(playerId, card);
        gd.setExiledCardCounters(card.getId(), CounterType.EGG, counters);
    }

    private void triggerUpkeep(com.github.laxika.magicalvibes.model.Player player) {
        advanceToUpkeep(player);
        harness.passBothPriorities();
    }
}
