package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GoldMyr;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BirthingPod.class, AirElemental.class, BenalishKnight.class, GoldMyr.class,
        HillGiant.class, LlanowarElves.class, Memnite.class})
class BirthingPodTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifice MV 1 creature, search for MV 2 creature and put onto battlefield")
    void sacrificeMV1SearchForMV2() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        // Seed library with MV 2 creature
        harness.setLibrary(player1, List.of(new GoldMyr()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);

        // Elves should be sacrificed
        harness.assertInGraveyard(player1, "Llanowar Elves");

        // Ability should be on the stack
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);

        // Resolve the ability
        harness.passBothPriorities();

        // Should prompt for library search
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);

        // Choose Gold Myr (MV 2)
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        // Gold Myr should be on the battlefield
        harness.assertOnBattlefield(player1, "Gold Myr");
    }

    @Test
    @DisplayName("Sacrifice MV 3 creature, search for MV 4 creature")
    void sacrificeMV3SearchForMV4() {
        addPodReady(player1);
        addCreature(player1, new BenalishKnight());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        // Library has MV 4 and MV 2 creatures
        harness.setLibrary(player1, List.of(new HillGiant(), new GoldMyr()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);

        // Only MV 4 creature should be available (not MV 2)
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1)
                .allMatch(c -> c.getName().equals("Hill Giant"));

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        harness.assertOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Search only finds creatures with exact MV, not higher or lower")
    void searchFiltersToExactMV() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        // Library has MV 1, 3, 4, 5 creatures but NO MV 2
        harness.setLibrary(player1, List.of(
                new LlanowarElves(),    // MV 1
                new BenalishKnight(),   // MV 3
                new HillGiant(),        // MV 4
                new AirElemental()      // MV 5
        ));

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        // No MV 2 creature in library, search should fail
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getName().equals("Llanowar Elves")
                        || p.getCard().getName().equals("Benalish Knight")
                        || p.getCard().getName().equals("Hill Giant")
                        || p.getCard().getName().equals("Air Elemental"));
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("finds no"));
    }

    @Test
    @DisplayName("Cannot activate during opponent's turn (sorcery speed)")
    void cannotActivateDuringOpponentsTurn() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("Cannot activate outside main phase (sorcery speed)")
    void cannotActivateOutsideMainPhase() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("main phase");
    }

    @Test
    @DisplayName("Cannot activate without a creature to sacrifice")
    void cannotActivateWithoutCreature() {
        addPodReady(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate when already tapped")
    void cannotActivateWhenTapped() {
        Permanent pod = addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        pod.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Phyrexian mana can be paid with 2 life instead of green mana")
    void phyrexianManaPaidWithLife() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        // Only provide colorless mana - no green
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player1, 20);

        harness.setLibrary(player1, List.of(new GoldMyr()));

        harness.activateAbility(player1, 0, null, null);

        // Life should be reduced by 2 (Phyrexian mana)
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);

        // Ability should be on the stack
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Pod taps as part of the cost")
    void podTapsAsCost() {
        Permanent pod = addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.setLibrary(player1, List.of(new GoldMyr()));

        assertThat(pod.isTapped()).isFalse();
        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        assertThat(pod.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Sacrificing MV 0 creature searches for MV 1")
    void sacrificeMV0SearchForMV1() {
        addPodReady(player1);

        addCreature(player1, new Memnite());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLibrary(player1, List.of(new LlanowarElves(), new GoldMyr()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.assertInGraveyard(player1, "Memnite");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1)
                .allMatch(c -> c.getName().equals("Llanowar Elves"));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.assertOnBattlefield(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Cannot activate without enough mana")
    void cannotActivateWithoutMana() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        // No mana added

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana");
    }

    @Test
    void chosenSacrificeDeterminesSearchManaValue() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        Permanent knight = addCreature(player1, new BenalishKnight());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLibrary(player1, List.of(new GoldMyr(), new HillGiant(), new AirElemental()));

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, knight.getId());
        harness.handleXValueChosen(player1, 0);
        harness.assertInGraveyard(player1, "Benalish Knight");
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1)
                .allMatch(c -> c.getName().equals("Hill Giant"));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.assertOnBattlefield(player1, "Hill Giant");
        assertThat(findPermanent(player1, "Hill Giant").isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void mayFailToFindEvenWhenMatchingCreatureExists() {
        addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLibrary(player1, List.of(new GoldMyr()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));

        harness.assertInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void cannotActivateWithNonemptyStack() {
        Permanent pod = addPodReady(player1);
        addCreature(player1, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);

        pod.untap();
        addCreature(player1, new LlanowarElves());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("stack is empty");
        assertThat(pod.isTapped()).isFalse();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent addPodReady(Player player) {
        return harness.addToBattlefieldAndReturn(player, new BirthingPod());
    }

    private Permanent addCreature(Player player, com.github.laxika.magicalvibes.model.Card card) {
        Permanent creature = harness.addToBattlefieldAndReturn(player, card);
        creature.setSummoningSick(false);
        return creature;
    }

}
