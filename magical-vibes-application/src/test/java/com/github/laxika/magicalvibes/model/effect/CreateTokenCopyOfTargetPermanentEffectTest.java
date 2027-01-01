package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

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
            CreateTokenCopyOfTargetPermanentEffect copy =
                    CreateTokenCopyOfTargetPermanentEffect.of(Subjects.thisWay(com.github.laxika.magicalvibes.model.StepKind.CHOOSE))
                            .forController(Subjects.itsChooser());

            assertThat(copy.targetSpec()).isEqualTo(TargetSpec.NONE);
            assertThatThrownBy(() -> CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .forController(Subjects.itsChooser()))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Each chooser may copy the creature they chose first, and nothing is targeted")
        void itsChooserCopiesTheirFirstChoice() {
            CreateTokenCopyOfTargetPermanentEffect copy =
                    CreateTokenCopyOfTargetPermanentEffect.of(Subjects.nthChosenByEach(1))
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
                    .except(CopyExceptions.notLegendary()
                            .alsoWithout(Set.of(ReflectEffect.class), Set.of(Keyword.SOULBOND)).alsoWithoutManaCost()
                            .alsoWithStartingLoyalty(1));

            CopyExceptions exceptions = copy.exceptions();
            assertThat(exceptions.removedSupertypes()).containsExactly(CardSupertype.LEGENDARY);
            assertThat(exceptions.withoutEffects()).containsExactly(ReflectEffect.class);
            assertThat(exceptions.withoutKeywords()).containsExactly(Keyword.SOULBOND);
            assertThat(exceptions.noManaCost()).isTrue();
            assertThat(exceptions.startingLoyalty()).isEqualTo(1);
            assertThat(copy.subject()).isEqualTo(Subjects.source());
        }

        @Test
        @DisplayName("The substitutes of a token-creation replacement don't get the copy exceptions")
        void instructionsOnlyDropTheExceptions() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                    .except(CopyExceptions.NONE.alsoWithoutManaCost()).exiledAtNextEndStep();

            CreateTokenCopyOfTargetPermanentEffect instructions = copy.instructionsOnly();

            assertThat(instructions.exceptions()).isEqualTo(CopyExceptions.NONE);
            assertThat(instructions.instructions()).isEqualTo(copy.instructions());
        }

        @Test
        @DisplayName("A colorless Eldrazi creature copy keeps being colorless once its power and toughness are measured")
        void colorlessCreatureCopyKeepsItsExceptions() {
            CopyExceptions exceptions = CopyExceptions.NONE
                    .alsoWithBasePowerToughness(new ControllerLifeTotal(), new Fixed(2))
                    .alsoACreatureOfTypes(CardSubtype.ELDRAZI)
                    .alsoColorless();

            CopyExceptions measured = exceptions.measured(amount -> amount instanceof Fixed fixed ? fixed.value() : 3);

            assertThat(measured.fixedPower()).isEqualTo(3);
            assertThat(measured.fixedToughness()).isEqualTo(2);
            assertThat(measured.colors()).isEmpty();
            assertThat(measured.cardTypes()).containsExactly(CardType.CREATURE);
            assertThat(measured.creatureTypes()).containsExactly(CardSubtype.ELDRAZI);
        }

        @Test
        @DisplayName("Colors are copied unless an exception gives others, and given colors differ from none at all")
        void colorlessDiffersFromCopiedColors() {
            assertThat(CopyExceptions.NONE.colors()).isNull();
            assertThat(CopyExceptions.NONE.alsoColorless().colors()).isEmpty();
            assertThat(CopyExceptions.ofColor(CardColor.GREEN).colors()).containsExactly(CardColor.GREEN);
        }
    }

    @Nested
    @DisplayName("What the effect does with its tokens")
    class Instructions {

        @Test
        @DisplayName("Counters are counted once as the effect resolves, and a count of none leaves them out")
        void countersAreMeasured() {
            TokenInstructions measured = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                    .enteringWithCounters(CounterType.PLUS_ONE_PLUS_ONE, new ControllerLifeTotal())
                    .enteringWithCounters(CounterType.CHARGE, new Fixed(0))
                    .instructions().measured(amount -> amount instanceof Fixed fixed ? fixed.value() : 3);

            assertThat(measured.measuredCounters()).isEqualTo(Map.of(CounterType.PLUS_ONE_PLUS_ONE, 3));
        }

        @Test
        @DisplayName("Only a token created attacking has a stated attack target")
        void statedAttackTargetNeedsAnAttackingToken() {
            TokenInstructions attacking = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                    .tappedAndAttacking(Subjects.defendingPlayer()).instructions();

            assertThat(attacking.tapped()).isTrue();
            assertThat(attacking.attackTarget().player()).isEqualTo(Subjects.defendingPlayer());
            assertThat(attacking.withAttacking(false).attackTarget()).isNull();
        }

        @Test
        @DisplayName("Tokens other players create can't enter attacking")
        void othersTokensDontAttack() {
            CreateTokenCopyOfTargetPermanentEffect copy = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                    .forController(Subjects.eachOpponent());

            assertThatThrownBy(copy::tappedAndAttacking).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
