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

    @Test
    @DisplayName("An alternative mana cost is paid for a copy of a card subject, kept by the later options")
    void alternativeManaCostIsAPaidCastOfACardSubject() {
        CopyImprintedCardAndMayCastCopyEffect copy =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                        .payingInsteadOfManaCost("{3}")
                        .losingLifeOnCast(2);

        assertThat(copy.alternativeManaCost()).isEqualTo("{3}");
        assertThat(copy.withoutPayingManaCost()).isFalse();
        assertThatThrownBy(copy::castingAnyNumber).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CopyImprintedCardAndMayCastCopyEffect().payingInsteadOfManaCost("{1}"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .payingInsteadOfManaCost(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A cost reduction is taken off a copy of a card subject and kept by the later options")
    void costReductionIsAnOptionOfACardSubject() {
        CopyImprintedCardAndMayCastCopyEffect copy =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.triggeringCardsInHand())
                        .costingLess(2)
                        .payingItsCosts();

        assertThat(copy.castCostReduction()).isEqualTo(2);
        assertThat(copy.withoutPayingManaCost()).isFalse();
        assertThatThrownBy(() -> new CopyImprintedCardAndMayCastCopyEffect().costingLess(2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CopyImprintedCardAndMayCastCopyEffect.of(Subjects.triggeringCardsInHand())
                .costingLess(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A total mana value limit is an option of a choice among the copies")
    void totalManaValueLimitNeedsAChoiceAmongTheCopies() {
        CopyImprintedCardAndMayCastCopyEffect copy =
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                        .castingAnyNumber()
                        .withTotalManaValueAtMost(6)
                        .castBy(Subjects.you());

        assertThat(copy.maxTotalManaValue()).isEqualTo(6);
        assertThatThrownBy(() -> CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .withTotalManaValueAtMost(6)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .castingAnyNumber().withTotalManaValueAtMost(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
