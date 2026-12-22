package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Exploration;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Annul.class, ArgothianEnchantress.class,Exploration.class, Humble.class})
class ArgothianEnchantressTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card when the controller casts an enchantment spell")
    void drawsWhenControllerCastsEnchantment() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of(new Exploration()));
        harness.setLibrary(player1, List.of(new ArgothianEnchantress()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Argothian Enchantress");
    }

    @Test
    @DisplayName("Does not trigger for a non-enchantment spell")
    void doesNotTriggerForNonEnchantmentSpell() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of(new ArgothianEnchantress()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack)
                .noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && entry.getCard().getName().equals("Argothian Enchantress"));
    }

    @Test
    @DisplayName("Does not trigger when an opponent casts an enchantment spell")
    void doesNotTriggerForOpponentsEnchantmentSpell() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new ArgothianEnchantress()));
        harness.setHand(player2, List.of(new Exploration()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castEnchantment(player2, 0);
        assertThat(gd.stack)
                .noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && entry.getCard().getName().equals("Argothian Enchantress"));

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot be targeted because it has shroud")
    void cannotBeTargetedBecauseOfShroud() {
        Permanent enchantress = harness.addToBattlefieldAndReturn(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, enchantress.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shroud");
    }

    @Test
    @DisplayName("Draw trigger resolves before the enchantment spell")
    void drawsBeforeEnchantmentResolves() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of(new Exploration()));
        harness.setLibrary(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);

        harness.passBothPriorities();

        harness.assertInHand(player1, "Humble");
        harness.assertNotOnBattlefield(player1, "Exploration");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Exploration");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Still draws a card when the enchantment spell is countered in response to the trigger")
    void drawsWhenEnchantmentSpellIsCountered() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        Exploration exploration = new Exploration();
        harness.setHand(player1, List.of(exploration));
        harness.setLibrary(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player2, List.of(new Annul()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castEnchantment(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, exploration.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Exploration");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertInHand(player1, "Humble");
        harness.assertNotOnBattlefield(player1, "Exploration");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each Enchantress draws once for the same enchantment spell")
    void eachEnchantressDrawsACard() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of(new Exploration()));
        harness.setLibrary(player1, List.of(new Humble(), new ArgothianEnchantress()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Humble", "Argothian Enchantress");
        harness.assertOnBattlefield(player1, "Exploration");
    }

    @Test
    @DisplayName("Putting an enchantment onto the battlefield without casting does not trigger")
    void doesNotTriggerForEnchantmentEnteringWithoutCast() {
        harness.addToBattlefield(player1, new ArgothianEnchantress());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Humble()));

        harness.addToBattlefield(player1, new Exploration());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
