package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiUtilsTest {

    private static final RegisterDelayedStepTriggerEffect PUT_EXILED_INTO_HAND_AT_END_STEP =
            RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.endStep(ActivePlayer.YOU),
                    new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)));

    @Nested
    @DisplayName("withDrawsDelayedFromOwnLibrary")
    class WithDrawsDelayedFromOwnLibrary {

        @Test
        @DisplayName("Reads the cards exiled from your own library and put into a hand later as a draw for you")
        void readsOwnTopCardsPutIntoHandLaterAsADraw() {
            List<CardEffect> effects = List.of(ExileTopCardOfOwnLibraryEffect.of(Subjects.you()).exiledFaceDown(),
                    PUT_EXILED_INTO_HAND_AT_END_STEP);

            List<CardEffect> read = AiUtils.withDrawsDelayedFromOwnLibrary(effects);

            assertThat(read).hasSize(3);
            assertThat(AiUtils.drawsForController(read.get(2))).isTrue();
            assertThat(((DrawCardEffect) read.get(2)).amount())
                    .isEqualTo(ExileTopCardOfOwnLibraryEffect.of(Subjects.you()).count());
        }

        @Test
        @DisplayName("Reads no draw when the exiled cards come from another player's library")
        void readsNoDrawForAnotherPlayersLibrary() {
            List<CardEffect> effects = List.of(ExileTopCardOfOwnLibraryEffect.of(Subjects.targetPlayer()),
                    PUT_EXILED_INTO_HAND_AT_END_STEP);

            assertThat(AiUtils.withDrawsDelayedFromOwnLibrary(effects)).containsExactlyElementsOf(effects);
        }

        @Test
        @DisplayName("Reads no draw for a delayed ability with no earlier exile from your library")
        void readsNoDrawWithoutAnOwnLibraryExile() {
            List<CardEffect> effects = List.of(PUT_EXILED_INTO_HAND_AT_END_STEP);

            assertThat(AiUtils.withDrawsDelayedFromOwnLibrary(effects)).containsExactlyElementsOf(effects);
        }
    }
}
