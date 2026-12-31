package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CardColor;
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
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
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
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasProtectionFromColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.layer.Layer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConditionBoardStabilityTest {

    /** Before layer 6, which decides what abilities a permanent has. */
    private static boolean stableInLayer4(Condition condition) {
        return ConditionBoardStability.readsOnlyFingerprintedState(condition, Layer.L4_TYPE);
    }

    private static boolean stableInLayer6(Condition condition) {
        return ConditionBoardStability.readsOnlyFingerprintedState(condition, Layer.L6_ABILITIES);
    }

    @Nested
    @DisplayName("A count of the permanents you control")
    class ControlledCount {

        @Test
        @DisplayName("Is board-stable when its filter reads only a card type")
        void cardTypeCountIsStable() {
            assertThat(stableInLayer4(
                    Conditions.controlsAtLeast(5, new PermanentIsEnchantmentPredicate()))).isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter combines card types and subtypes")
        void typeAndSubtypeCombinationIsStable() {
            assertThat(stableInLayer4(
                    Conditions.controlsAtLeast(2,
                            new PermanentAllOfPredicate(List.of(new PermanentIsArtifactPredicate(),
                            new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)))))))
                    .isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter reads only who owns the permanents")
        void ownerCountIsStable() {
            assertThat(stableInLayer4(Conditions.controlsAtLeast(3,
                    new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate())))).isTrue();
        }

        @Test
        @DisplayName("Is not board-stable when its filter counts creatures")
        void creatureCountIsNotStable() {
            assertThat(stableInLayer4(
                    Conditions.controlsAtLeast(3, new PermanentIsCreaturePredicate()))).isFalse();
        }

        @Test
        @DisplayName("Is not board-stable when its filter reads a keyword or a power")
        void nonTypeFilterIsNotStable() {
            assertThat(List.of(new PermanentHasKeywordPredicate(Keyword.FLYING), new PermanentPowerAtLeastPredicate(4)))
                    .noneMatch(leaf -> stableInLayer4(Conditions.controlsAtLeast(4,
                            new PermanentAllOfPredicate(List.of(new PermanentIsEnchantmentPredicate(), leaf)))));
        }

        @Test
        @DisplayName("Is board-stable when its filter reads fields hashed with each permanent")
        void hashedFieldFilterIsStable() {
            assertThat(stableInLayer4(Conditions.controlsAtLeast(4,
                    new PermanentAllOfPredicate(List.of(new PermanentIsEnchantmentPredicate(),
                            new PermanentIsTokenPredicate(), new PermanentIsTappedPredicate()))))).isTrue();
        }

        @Test
        @DisplayName("Is board-stable whichever permanents it counts and whichever number it is compared with")
        void scopeAndComparisonDoNotMatter() {
            PermanentIsEnchantmentPredicate enchantment = new PermanentIsEnchantmentPredicate();
            assertThat(List.of(Conditions.controlsAtMost(1, enchantment), Conditions.controlsNoOther(enchantment),
                    Conditions.permanentsOnBattlefieldAtLeast(5, enchantment)))
                    .allMatch(ConditionBoardStabilityTest::stableInLayer4);
        }

        @Test
        @DisplayName("Is not board-stable when it counts the permanents of an attacked or targeted player")
        void otherPlayersCountIsNotStable() {
            assertThat(List.of(CountScope.DEFENDING_PLAYER, CountScope.TARGET_PLAYER)).noneMatch(scope ->
                    stableInLayer4(AmountComparison.atLeast(
                            new PermanentCount(new PermanentIsEnchantmentPredicate(), scope), 1)));
        }

        @Test
        @DisplayName("Keeps its verdict under a negation")
        void negatedCountKeepsItsVerdict() {
            assertThat(stableInLayer4(new NotCondition(
                    Conditions.controlsAtLeast(5, new PermanentIsEnchantmentPredicate())))).isTrue();
        }
    }

    @Test
    @DisplayName("Devotion is board-stable")
    void devotionIsStable() {
        assertThat(stableInLayer4(new NotCondition(
                Conditions.devotionAtLeast(5, ManaColor.RED, ManaColor.WHITE)))).isTrue();
    }

    @Test
    @DisplayName("A count of the cards in your, your opponents' or all graveyards is board-stable")
    void graveyardCountIsStable() {
        assertThat(stableInLayer4(Conditions.cardsInGraveyardAtLeast(7))).isTrue();
        assertThat(List.of(CountScope.CONTROLLER, CountScope.OPPONENTS, CountScope.ANY_PLAYER)).allMatch(scope ->
                stableInLayer4(AmountComparison.atLeast(
                        new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), scope), 1)));
    }

    @Test
    @DisplayName("A count of the cards in an attacked or targeted player's graveyard is not board-stable")
    void otherPlayersGraveyardCountIsNotStable() {
        assertThat(List.of(CountScope.DEFENDING_PLAYER, CountScope.TARGET_PLAYER)).noneMatch(scope ->
                stableInLayer4(AmountComparison.atLeast(
                        new CardsInGraveyard(null, scope), 1)));
    }

    @Test
    @DisplayName("The source's counters, intensity and Class level are board-stable, its power is not")
    void sourceValues() {
        assertThat(List.of(Conditions.countersOnSourceAtLeast(3, CounterType.CHARGE),
                AmountComparison.exactly(new SourceIntensity(), 4), new SourceClassLevelAtLeast(2)))
                .allMatch(ConditionBoardStabilityTest::stableInLayer4);
        assertThat(stableInLayer4(Conditions.sourcePowerAtLeast(3))).isFalse();
    }

    @Test
    @DisplayName("Whether you control a creature is board-stable, since it is not a count")
    void controlledCreatureIsStable() {
        assertThat(stableInLayer4(
                new ControlsPermanent(new PermanentIsCreaturePredicate()))).isTrue();
        assertThat(stableInLayer4(
                new ControlsAnotherPermanent(new PermanentHasKeywordPredicate(Keyword.FLYING)))).isFalse();
    }

    @Test
    @DisplayName("A condition about your opponents is as board-stable as what it asks of each of them")
    void playersMeetingKeepTheVerdict() {
        assertThat(stableInLayer4(
                Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)))).isTrue();
        assertThat(stableInLayer4(
                Conditions.anOpponent(new WayBehind()))).isFalse();
        assertThat(stableInLayer4(new PlayerMeets(
                CountScope.DEFENDING_PLAYER, false, Conditions.poisonCountersAtLeast(3)))).isFalse();
    }

    @Test
    @DisplayName("What the abilities of permanents settle is board-stable from layer 6 on")
    void abilitiesAreKnownFromLayer6On() {
        List<Condition> conditions = List.of(new SelfHasKeyword(Keyword.DEFENDER), new WayBehind(),
                new ControllerMaximumHandSizeOtherThanSeven(),
                Conditions.controlsAtLeast(3, new PermanentIsCreaturePredicate()),
                Conditions.controlsAtLeast(3, new PermanentIsModifiedPredicate()),
                new ControlsPermanent(new PermanentHasKeywordPredicate(Keyword.FLYING)),
                new ControlsPermanent(new PermanentHasProtectionFromColorPredicate(CardColor.RED)));

        assertThat(conditions).noneMatch(ConditionBoardStabilityTest::stableInLayer4);
        assertThat(conditions).allMatch(ConditionBoardStabilityTest::stableInLayer6);
    }

    @Test
    @DisplayName("A power is not board-stable in layer 6 either")
    void powerIsNotKnownInLayer6() {
        assertThat(stableInLayer6(Conditions.sourcePowerAtLeast(3))).isFalse();
    }

    @Test
    @DisplayName("Unspent mana is board-stable, since the fingerprint covers it for the card that asks")
    void unspentManaIsStable() {
        assertThat(stableInLayer4(AmountComparison.atLeast(new UnspentMana(null), 6))).isTrue();
    }

    @Test
    @DisplayName("Details the board fingerprint leaves out are not board-stable")
    void unhashedDetailsAreNotStable() {
        assertThat(stableInLayer4(new WasCast(false))).isTrue();
        assertThat(stableInLayer4(new WasCast(true))).isFalse();
        assertThat(stableInLayer4(new ControllerHasCompletedDungeon(null))).isTrue();
        assertThat(stableInLayer4(
                new ControllerHasCompletedDungeon(Dungeon.values()[0]))).isFalse();
    }

    @Test
    @DisplayName("A boost by what the finished layers decide settles power and toughness, one by a power doesn't")
    void boostsThatSettlePowerAndToughness() {
        assertThat(ConditionBoardStability.settlesPowerToughness(
                new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl()))).isTrue();
        assertThat(ConditionBoardStability.settlesPowerToughness(
                new StaticBoostEffect(1, 1, Subjects.attachedCreature()))).isTrue();
        assertThat(ConditionBoardStability.settlesPowerToughness(new ConditionalEffect(
                Conditions.sourcePowerAtLeast(3), new StaticBoostEffect(1, 1, Subjects.source())))).isFalse();
    }

    @Test
    @DisplayName("Unspent mana as an amount doesn't settle power and toughness, since the fingerprint has it for conditions alone")
    void unspentManaAsAnAmountIsNotSettled() {
        assertThat(ConditionBoardStability.settlesPowerToughness(
                new SetPowerToughnessToAmountEffect(new UnspentMana(null), new UnspentMana(null)))).isFalse();
    }
}
