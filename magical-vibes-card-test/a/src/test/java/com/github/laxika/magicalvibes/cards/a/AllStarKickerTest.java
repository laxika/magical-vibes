package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@CardUsed({AllStarKicker.class, GrizzlyBears.class})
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
    }

    private void addBaseMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

}
