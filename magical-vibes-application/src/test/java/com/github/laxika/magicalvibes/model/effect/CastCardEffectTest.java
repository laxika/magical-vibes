package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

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
    @Test
    @DisplayName("A cast by paying generic mana keeps that cost through the other options and isn't free")
    void paidCastKeepsItsCostThroughWithers() {
        CastCardEffect effect = CastCardEffect.of(Subjects.revealedThisWay())
                .byPayingRatherThanManaCost(1)
                .castBy(Subjects.triggeringPlayer())
                .exilingInsteadOfGraveyard();

        assertThat(effect.alternativeGenericCost()).isEqualTo(1);
        assertThat(effect.withoutPayingManaCost()).isFalse();
        assertThat(CastCardEffect.of(Subjects.revealedThisWay()).alternativeGenericCost()).isNull();
    }

    @Test
    @DisplayName("A cast by paying generic mana can't also be free, for life, \"play\", \"if you don't\" or negative")
    void paidCastRejectsConflictingOptions() {
        CastCardEffect revealed = CastCardEffect.of(Subjects.revealedThisWay());

        assertThatThrownBy(() -> revealed.withoutPayingItsManaCost().byPayingRatherThanManaCost(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> revealed.payingLifeEqualToManaValue().byPayingRatherThanManaCost(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CastCardEffect.play(Subjects.revealedThisWay()).byPayingRatherThanManaCost(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .ifNotCast(new GainLifeEffect(1)).byPayingRatherThanManaCost(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> revealed.byPayingRatherThanManaCost(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A filter judging the spell keeps that through the other options, and a plain filter judges the card")
    void spellJudgingFilterKeepsThroughWithers() {
        CastCardEffect effect = CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE),
                        new CardMaxManaValuePredicate(8))
                .ifTheSpellMatchesFilter()
                .withoutPayingItsManaCost()
                .castBy(Subjects.triggeringPlayer());

        assertThat(effect.filterJudgesSpell()).isTrue();
        assertThat(CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).filterJudgesSpell()).isFalse();
    }

    @Test
    @DisplayName("A filter judging the spell is read only for named cards")
    void spellJudgingFilterNeedsNamedCards() {
        CastCardEffect chosen = new CastCardEffect(new CardTruePredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD,
                new CardAnyOfPredicate(List.of()), false);

        assertThatThrownBy(chosen::ifTheSpellMatchesFilter).isInstanceOf(IllegalArgumentException.class);
    }
}
