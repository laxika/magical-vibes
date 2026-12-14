package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KrovikanSorcerer.class, Forest.class, GrizzlyBears.class, Island.class, Mountain.class,
        ScatheZombies.class, ThoughtReflection.class})
class KrovikanSorcererTest extends BaseCardTest {

    // ===== Ability 0: discard a nonblack card, draw a card =====

    @Test
    @DisplayName("Nonblack ability only allows discarding nonblack cards as cost")
    void nonblackAbilityRestrictsToNonblackCards() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        // Only the green Grizzly Bears (index 0) is a legal discard; the black Scathe Zombies is not.
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).validIndices())
                .containsExactly(0);
    }

    @Test
    @DisplayName("Nonblack ability allows colorless cards")
    void nonblackAbilityAllowsColorlessCards() {
        Permanent sorcerer = addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Island()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Forest");
        assertThat(sorcerer.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId()).getFirst().getName()).isEqualTo("Island");
    }

    @Test
    @DisplayName("Discarding a nonblack card pays the cost and draws one card")
    void nonblackAbilityDrawsOneCard() {
        Permanent sorcerer = addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Forest(), new Island()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(sorcerer.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);

        harness.passBothPriorities();

        // Discarded the only card, then drew one: hand size back to 1.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId()).getFirst().getName()).isEqualTo("Forest");
    }

    // ===== Ability 1: discard a black card, draw two then discard one =====

    @Test
    @DisplayName("Black ability only allows discarding black cards as cost")
    void blackAbilityRestrictsToBlackCards() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        // Only the black Scathe Zombies (index 1) is a legal discard.
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).validIndices())
                .containsExactly(1);
    }

    @Test
    @DisplayName("Discarding a black card draws two cards then discards one")
    void blackAbilityDrawsTwoThenDiscardsOne() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new ScatheZombies()));
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Mountain()));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 0); // pay cost — discard Scathe Zombies

        harness.assertInGraveyard(player1, "Scathe Zombies");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities(); // resolve — draws two cards

        // Loot draw done, now must discard one of the two.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        // Discarded 1 (cost) + drew 2 - discarded 1 = net hand size 1.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Black ability only allows discarding one of the two cards it drew")
    void blackAbilityRestrictsDiscardToDrawnCards() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));
        harness.setLibrary(player1, List.of(new Forest(), new Island()));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).validIndices())
                .containsExactly(1, 2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be activated while summoning sick")
    void cannotActivateWhileSummoningSick(int abilityIndex) {
        harness.addToBattlefield(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be activated while tapped")
    void cannotActivateWhileTapped(int abilityIndex) {
        Permanent sorcerer = addCreatureReady(player1, new KrovikanSorcerer());
        sorcerer.tap();
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be activated without a card of the required color")
    void cannotActivateWithoutEligibleDiscard(int abilityIndex) {
        Permanent sorcerer = addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, abilityIndex == 0
                ? List.of(new ScatheZombies()) : List.of(new Forest()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("card to activate ability");

        assertThat(sorcerer.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Black ability can discard the second drawn card and keeps the preexisting hand")
    void blackAbilityCanDiscardSecondDrawnCard() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Mountain()));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 2);

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Forest");
        harness.assertInGraveyard(player1, "Scathe Zombies");
        harness.assertInGraveyard(player1, "Island");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Mountain");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Black ability discards nothing when a replacement doubles both draws, so all four cards are kept")
    void blackAbilityDiscardsNothingWhenEveryDrawIsReplaced() {
        addCreatureReady(player1, new KrovikanSorcerer());
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setHand(player1, List.of(new GrizzlyBears(), new ScatheZombies()));
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Mountain(), new Forest()));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Forest", "Island", "Mountain", "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

}
