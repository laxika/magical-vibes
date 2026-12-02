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
    @DisplayName("One card from your graveyard is its own activation path; two or more share the several-card path")
    void oneAndSeveralFromYourGraveyardSplitTheExactCount() {
        assertThat(ExileCardsFromGraveyardCost.one(CardType.CREATURE).oneFromYourGraveyard()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.one(CardType.CREATURE).severalFromYourGraveyard()).isFalse();
        assertThat(new ExileCardsFromGraveyardCost(2, null).severalFromYourGraveyard()).isTrue();
        assertThat(new ExileCardsFromGraveyardCost(2, null).oneFromYourGraveyard()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.fromSingleGraveyard(1, null, null).oneFromYourGraveyard()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.one(CardType.CREATURE).consumedGraveyardCardCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("A one-card rider and imprint are read back, and only one card from your graveyard takes them")
    void ridersBelongToOneCardFromYourGraveyard() {
        ExileCardsFromGraveyardCost backFromTheBrink = ExileCardsFromGraveyardCost.one(CardType.CREATURE)
                .with(ExileCardsFromGraveyardCost.OneCardRider.PAY_ITS_MANA_COST).imprinting();

        assertThat(backFromTheBrink.payExiledCardManaCost()).isTrue();
        assertThat(backFromTheBrink.imprintOnSource()).isTrue();
        assertThat(backFromTheBrink.trackExiledPower()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.one(CardType.CREATURE)
                .with(ExileCardsFromGraveyardCost.OneCardRider.X_IS_ITS_POWER).trackExiledPower()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.oneOf(CardType.INSTANT, CardType.SORCERY)
                .with(ExileCardsFromGraveyardCost.OneCardRider.X_IS_ITS_MANA_VALUE).trackExiledManaValue()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.one(CardType.ARTIFACT)
                .with(ExileCardsFromGraveyardCost.OneCardRider.ITS_MANA_VALUE_IS_X).manaValueEqualsX()).isTrue();
        assertThatThrownBy(() -> new ExileCardsFromGraveyardCost(2, null).imprinting())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExileCardsFromGraveyardCost.fromSingleGraveyard(1, null, null)
                .with(ExileCardsFromGraveyardCost.OneCardRider.PAY_ITS_MANA_COST))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExileCardsFromGraveyardCost.x()
                .with(ExileCardsFromGraveyardCost.OneCardRider.X_IS_ITS_POWER))
                .isInstanceOf(IllegalArgumentException.class);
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
