package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.w.WintersChill;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SourceControllerDrawsCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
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

    @Nested
    @DisplayName("Doing something to each target unless its controller pays")
    class ForEachTargetUnlessPays {

        @Test
        @DisplayName("Returning each target to its owner's hand unless its controller pays is removal aimed at the opponent")
        void bounceEachTargetUnlessPaidIsRemoval() {
            UnlessPaysEffect bounce = UnlessPaysEffect.forEach(Subjects.target(),
                    Subjects.controllerOf(Subjects.target()), new SourceControllerDrawsCost(1), ReturnToHandEffect::new)
                    .payingTogether();

            assertThat(classifier.classify(null, bounce, UUID.randomUUID())).isEqualTo(TargetPolarity.HARMFUL_REMOVAL);
        }

        @Test
        @DisplayName("Winter's Chill, whose {1} payment prevents the damage of the creature instead, is removal")
        void destroyedAtEndOfCombatUnlessPaidIsRemoval() {
            assertThat(classifier.classifyCard(null, new WintersChill(), UUID.randomUUID()))
                    .isEqualTo(TargetPolarity.HARMFUL_REMOVAL);
        }
    }

    @Nested
    @DisplayName("Redirecting damage")
    class Redirecting {

        private TargetPolarity polarity(RedirectDamageEffect redirection) {
            return classifier.classify(null, redirection, UUID.randomUUID());
        }

        @Test
        @DisplayName("What is dealt the damage instead is chosen like a target of damage")
        void destinationIsADamageTarget() {
            assertThat(polarity(RedirectDamageEffect.to(Subjects.target()).dealtTo(Subjects.source()).next(1)))
                    .isEqualTo(TargetPolarity.HARMFUL_DAMAGE);
            assertThat(polarity(RedirectDamageEffect.toAnyTarget().dealtTo(Subjects.you()).byChosenSource().next(2)))
                    .isEqualTo(TargetPolarity.HARMFUL_DAMAGE);
        }

        @Test
        @DisplayName("The creature that takes all of the player's permanents' damage is one of the player's own")
        void gatheringDestinationIsBeneficial() {
            assertThat(polarity(RedirectDamageEffect.to(Subjects.target())
                    .dealtTo(Subjects.permanentsYouControl(), Subjects.you()))).isEqualTo(TargetPolarity.BENEFICIAL);
        }

        @Test
        @DisplayName("What is spared the damage is helped")
        void protectedTargetIsBeneficial() {
            assertThat(polarity(RedirectDamageEffect.to(Subjects.you()).dealtTo(Subjects.target()).byChosenSource()
                    .onlyNextTime())).isEqualTo(TargetPolarity.BENEFICIAL);
        }

        @Test
        @DisplayName("What would deal the damage is an opponent's")
        void dealerIsHarmful() {
            assertThat(polarity(RedirectDamageEffect.toItsController().by(Subjects.target())))
                    .isEqualTo(TargetPolarity.HARMFUL);
        }

        @Test
        @DisplayName("A redirection that targets nothing has no polarity")
        void untargetedHasNone() {
            assertThat(polarity(RedirectDamageEffect.toItsController().dealtTo(Subjects.you()).onlyNextTime())).isNull();
        }
    }
}
