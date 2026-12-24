package com.github.laxika.magicalvibes.model.effect;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChooseOneEffectModeSelectionTest {

    private static final List<ChooseOneEffect.ChooseOneOption> OPTIONS = List.of(
            new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1)),
            new ChooseOneEffect.ChooseOneOption("Draw two cards", new DrawCardEffect(2)),
            new ChooseOneEffect.ChooseOneOption("Draw three cards", new DrawCardEffect(3)));

    private static List<Integer> roundTrip(ChooseOneEffect modal, List<Integer> modes) {
        return modal.selectedModes(modal.encodingOf(modes).orElseThrow()).orElseThrow();
    }

    @Test
    @DisplayName("The modes read back from an encoding are the modes chosen, whatever the modal allows")
    void encodingReadsBack() {
        assertThat(roundTrip(new ChooseOneEffect(OPTIONS), List.of(2))).containsExactly(2);
        assertThat(roundTrip(new ChooseOneEffect(OPTIONS, false, 1, 3), List.of(0, 2))).containsExactly(0, 2);
        assertThat(roundTrip(new ChooseOneEffect(OPTIONS, false, 3, 3, false, true), List.of(1, 1, 0)))
                .containsExactly(0, 1, 1);
        assertThat(roundTrip(new ChooseOneEffect(OPTIONS, false, 1, 3, false, true), List.of(1, 1)))
                .containsExactly(1, 1);
        assertThat(roundTrip(ChooseOneEffect.budgetedModes(OPTIONS, List.of(1, 2, 3), 5), List.of(2, 0, 0)))
                .containsExactly(0, 0, 2);
    }

    @Test
    @DisplayName("Too few or too many modes, or more than the budget, have no encoding")
    void illegalSelectionsHaveNoEncoding() {
        assertThat(new ChooseOneEffect(OPTIONS).encodingOf(List.of(0, 1))).isEmpty();
        assertThat(new ChooseOneEffect(OPTIONS, false, 2, 3).encodingOf(List.of(0))).isEmpty();
        assertThat(ChooseOneEffect.budgetedModes(OPTIONS, List.of(1, 2, 3), 5).encodingOf(List.of(2, 2))).isEmpty();
    }

    @Test
    @DisplayName("Repeated modes that don't fit the encoding have none")
    void selectionTooLongToEncodeHasNoEncoding() {
        ChooseOneEffect modal = new ChooseOneEffect(OPTIONS, false, 1, 100, false, true);

        assertThat(modal.encodingOf(Collections.nCopies(100, 2))).isEmpty();
    }

    @Test
    @DisplayName("A number that selects no modes is refused with the reason instead of read as a selection")
    void refusesNumbersThatSelectNothing() {
        ChooseOneEffect chooseOne = new ChooseOneEffect(OPTIONS);

        assertThat(chooseOne.selectedModes(7)).isEmpty();
        assertThat(chooseOne.checkModeSelection(7, 1)).hasValueSatisfying(
                reason -> assertThat(reason.renderPublic()).isEqualTo("Invalid mode index: 7"));
        assertThat(chooseOne.checkModeSelection(1, 1)).isEmpty();
        assertThat(new ChooseOneEffect(OPTIONS, false, 1, 3).checkModeSelection(-0b111, 2)).hasValueSatisfying(
                reason -> assertThat(reason.renderPublic()).isEqualTo("Expected between 1 and 2 modes, got 3"));
    }
}
