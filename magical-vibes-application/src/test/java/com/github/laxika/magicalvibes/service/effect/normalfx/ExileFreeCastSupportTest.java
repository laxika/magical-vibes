package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.l.LovestruckBeast;
import com.github.laxika.magicalvibes.cards.r.ReidaneGodOfTheWorthy;
import com.github.laxika.magicalvibes.cards.v.ValakutAwakening;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExileFreeCastSupportTest {

    @Nested
    @DisplayName("Whether a free cast picks a modal double-faced card's face before anything else")
    class CastsModalBackFaceWithoutMode {

        @Test
        @DisplayName("A modal double-faced card with a spell back face and no face-choice mode picks its face first")
        void spellBackFaceWithoutModePicksFaceFirst() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ReidaneGodOfTheWorthy())).isTrue();
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ValentinDeanOfTheVein())).isTrue();
        }

        @Test
        @DisplayName("A modal double-faced card whose spell chooses its face as a mode doesn't")
        void faceChoiceModeChoosesTheFace() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new FlamescrollCelebrant())).isFalse();
        }

        @Test
        @DisplayName("A modal double-faced card whose back face is a land doesn't")
        void landBackFaceIsNotCast() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new ValakutAwakening())).isFalse();
        }

        @Test
        @DisplayName("An adventurer card isn't a modal double-faced card")
        void adventurerCardIsNotModalDoubleFaced() {
            assertThat(ExileFreeCastSupport.castsModalBackFaceWithoutMode(new LovestruckBeast())).isFalse();
        }
    }
}
