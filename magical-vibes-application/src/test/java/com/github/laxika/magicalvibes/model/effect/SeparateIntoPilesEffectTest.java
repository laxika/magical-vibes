package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeparateIntoPilesEffectTest {

    @Test
    @DisplayName("Cards exiled this way can be separated by another player than the effect's controller")
    void exiledCardsSeparatedByAnotherPlayer() {
        SeparateIntoPilesEffect separate = SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE),
                Subjects.you(), "creature cards").separatedBy(Subjects.playersThisWay(StepKind.CHOOSE));

        assertThat(separate.separator()).isEqualTo(Subjects.playersThisWay(StepKind.CHOOSE));
        assertThat(separate.chooser()).isEqualTo(Subjects.you());
    }

    @Test
    @DisplayName("Permanents are always separated by the effect's controller")
    void permanentsHaveNoOtherSeparator() {
        SeparateIntoPilesEffect permanents = SeparateIntoPilesEffect.permanents(
                Subjects.controlledBy(Subjects.targetPlayer()), "permanents");

        assertThatThrownBy(() -> permanents.separatedBy(Subjects.you()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Cards in a hidden zone can't be separated into piles")
    void hiddenCardsCannotBeSeparated() {
        assertThatThrownBy(() -> SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.LOOK),
                Subjects.you(), "cards"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
