package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.effect.DrawUpToNCardsEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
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
import java.util.UUID;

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

    /** Who answers a choice while one player may control another (CR 724.5). */
    @Nested
    @DisplayName("isRespondingFor")
    class IsRespondingFor {

        private final UUID aiId = UUID.randomUUID();
        private final UUID otherId = UUID.randomUUID();
        private final GameData gameData = new GameData(UUID.randomUUID(), "responding", aiId, "AI");

        private void control(UUID controllerId, UUID controlledId) {
            gameData.controlPlayer("Test", null, controllerId, controlledId, Duration.PERMANENT, false);
        }

        @Test
        @DisplayName("Answers its own choices and no other player's without control")
        void answersOwnChoicesOnly() {
            assertThat(AiUtils.isRespondingFor(gameData, aiId, aiId)).isTrue();
            assertThat(AiUtils.isRespondingFor(gameData, aiId, otherId)).isFalse();
            assertThat(AiUtils.isRespondingFor(gameData, aiId, null)).isFalse();
        }

        @Test
        @DisplayName("Answers the choices of a player it controls as well as its own")
        void controllerAnswersControlledPlayersChoices() {
            control(aiId, otherId);

            assertThat(AiUtils.isRespondingFor(gameData, aiId, otherId)).isTrue();
            assertThat(AiUtils.isRespondingFor(gameData, aiId, aiId)).isTrue();
        }

        @Test
        @DisplayName("Answers none of its own choices while another player controls it")
        void controlledPlayerAnswersNothing() {
            control(otherId, aiId);

            assertThat(AiUtils.isRespondingFor(gameData, aiId, aiId)).isFalse();
            assertThat(AiUtils.isRespondingFor(gameData, aiId, otherId)).isFalse();
        }

        @Test
        @DisplayName("Answers its own choices while it controls itself")
        void selfControlledPlayerAnswersOwnChoices() {
            control(aiId, aiId);

            assertThat(AiUtils.isRespondingFor(gameData, aiId, aiId)).isTrue();
        }
    }

    @Test
    @DisplayName("Combat damage is still to come until the last damage of the combat damage step is dealt")
    void combatDamageStillToComeUntilRegularDamageIsDealt() {
        GameData gameData = new GameData(java.util.UUID.randomUUID(), "test", java.util.UUID.randomUUID(), "Alice");
        gameData.currentStep = com.github.laxika.magicalvibes.model.TurnStep.DECLARE_BLOCKERS;
        assertThat(AiUtils.combatDamageStillToCome(gameData)).isTrue();

        gameData.currentStep = com.github.laxika.magicalvibes.model.TurnStep.COMBAT_DAMAGE;
        assertThat(AiUtils.combatDamageStillToCome(gameData)).isFalse();

        gameData.combatRecords.firstStrikeStepComplete = true;
        assertThat(AiUtils.combatDamageStillToCome(gameData)).isTrue();
    }

    @Test
    @DisplayName("\"Each player draws up to three cards\", run player by player, is read as a draw by all of them")
    void drawOfSeesThroughARunForEachPlayer() {
        assertThat(AiUtils.drawOf(DrawUpToNCardsEffect.eachInTurn(3, Subjects.eachPlayer())))
                .isEqualTo(new DrawUpToNCardsEffect(3, Subjects.eachPlayer()));
    }

    @Test
    @DisplayName("Completing targets passes over one without a legal partner, and leaves the choice alone when none fit")
    void completeLegalTargetsPassesOverADeadEnd() {
        UUID loner = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        java.util.function.Predicate<List<UUID>> legal = ids -> ids.size() < 2 || !ids.contains(loner);

        List<UUID> chosen = new java.util.ArrayList<>();
        assertThat(AiUtils.completeLegalTargets(List.of(loner, first, second), 2, chosen, legal)).isTrue();
        assertThat(chosen).containsExactly(first, second);

        List<UUID> stuck = new java.util.ArrayList<>(List.of(loner));
        assertThat(AiUtils.completeLegalTargets(List.of(first, second), 2, stuck, legal)).isFalse();
        assertThat(stuck).containsExactly(loner);
    }
}
