package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExileCardsFromGraveyardCostTest {

    @Test
    @DisplayName("Only an exact count from the payer's own graveyard is the fixed-count payment")
    void exactFromYourGraveyardIsTheFixedCount() {
        assertThat(new ExileCardsFromGraveyardCost(2, null).exactFromYourGraveyard()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.fromSingleGraveyard(2, CardType.CREATURE).exactCount()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.fromSingleGraveyard(2, CardType.CREATURE).exactFromYourGraveyard())
                .isFalse();
        assertThat(ExileCardsFromGraveyardCost.x().exactFromYourGraveyard()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.all().exactFromYourGraveyard()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.anyNumber(new CardTypePredicate(CardType.CREATURE), 2)
                .exactFromYourGraveyard()).isFalse();
    }

    @Test
    @DisplayName("Only an exact count reports a fixed number of consumed graveyard cards")
    void onlyExactCountsReportConsumedCards() {
        assertThat(new ExileCardsFromGraveyardCost(3, CardType.CREATURE).consumedGraveyardCardCount()).isEqualTo(3);
        assertThat(ExileCardsFromGraveyardCost.fromSingleGraveyard(2, CardType.CREATURE).consumedGraveyardCardCount())
                .isEqualTo(2);
        assertThat(ExileCardsFromGraveyardCost.x(CardType.CREATURE).consumedGraveyardCardCount()).isZero();
        assertThat(ExileCardsFromGraveyardCost.x(CardType.CREATURE).consumedGraveyardCardType())
                .isEqualTo(CardType.CREATURE);
        assertThat(ExileCardsFromGraveyardCost.all().consumedGraveyardCardCount()).isZero();
        assertThat(ExileCardsFromGraveyardCost.upTo(1, new CardTypePredicate(CardType.CREATURE), 0)
                .consumedGraveyardCardCount()).isZero();
    }

    @Test
    @DisplayName("The any-number form keeps its maximum and its per-card reduction")
    void anyNumberKeepsMaximumAndReduction() {
        ExileCardsFromGraveyardCost upToOne = ExileCardsFromGraveyardCost.upTo(
                1, new CardTypePredicate(CardType.CREATURE), 0);
        ExileCardsFromGraveyardCost anyNumber = ExileCardsFromGraveyardCost.anyNumber(
                new CardTypePredicate(CardType.CREATURE), 2);

        assertThat(upToOne.maxCards()).isEqualTo(1);
        assertThat(anyNumber.maxCards()).isEqualTo(Integer.MAX_VALUE);
        assertThat(anyNumber.genericReductionPerCard()).isEqualTo(2);
    }

    @Test
    @DisplayName("A form refuses the components it can't pay")
    void formsRefuseUnsupportedComponents() {
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(1, null, null, false, true,
                ExileCardsFromGraveyardCost.Form.X, false, false, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(2, null, null, false, false,
                ExileCardsFromGraveyardCost.Form.EXACTLY, false, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(2, null, null, false, false,
                ExileCardsFromGraveyardCost.Form.EXACTLY, false, false, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(1, CardType.CREATURE, null, false, false,
                ExileCardsFromGraveyardCost.Form.ALL, false, false, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExileCardsFromGraveyardCost.upTo(-1, null, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
