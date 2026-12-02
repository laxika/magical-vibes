package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SacrificePermanentCostTest {

    private final PermanentPredicate creature = new PermanentIsCreaturePredicate();

    @Test
    @DisplayName("Every count form is paid as a group, apart from the exact counts")
    void countFormsArePaidAsAGroup() {
        assertThat(SacrificePermanentCost.anyNumber(creature).multiple()).isTrue();
        assertThat(SacrificePermanentCost.x(creature).multiple()).isTrue();
        assertThat(SacrificePermanentCost.all(creature).multiple()).isTrue();
        assertThat(SacrificePermanentCost.halfRoundedUp(creature).multiple()).isTrue();
        assertThat(SacrificePermanentCost.anyNumber(creature).exactCount()).isFalse();
        assertThat(SacrificePermanentCost.creature().exactCount()).isTrue();
    }

    @Test
    @DisplayName("Half of the matching permanents is rounded up")
    void halfRoundsUp() {
        SacrificePermanentCost half = SacrificePermanentCost.halfRoundedUp(new PermanentIsLandPredicate());

        assertThat(half.halfOf(0)).isZero();
        assertThat(half.halfOf(3)).isEqualTo(2);
        assertThat(half.halfOf(4)).isEqualTo(2);
    }

    @Test
    @DisplayName("A count form is no single chosen creature, so it tracks no sacrificed card")
    void countFormsTrackNoSingleCard() {
        SacrificePermanentCost anyNumber = SacrificePermanentCost.anyNumber(creature).trackingPower();

        assertThat(anyNumber.sacrificesChosenCreature()).isFalse();
        assertThat(anyNumber.tracksSacrificedCard()).isFalse();
        assertThat(anyNumber.tracksSacrificedValue()).isFalse();
    }

    @Test
    @DisplayName("The X and all forms offer no permanent to choose for a spell's sacrifice id")
    void xAndAllHaveNoConsumedFilter() {
        assertThat(SacrificePermanentCost.x(creature).consumedPermanentFilter()).isNull();
        assertThat(SacrificePermanentCost.all(creature).consumedPermanentFilter()).isNull();
        assertThat(SacrificePermanentCost.anyNumber(creature).consumedPermanentFilter()).isSameAs(creature);
        assertThat(SacrificePermanentCost.halfRoundedUp(creature).consumedPermanentFilter()).isSameAs(creature);
    }

    @Test
    @DisplayName("A form refuses the riders it can't pay")
    void formsRefuseUnsupportedRiders() {
        assertThatThrownBy(() -> SacrificePermanentCost.x(creature).trackingPower())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SacrificePermanentCost.all(creature).trackingDistinctCardTypes())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SacrificePermanentCost.halfRoundedUp(creature).excludingSource())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SacrificePermanentCost.anyNumber(creature).trackingManaValue())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A ransom refuses a sacrifice count form")
    void ransomRefusesCountForms() {
        assertThatThrownBy(() -> new UnlessPaysEffect(Subjects.you(), SacrificePermanentCost.anyNumber(creature),
                new GainLifeEffect(1), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
