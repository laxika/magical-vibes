package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExileCardsEffectTest {

    @Test
    @DisplayName("A one-target exile chosen at random declares the same target, picked at random")
    void chosenAtRandomDeclaresARandomTarget() {
        ExileCardsEffect chosen = ExileCardsEffect.cards(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        ExileCardsEffect random = chosen.chosenAtRandom();

        assertThat(random.targetChosenAtRandom()).isTrue();
        assertThat(chosen.targetChosenAtRandom()).isFalse();
        assertThat(random.targetSpec().declaredTarget()).isEqualTo(chosen.targetSpec().declaredTarget());
    }

    @Test
    @DisplayName("Only an exile of exactly one target card is chosen at random")
    void onlyOneTargetCardIsChosenAtRandom() {
        assertThatThrownBy(() -> ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.DISCARD)).chosenAtRandom())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1)).chosenAtRandom())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
