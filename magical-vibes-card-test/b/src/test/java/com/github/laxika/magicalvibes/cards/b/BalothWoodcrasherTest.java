package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalothWoodcrasher.class, Forest.class})
class BalothWoodcrasherTest extends BaseCardTest {

    @Test
    @DisplayName("Landfall gives Baloth Woodcrasher +4/+4 and trample until end of turn")
    void landfallBoostsAndGrantsTrample() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Landfall boost and trample wear off at end of turn")
    void landfallEffectWearsOff() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An opponent's land does not trigger Baloth Woodcrasher")
    void opponentLandDoesNotTrigger() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());
        harness.setHand(player2, List.of(new Forest()));

        harness.forceActivePlayer(player2);
        harness.playLand(player2, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Landfall waits for resolution and combines both effects in one trigger")
    void landfallWaitsForResolution() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isFalse();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Lands entering without being played trigger repeatedly and boosts accumulate")
    void multipleLandEntriesAccumulate() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());

        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();
        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(12);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(12);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isTrue();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("A land entering on the opponent's turn boosts only its controller's Baloth Woodcrasher")
    void landOnOpponentsTurnBoostsOnlyItsControllersCreature() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());
        Permanent opposingBaloth = harness.addToBattlefieldAndReturn(player2, new BalothWoodcrasher());
        harness.forceActivePlayer(player2);

        harness.enterBattlefieldAndReturn(player1, new Forest());

        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingBaloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, opposingBaloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, opposingBaloth, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("A nonland entering does not trigger landfall")
    void nonlandEntryDoesNotTrigger() {
        Permanent baloth = harness.addToBattlefieldAndReturn(player1, new BalothWoodcrasher());

        harness.enterBattlefieldAndReturn(player1, new BalothWoodcrasher());

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, baloth)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, baloth)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, baloth, Keyword.TRAMPLE)).isFalse();
    }
}
