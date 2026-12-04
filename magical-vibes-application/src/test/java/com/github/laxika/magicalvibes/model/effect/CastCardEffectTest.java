package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CastCardEffectTest {

    @Test
    @DisplayName("A cast for life names its cards and keeps the other options")
    void lifeCastKeepsTheOtherOptions() {
        CastCardEffect effect = CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .payingLifeEqualToManaValue()
                .castBy(Subjects.triggeringPlayer());

        assertThat(effect.lifeEqualToManaValue()).isTrue();
        assertThat(effect.caster()).isEqualTo(Subjects.triggeringPlayer());
        assertThat(effect.withoutPayingManaCost()).isFalse();
    }

    @Test
    @DisplayName("A cast for life can't also be free, \"play\" or \"if you don't\"")
    void lifeCastRejectsConflictingOptions() {
        CastCardEffect exiled = CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE));

        assertThatThrownBy(() -> exiled.withoutPayingItsManaCost().payingLifeEqualToManaValue())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> exiled.ifNotCast(new GainLifeEffect(1)).payingLifeEqualToManaValue())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CastCardEffect.play(Subjects.revealedThisWay()).payingLifeEqualToManaValue())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Options set after the life cast keep it")
    void withersKeepTheLifeCast() {
        CastCardEffect effect = CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .payingLifeEqualToManaValue()
                .exilingInsteadOfGraveyard();

        assertThat(effect.lifeEqualToManaValue()).isTrue();
    }
}
