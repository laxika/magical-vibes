package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Dungeon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCompletedDungeon;
import com.github.laxika.magicalvibes.model.condition.ControllerMaximumHandSizeOtherThanSeven;
import com.github.laxika.magicalvibes.model.condition.ControlsAnotherPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.condition.SelfHasKeyword;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.condition.WayBehind;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConditionBoardStabilityTest {

    @Nested
    @DisplayName("A count of the permanents you control")
    class ControlledCount {

        @Test
        @DisplayName("Is board-stable when its filter reads only a card type")
        void cardTypeCountIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                    Conditions.controlsAtLeast(5, new PermanentIsEnchantmentPredicate()))).isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter combines card types and subtypes")
        void typeAndSubtypeCombinationIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                    Conditions.controlsAtLeast(2,
                            new PermanentAllOfPredicate(List.of(new PermanentIsArtifactPredicate(),
                            new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)))))))
                    .isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter reads only who owns the permanents")
        void ownerCountIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(Conditions.controlsAtLeast(3,
                    new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate())))).isTrue();
        }

        @Test
        @DisplayName("Is not board-stable when its filter counts creatures")
        void creatureCountIsNotStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                    Conditions.controlsAtLeast(3, new PermanentIsCreaturePredicate()))).isFalse();
        }

        @Test
        @DisplayName("Is not board-stable when its filter reads a keyword or a power")
        void nonTypeFilterIsNotStable() {
            assertThat(List.of(new PermanentHasKeywordPredicate(Keyword.FLYING), new PermanentPowerAtLeastPredicate(4)))
                    .noneMatch(leaf -> ConditionBoardStability.readsOnlyFingerprintedState(Conditions.controlsAtLeast(4,
                            new PermanentAllOfPredicate(List.of(new PermanentIsEnchantmentPredicate(), leaf)))));
        }

        @Test
        @DisplayName("Is board-stable when its filter reads fields hashed with each permanent")
        void hashedFieldFilterIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(Conditions.controlsAtLeast(4,
                    new PermanentAllOfPredicate(List.of(new PermanentIsEnchantmentPredicate(),
                            new PermanentIsTokenPredicate(), new PermanentIsTappedPredicate()))))).isTrue();
        }

        @Test
        @DisplayName("Is board-stable whichever permanents it counts and whichever number it is compared with")
        void scopeAndComparisonDoNotMatter() {
            PermanentIsEnchantmentPredicate enchantment = new PermanentIsEnchantmentPredicate();
            assertThat(List.of(Conditions.controlsAtMost(1, enchantment), Conditions.controlsNoOther(enchantment),
                    Conditions.permanentsOnBattlefieldAtLeast(5, enchantment)))
                    .allMatch(ConditionBoardStability::readsOnlyFingerprintedState);
        }

        @Test
        @DisplayName("Is not board-stable when it counts the permanents of an attacked or targeted player")
        void otherPlayersCountIsNotStable() {
            assertThat(List.of(CountScope.DEFENDING_PLAYER, CountScope.TARGET_PLAYER)).noneMatch(scope ->
                    ConditionBoardStability.readsOnlyFingerprintedState(AmountComparison.atLeast(
                            new PermanentCount(new PermanentIsEnchantmentPredicate(), scope), 1)));
        }

        @Test
        @DisplayName("Keeps its verdict under a negation")
        void negatedCountKeepsItsVerdict() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new NotCondition(
                    Conditions.controlsAtLeast(5, new PermanentIsEnchantmentPredicate())))).isTrue();
        }
    }

    @Test
    @DisplayName("Devotion is board-stable")
    void devotionIsStable() {
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new NotCondition(
                Conditions.devotionAtLeast(5, ManaColor.RED, ManaColor.WHITE)))).isTrue();
    }

    @Test
    @DisplayName("A count of the cards in your, your opponents' or all graveyards is board-stable")
    void graveyardCountIsStable() {
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(Conditions.cardsInGraveyardAtLeast(7))).isTrue();
        assertThat(List.of(CountScope.CONTROLLER, CountScope.OPPONENTS, CountScope.ANY_PLAYER)).allMatch(scope ->
                ConditionBoardStability.readsOnlyFingerprintedState(AmountComparison.atLeast(
                        new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), scope), 1)));
    }

    @Test
    @DisplayName("A count of the cards in an attacked or targeted player's graveyard is not board-stable")
    void otherPlayersGraveyardCountIsNotStable() {
        assertThat(List.of(CountScope.DEFENDING_PLAYER, CountScope.TARGET_PLAYER)).noneMatch(scope ->
                ConditionBoardStability.readsOnlyFingerprintedState(AmountComparison.atLeast(
                        new CardsInGraveyard(null, scope), 1)));
    }

    @Test
    @DisplayName("The source's counters, intensity and Class level are board-stable, its power is not")
    void sourceValues() {
        assertThat(List.of(Conditions.countersOnSourceAtLeast(3, CounterType.CHARGE),
                AmountComparison.exactly(new SourceIntensity(), 4), new SourceClassLevelAtLeast(2)))
                .allMatch(ConditionBoardStability::readsOnlyFingerprintedState);
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(Conditions.sourcePowerAtLeast(3))).isFalse();
    }

    @Test
    @DisplayName("Whether you control a creature is board-stable, since it is not a count")
    void controlledCreatureIsStable() {
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                new ControlsPermanent(new PermanentIsCreaturePredicate()))).isTrue();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                new ControlsAnotherPermanent(new PermanentHasKeywordPredicate(Keyword.FLYING)))).isFalse();
    }

    @Test
    @DisplayName("A condition about your opponents is as board-stable as what it asks of each of them")
    void playersMeetingKeepTheVerdict() {
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)))).isTrue();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                Conditions.anOpponent(new WayBehind()))).isFalse();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new PlayerMeets(
                CountScope.DEFENDING_PLAYER, false, Conditions.poisonCountersAtLeast(3)))).isFalse();
    }

    @Test
    @DisplayName("The source's keywords and the maximum hand size are not board-stable")
    void keywordsAndMaximumHandSizeAreNotStable() {
        assertThat(List.of(new SelfHasKeyword(Keyword.DEFENDER), new ControllerMaximumHandSizeOtherThanSeven()))
                .noneMatch(ConditionBoardStability::readsOnlyFingerprintedState);
    }

    @Test
    @DisplayName("Details the board fingerprint leaves out are not board-stable")
    void unhashedDetailsAreNotStable() {
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new WasCast(false))).isTrue();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new WasCast(true))).isFalse();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new ControllerHasCompletedDungeon(null))).isTrue();
        assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                new ControllerHasCompletedDungeon(Dungeon.values()[0]))).isFalse();
    }
}
