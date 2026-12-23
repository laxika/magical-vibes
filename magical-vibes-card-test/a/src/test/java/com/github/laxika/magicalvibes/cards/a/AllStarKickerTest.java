package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Keyword;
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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AllStarKicker.class, GrizzlyBears.class, Mountain.class})
class AllStarKickerTest extends BaseCardTest {

    @Test
    @DisplayName("Cast without kicker, it doesn't get the boost or haste")
    void castWithoutKickerDoesNotBuffTheTeam() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent kicker = findPermanent(player1, "All-Star Kicker");
        assertThat(gqs.getEffectivePower(gd, kicker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kicker)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, kicker, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Kicked, it gives creatures you control +1/+1 and haste until end of turn")
    void kickedCastBuffsAllOwnCreaturesAndGrantsHasteUntilEndOfTurn() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent kicker = findPermanent(player1, "All-Star Kicker");
        assertThat(gqs.getEffectivePower(gd, kicker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, kicker)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, kicker, Keyword.HASTE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, kicker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kicker)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, kicker, Keyword.HASTE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The kicked ability affects only creatures you control as it resolves")
    void kickedAbilityAffectsOnlyOwnCreaturesPresentWhenItResolves() {
        Permanent opponentCreature = addCreatureReady(player2, new AllStarKicker());
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        Permanent beforeResolution = addCreatureReady(player1, new AllStarKicker());
        harness.passBothPriorities();
        Permanent afterResolution = addCreatureReady(player1, new AllStarKicker());

        assertThat(gqs.getEffectivePower(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.HASTE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, afterResolution)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, afterResolution)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.HASTE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The enters ability triggers without kicker but gives no boost or haste as it resolves")
    void unkickedAbilityStillTriggersAndDoesNothing() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        Permanent kicker = findPermanent(player1, "All-Star Kicker");
        assertThat(gqs.getEffectivePower(gd, kicker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kicker)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, kicker, Keyword.HASTE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Kicked casting can begin when another player has the mana to pay the assist kicker cost")
    void anotherPlayerCanHelpPayTheAssistKickerCost() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        assertThatCode(() -> harness.castKickedCreature(player1, 0)).doesNotThrowAnyException();
        harness.handleListChoice(player1, "Bob");
        harness.handleListChoice(player2, "Pay {3}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getLast().isKicked()).isTrue();
        assertThat(gd.stack.getLast().getManaSpentToCast()).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("The other player pays only what they have and choose, the caster the rest of the kicker cost")
    void theOtherPlayerPaysPartOfTheAssistKickerCost() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.handleListChoice(player1, "Bob");
        assertThatThrownBy(() -> harness.handleListChoice(player2, "Pay {3}"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Not enough mana");
        harness.handleListChoice(player2, "Pay {2}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("The other player may activate mana abilities before they pay")
    void theOtherPlayerActivatesManaAbilities() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addToBattlefield(player2, new Mountain());

        harness.castKickedCreature(player1, 0);
        harness.handleListChoice(player1, "Bob");
        harness.tapPermanent(player2, 0);
        harness.handleListChoice(player2, "Pay {1}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cast the other player doesn't help enough is reversed and takes no mana")
    void refusedHelpReversesTheCast() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        addBaseMana();
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0);
        harness.handleListChoice(player1, "Bob");
        harness.handleListChoice(player2, "Pay {1}");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "All-Star Kicker");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isEqualTo(3);
    }

    @Test
    @DisplayName("The other player can't pay for the rest of the spell's cost")
    void theOtherPlayerPaysOnlyTheKicker() {
        harness.setHand(player1, List.of(new AllStarKicker()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        harness.castKickedCreature(player1, 0);
        harness.handleListChoice(player1, "Bob");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).keys())
                .containsExactly("Pay nothing", "Pay {1}", "Pay {2}", "Pay {3}");
        harness.handleListChoice(player2, "Pay {3}");
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "All-Star Kicker");
    }

    private void addBaseMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

}
