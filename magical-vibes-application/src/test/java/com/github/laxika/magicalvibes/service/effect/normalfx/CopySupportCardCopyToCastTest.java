package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.r.RimrockKnight;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link CopySupport#createCardCopyToCast}: a copy of a card to be cast keeps a modal double-faced card's back face, so
 * its caster may choose either face (CR 712.8b).
 */
class CopySupportCardCopyToCastTest {

    private final CopySupport copySupport = new CopySupport();

    @Test
    @DisplayName("A copy of a modal double-faced card keeps its back face")
    void modalDoubleFacedCopyKeepsItsBackFace() {
        Card valentin = new ValentinDeanOfTheVein();

        Card copy = copySupport.createCardCopyToCast(valentin);

        assertThat(copy.getId()).isNotEqualTo(valentin.getId());
        assertThat(copy.isModalDoubleFaced()).isTrue();
        assertThat(copy.getBackFaceCard()).isSameAs(valentin.getBackFaceCard());
    }

    @Test
    @DisplayName("A copy of a card that isn't modal double-faced gets no back face")
    void otherCopyGetsNoBackFace() {
        Card copy = copySupport.createCardCopyToCast(new RimrockKnight());

        assertThat(copy.isModalDoubleFaced()).isFalse();
        assertThat(copy.getBackFaceCard()).isNull();
    }
}
