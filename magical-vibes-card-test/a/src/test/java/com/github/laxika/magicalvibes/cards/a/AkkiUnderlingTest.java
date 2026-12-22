package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkkiUnderling.class})
class AkkiUnderlingTest extends BaseCardTest {

    @Test
    @DisplayName("Has no bonus or first strike with six cards in hand")
    void staysAtBaseStatsAndLacksFirstStrikeBelowThreshold() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Ignores the cards in an opponent's hand")
    void onlyCountsTheControllersHand() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        harness.setHand(player2, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Gets +2/+1 and first strike with seven cards in hand")
    void getsBoostAndFirstStrikeAtSevenCardsInHand() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Loses the bonus and first strike when the hand drops to six cards")
    void losesBoostAndFirstStrikeWhenHandDropsBelowThreshold() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isTrue();

        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));

        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Gains the bonus and first strike when the hand grows to seven cards")
    void gainsBoostAndFirstStrikeWhenHandReachesThreshold() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());

        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();

        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));

        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Keeps a single bonus with eight cards in hand and boosts only itself")
    void bonusRemainsAboveSevenCardsAndEachUnderlingOnlyBoostsItself() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        harness.setHand(player2, List.of());
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        Permanent secondUnderling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        Permanent opposingUnderling = harness.addToBattlefieldAndReturn(player2, new AkkiUnderling());

        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, secondUnderling)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, secondUnderling)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, secondUnderling, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingUnderling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingUnderling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, opposingUnderling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Loses the bonus as soon as the seventh card is cast, while that spell is still on the stack")
    void losesBoostWhileSeventhCardIsOnTheStack() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        harness.addMana(player1, ManaColor.RED, 2);
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(4);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Counts the hand of its current controller rather than its owner")
    void countsNewControllersHandAfterControlChange() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        harness.setHand(player2, List.of());
        Permanent underling = harness.addToBattlefieldAndReturn(player1, new AkkiUnderling());
        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(4);

        setOwnerAndController(underling, player1, player2);

        assertThat(gqs.getEffectivePower(gd, underling)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, underling)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, underling, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("With seven cards in hand, kills a blocker before it can deal lethal combat damage")
    void firstStrikeKillsBlockerBeforeItDealsDamage() {
        harness.setHand(player1, List.of(
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(),
                new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling(), new AkkiUnderling()));
        harness.setHand(player2, List.of());
        Permanent attacker = addCreatureReady(player1, new AkkiUnderling());
        Permanent blocker = addCreatureReady(player2, new AkkiUnderling());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }
}
