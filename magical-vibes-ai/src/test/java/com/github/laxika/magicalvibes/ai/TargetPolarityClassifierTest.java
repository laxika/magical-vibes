package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TargetPolarityClassifier")
class TargetPolarityClassifierTest {

    private final TargetPolarityClassifier classifier = new TargetPolarityClassifier(null);

    @Nested
    @DisplayName("Tapping permanents")
    class Tapping {

        @Test
        @DisplayName("Tapping a target permanent aims at the opponent")
        void tapTargetIsHarmful() {
            assertThat(classifier.classify(null, new TapPermanentsEffect(Subjects.target()), UUID.randomUUID()))
                    .isEqualTo(TargetPolarity.HARMFUL);
        }

        @Test
        @DisplayName("Tapping each of several targets aims at the opponent")
        void tapAllTargetsIsHarmful() {
            assertThat(classifier.classify(null, new TapPermanentsEffect(Subjects.allTargets()), UUID.randomUUID()))
                    .isEqualTo(TargetPolarity.HARMFUL);
        }

        @Test
        @DisplayName("Tapping the source targets nothing, so it has no polarity")
        void tapSourceHasNoPolarity() {
            assertThat(classifier.classify(null, new TapPermanentsEffect(Subjects.source()), UUID.randomUUID()))
                    .isNull();
        }
    }
}
