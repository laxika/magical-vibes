package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PutCountersEffectTest {

    @Test
    @DisplayName("Counters each chooser puts go on what a choice step chose")
    void eachChooserPlacesOnWhatWasChosen() {
        PutCountersEffect effect = new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.DOOM)
                .placedByEachChooser();

        assertThat(effect.placer()).isEqualTo(PutCountersEffect.Placer.EACH_CHOOSER);
    }

    @Test
    @DisplayName("Counters each chooser puts are refused on a subject no choice step names")
    void eachChooserIsRefusedWithoutAChoiceStep() {
        assertThatThrownBy(() -> new PutCountersEffect(Subjects.thisWay(StepKind.DEAL_DAMAGE), CounterType.DOOM)
                .placedByEachChooser())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PutCountersEffect.onSelf(CounterType.DOOM).placedByEachChooser())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Counters each controller puts are refused on a target")
    void eachControllerIsRefusedOnATarget() {
        assertThatThrownBy(() -> new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE).placedByEachController())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An amount worked out for each permanent needs a set, or counters each controller or chooser puts")
    void amountForEachPermanentNeedsASetOrEachPlacer() {
        assertThatThrownBy(() -> new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE)
                .evaluatedForEach())
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE)
                .placedByEachController().evaluatedForEach().amountForEachRecipient()).isTrue();
        assertThat(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE)
                .placedByEachChooser().evaluatedForEach().amountForEachRecipient()).isTrue();
    }

    @Test
    @DisplayName("Without a placer the effect's controller puts the counters")
    void controllerPlacesByDefault() {
        assertThat(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE).placer())
                .isEqualTo(PutCountersEffect.Placer.CONTROLLER);
    }
}
