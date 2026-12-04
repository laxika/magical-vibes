package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CopyImprintedCardAndMayCastCopyEffectTest {

    @Test
    @DisplayName("Casting the copies if able keeps the card subject and the other caster")
    void castIfAbleKeepsTheOtherOptions() {
        CopyImprintedCardAndMayCastCopyEffect effect =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                        .castBy(Subjects.triggeringPlayer())
                        .castingIfAble();

        assertThat(effect.castIfAble()).isTrue();
        assertThat(effect.caster()).isEqualTo(Subjects.triggeringPlayer());
        assertThat(effect.withoutPayingManaCost()).isTrue();
    }

    @Test
    @DisplayName("Casting the copies if able is free and never a choice of at most N copies")
    void castIfAbleRejectsPaidCastsAndChoices() {
        CopyImprintedCardAndMayCastCopyEffect copy =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE));

        assertThatThrownBy(() -> copy.payingItsCosts().castingIfAble())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> copy.castingAnyNumber().castingIfAble())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> copy.losingLifeOnCast(2).castingIfAble())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("The imprinted-card form takes no other caster and no if-able cast")
    void imprintedFormRejectsSubjectOnlyOptions() {
        CopyImprintedCardAndMayCastCopyEffect imprinted = new CopyImprintedCardAndMayCastCopyEffect();

        assertThatThrownBy(() -> imprinted.castBy(Subjects.triggeringPlayer()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(imprinted::castingIfAble)
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A caster that declares a target is rejected")
    void targetedCasterRejected() {
        CopyImprintedCardAndMayCastCopyEffect copy =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE));

        assertThatThrownBy(() -> copy.castBy(Subjects.targetPlayer()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
