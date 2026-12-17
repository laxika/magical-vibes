package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AlternateCastXValueChoiceInteractionHandlerTest {

    private static final UUID PLAYER1_ID = UUID.randomUUID();

    @Mock private MayCastHandlerService mayCastHandlerService;

    @InjectMocks
    private AlternateCastXValueChoiceInteractionHandler handler;

    private final GameData gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Player1");
    private final Player player1 = new Player(PLAYER1_ID, "Player1");

    private PendingInteraction.AlternateCastXValueChoice suspendXChoice() {
        return new PendingInteraction.AlternateCastXValueChoice(PLAYER1_ID, UUID.randomUUID(), "{X}{W}{W}", 3,
                "Choose a value for X", "Benalish Commander", "suspend", 0, 1);
    }

    @Test
    @DisplayName("Offers X from the cost's minimum up to the most its caster can pay")
    void offersFromTheMinimum() {
        assertThat(suspendXChoice().legalOptions()).isEqualTo(new InteractionOptions.NumberPick(1, 3));
    }

    @Test
    @DisplayName("Refuses an X below the cost's minimum, casting nothing")
    void refusesXBelowTheMinimum() {
        PendingInteraction.AlternateCastXValueChoice choice = suspendXChoice();

        assertThatThrownBy(() -> handler.handleAnswer(gd, player1, choice, new InteractionAnswer.NumberChosen(0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("X value must be between 1 and 3");
        verify(mayCastHandlerService, never()).completeAlternateCastXChoice(any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("Casts with an X at the cost's minimum")
    void castsWithTheMinimum() {
        PendingInteraction.AlternateCastXValueChoice choice = suspendXChoice();

        handler.handleAnswer(gd, player1, choice, new InteractionAnswer.NumberChosen(1));

        verify(mayCastHandlerService).completeAlternateCastXChoice(gd, player1, choice, 1);
    }
}
