package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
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
                    new ControlsPermanentCount(5, new PermanentIsEnchantmentPredicate()))).isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter combines card types and subtypes")
        void typeAndSubtypeCombinationIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new ControlsPermanentCount(2,
                    new PermanentAllOfPredicate(List.of(new PermanentIsArtifactPredicate(),
                            new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)))))))
                    .isTrue();
        }

        @Test
        @DisplayName("Is board-stable when its filter reads only who owns the permanents")
        void ownerCountIsStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new ControlsPermanentCount(3,
                    new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate())))).isTrue();
        }

        @Test
        @DisplayName("Is not board-stable when its filter counts creatures")
        void creatureCountIsNotStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(
                    new ControlsPermanentCount(3, new PermanentIsCreaturePredicate()))).isFalse();
        }

        @Test
        @DisplayName("Is not board-stable when its filter reads anything besides types and owners")
        void nonTypeFilterIsNotStable() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new ControlsPermanentCount(4,
                    new PermanentAllOfPredicate(List.of(new PermanentIsEnchantmentPredicate(),
                            new PermanentIsTokenPredicate()))))).isFalse();
        }

        @Test
        @DisplayName("Keeps its verdict under a negation")
        void negatedCountKeepsItsVerdict() {
            assertThat(ConditionBoardStability.readsOnlyFingerprintedState(new NotCondition(
                    new ControlsPermanentCount(5, new PermanentIsEnchantmentPredicate())))).isTrue();
        }
    }
}
