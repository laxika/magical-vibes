package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InteractionStateTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    private final InteractionState state = new InteractionState();

    @Nested
    @DisplayName("beginInteractionAhead")
    class BeginInteractionAhead {

        @Test
        @DisplayName("Begins the interaction when none is active, suspending nothing")
        void beginsWhenNothingIsActive() {
            PendingInteraction question = question("Add {U}?");

            state.beginInteractionAhead(question);

            assertThat(state.activeInteraction()).isEqualTo(question);
            assertThat(state.hasSuspendedInteraction()).isFalse();
        }

        @Test
        @DisplayName("Suspends the active interaction, which returns with its decision identity once the new one ends")
        void suspendsTheActiveInteractionUntilTheNewOneEnds() {
            PendingInteraction payment = new PendingInteraction.MayAbilityChoice(PLAYER_ID, GameText.plain("Pay {U}?"), "{U}");
            state.beginInteraction(payment);
            UUID paymentDecisionId = state.activeDecisionId();
            PendingInteraction question = question("Add {U}?");

            state.beginInteractionAhead(question);

            assertThat(state.activeInteraction()).isEqualTo(question);
            assertThat(state.activeDecisionId()).isNotEqualTo(paymentDecisionId);
            state.clearAwaitingInput();
            assertThat(state.resumeSuspendedInteraction()).isTrue();
            assertThat(state.activeInteraction()).isEqualTo(payment);
            assertThat(state.activeDecisionId()).isEqualTo(paymentDecisionId);
        }

        @Test
        @DisplayName("Inside an open nested-prompt window, suspends the window's interaction only once")
        void suspendsOnceInsideANestedPromptWindow() {
            PendingInteraction payment = new PendingInteraction.MayAbilityChoice(PLAYER_ID, GameText.plain("Pay {U}?"), "{U}");
            state.beginInteraction(payment);
            state.openNestedPromptWindow();

            state.beginInteractionAhead(question("Add {U}?"));
            state.closeNestedPromptWindow();

            state.clearAwaitingInput();
            assertThat(state.resumeSuspendedInteraction()).isTrue();
            assertThat(state.activeInteraction()).isEqualTo(payment);
            assertThat(state.hasSuspendedInteraction()).isFalse();
        }

        @Test
        @DisplayName("Questions begun ahead of each other are answered last-begun first, then the first one returns")
        void stacksQuestionsBegunAheadOfEachOther() {
            PendingInteraction first = question("First Snowfall: add {U}?");
            PendingInteraction second = question("Second Snowfall: add {U}?");
            state.beginInteractionAhead(first);

            state.beginInteractionAhead(second);

            assertThat(state.activeInteraction()).isEqualTo(second);
            state.clearAwaitingInput();
            assertThat(state.resumeSuspendedInteraction()).isTrue();
            assertThat(state.activeInteraction()).isEqualTo(first);
            assertThat(state.hasSuspendedInteraction()).isFalse();
        }
    }

    private static PendingInteraction question(String description) {
        return new PendingInteraction.MayAbilityChoice(PLAYER_ID, GameText.plain(description), null);
    }
}
