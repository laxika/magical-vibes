package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExileCardFromHandCostTest {

    @Test
    @DisplayName("Only the constructors' count is an exact count; the any-number form is not")
    void exactCountIsTheConstructorsForm() {
        assertThat(new ExileCardFromHandCost().exactCount()).isTrue();
        assertThat(new ExileCardFromHandCost(null, null, 2).exactCount()).isTrue();
        ExileCardFromHandCost anyNumber = ExileCardFromHandCost.anyNumber(new CardColorPredicate(CardColor.BLUE), 2);
        assertThat(anyNumber.exactCount()).isFalse();
        assertThat(anyNumber.anyNumberForm()).isTrue();
        assertThat(anyNumber.genericReductionPerCard()).isEqualTo(2);
        assertThat(anyNumber.exilesPaidCards()).isTrue();
    }

    @Test
    @DisplayName("Only the any-number form reduces the cost, and only an exact count imprints")
    void componentsBelongToTheirForm() {
        assertThatThrownBy(() -> new ExileCardFromHandCost(null, null, 1, false,
                ExileCardFromHandCost.Form.EXACTLY, 2, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ExileCardFromHandCost(null, null, Integer.MAX_VALUE, true,
                ExileCardFromHandCost.Form.ANY_NUMBER, 2, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExileCardFromHandCost.anyNumber(null, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An activated ability or echo can't pay the any-number form")
    void activationAndEchoRefuseTheAnyNumberForm() {
        ExileCardFromHandCost anyNumber = ExileCardFromHandCost.anyNumber(null, 2);

        assertThatThrownBy(() -> new ActivatedAbility(false, null, List.of(anyNumber), "test"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EchoEffect(anyNumber)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PayEchoCost(anyNumber)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new ActivatedAbility(false, null, List.of(new ExileCardFromHandCost()), "test").getEffects())
                .hasSize(1);
    }
}
