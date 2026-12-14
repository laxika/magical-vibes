package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateTokenCopyOfTargetPermanentEffectTest {

    @Nested
    @DisplayName("A copy of the effect's own source")
    class SourceCopy {

        @Test
        @DisplayName("Declares no target and still resolves when another target of its entry became illegal")
        void declaresNoTarget() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy();

            assertThat(copy.targetSpec()).isEqualTo(TargetSpec.NONE);
            assertThat(copy.resolvesWhenTargetIllegal()).isTrue();
        }

        @Test
        @DisplayName("Created by a target player, it declares that player as its target")
        void targetPlayerCreatorIsTheTarget() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .forController(Subjects.targetPlayer());

            assertThat(copy.targetSpec().admits(TargetPredicate.Kind.PLAYER)).isTrue();
            assertThat(copy.targetSpec().admits(TargetPredicate.Kind.PERMANENT)).isFalse();
            assertThat(copy.resolvesWhenTargetIllegal()).isFalse();
        }

        @Test
        @DisplayName("Each opponent creating it declares no target")
        void eachOpponentCreatorIsNoTarget() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .forController(Subjects.eachOpponent());

            assertThat(copy.targetSpec()).isEqualTo(TargetSpec.NONE);
        }

        @Test
        @DisplayName("Each permanent's chooser creates a copy only of what was chosen this way")
        void itsChooserCopiesOnlyWhatWasChosen() {
            CreateTokenCopyOfTargetPermanentEffect copy = new CreateTokenCopyOfTargetPermanentEffect()
                    .withSubject(Subjects.thisWay(com.github.laxika.magicalvibes.model.StepKind.CHOOSE))
                    .forController(Subjects.itsChooser());

            assertThat(copy.targetSpec()).isEqualTo(TargetSpec.NONE);
            assertThatThrownBy(() -> CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .forController(Subjects.itsChooser()))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Each chooser may copy the creature they chose first, and nothing is targeted")
        void itsChooserCopiesTheirFirstChoice() {
            CreateTokenCopyOfTargetPermanentEffect copy = new CreateTokenCopyOfTargetPermanentEffect()
                    .withSubject(Subjects.nthChosenByEach(1))
                    .forController(Subjects.itsChooser());

            assertThat(copy.targetSpec()).isEqualTo(TargetSpec.NONE);
        }
    }

    @Nested
    @DisplayName("Copy exceptions and measured counters")
    class Exceptions {

        @Test
        @DisplayName("Withers keep the exceptions set before them")
        void withersKeepEachOther() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .withoutManaCost()
                    .withStartingLoyalty(1)
                    .without(Set.of(ReflectEffect.class), Set.of(Keyword.SOULBOND))
                    .notLegendary();

            assertThat(copy.exceptions()).isEqualTo(new CreateTokenCopyOfTargetPermanentEffect.CopyExceptions(
                    true, 1, Set.of(ReflectEffect.class), Set.of(Keyword.SOULBOND)));
            assertThat(copy.removeLegendary()).isTrue();
            assertThat(copy.subject()).isEqualTo(Subjects.source());
        }

        @Test
        @DisplayName("The substitutes of a token-creation replacement don't get the copy exceptions")
        void instructionsOnlyDropTheExceptions() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .withoutManaCost().exiledAtNextEndStep();

            CreateTokenCopyOfTargetPermanentEffect instructions = copy.instructionsOnly();

            assertThat(instructions.exceptions().isNone()).isTrue();
            assertThat(instructions.exileAtEndStep()).isTrue();
        }

        @Test
        @DisplayName("A colorless Eldrazi creature copy keeps being colorless once its power and toughness are measured")
        void colorlessCreatureCopyKeepsItsExceptions() {
            CreateTokenCopyOfTargetPermanentEffect copy = new CreateTokenCopyOfTargetPermanentEffect()
                    .withPowerToughness(new Fixed(1), new Fixed(2))
                    .ofTypes(com.github.laxika.magicalvibes.model.CardSubtype.ELDRAZI)
                    .colorless();

            CreateTokenCopyOfTargetPermanentEffect measured = copy.withMeasuredPowerToughness(3, 4);

            assertThat(measured.exceptions().colorless()).isTrue();
            assertThat(measured.exceptions().measuresPowerToughness()).isFalse();
            assertThat(measured.powerOverride()).isEqualTo(3);
            assertThat(measured.toughnessOverride()).isEqualTo(4);
            assertThat(measured.additionalTypes())
                    .containsExactly(com.github.laxika.magicalvibes.model.CardType.CREATURE);
            assertThat(measured.replaceCardTypes()).isTrue();
            assertThat(measured.creatureSubtypeOverride())
                    .containsExactly(com.github.laxika.magicalvibes.model.CardSubtype.ELDRAZI);
        }

        @Test
        @DisplayName("Measured counters are added to the fixed ones the tokens enter with")
        void measuredCountersAddToTheFixedOnes() {
            CreateTokenCopyOfTargetPermanentEffect copy = new CreateTokenCopyOfTargetPermanentEffect(
                    List.of(), Set.of(), null, null, Map.of(CounterType.PLUS_ONE_PLUS_ONE, 1))
                    .enteringWithCounters(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2));

            CreateTokenCopyOfTargetPermanentEffect measured =
                    copy.withMeasuredCounters(Map.of(CounterType.PLUS_ONE_PLUS_ONE, 2));

            assertThat(measured.initialCounters()).isEqualTo(Map.of(CounterType.PLUS_ONE_PLUS_ONE, 3));
            assertThat(measured.dynamicInitialCounters()).isEmpty();
        }
    }
}
