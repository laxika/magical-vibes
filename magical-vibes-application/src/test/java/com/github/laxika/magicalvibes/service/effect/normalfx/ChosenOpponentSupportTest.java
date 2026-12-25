package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("An opponent chosen in the middle of a resolution")
class ChosenOpponentSupportTest {

    private final PlayerInputService playerInputService = mock(PlayerInputService.class);
    private final GameLogService gameLogService = mock(GameLogService.class);
    private final RecordingContinuation continuation = new RecordingContinuation();
    private ChosenOpponentSupport support;
    private GameData gameData;
    private UUID aliceId;
    private UUID bobId;
    private UUID charlieId;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<ChosenOpponentContinuation<?>> continuations = mock(ObjectProvider.class);
        when(continuations.stream()).thenAnswer(ignored -> Stream.of(continuation));
        support = new ChosenOpponentSupport(playerInputService, gameLogService, continuations);
        aliceId = UUID.randomUUID();
        bobId = UUID.randomUUID();
        charlieId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test-game", aliceId, "Alice");
        gameData.playerIds.addAll(List.of(aliceId, bobId, charlieId));
        gameData.orderedPlayerIds.addAll(List.of(aliceId, bobId, charlieId));
        gameData.playerIdToName.put(bobId, "Bob");
    }

    private static ChosenOpponentFollowUp.RememberedBySource followUp(boolean secret) {
        return new ChosenOpponentFollowUp.RememberedBySource(UUID.randomUUID(), UUID.randomUUID(), secret, null);
    }

    @Test
    @DisplayName("Two opponents are offered, and nothing goes on before the answer")
    void asksBetweenTwoOpponents() {
        var followUp = followUp(false);

        support.chooseThen(gameData, aliceId, "Source", followUp);

        verify(playerInputService).beginPlayerChoice(gameData, aliceId, List.of(bobId, charlieId),
                new PermanentChoiceContext.ChooseOpponentThen(followUp), "Source — choose an opponent.");
        assertThat(continuation.opponentId).isNull();
    }

    @Test
    @DisplayName("An opponent who left the game isn't offered, and the only one left is not asked for")
    void playersWhoLeftAreNotOffered() {
        gameData.playerIds.remove(charlieId);

        support.chooseThen(gameData, aliceId, "Source", followUp(false));

        verifyNoInteractions(playerInputService);
        assertThat(continuation.opponentId).isEqualTo(bobId);
    }

    @Test
    @DisplayName("The answer is logged and ends the way the continuation says")
    void answerIsLogged() {
        assertThat(support.complete(gameData, bobId, new PermanentChoiceContext.ChooseOpponentThen(followUp(false))))
                .isEqualTo(Epilogue.FINISH);

        ArgumentCaptor<GameLogEntry> line = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(eq(gameData), line.capture());
        assertThat(line.getValue().plainText()).isEqualTo("Bob is chosen.");
        assertThat(continuation.opponentId).isEqualTo(bobId);
    }

    @Test
    @DisplayName("A secret choice is not logged")
    void secretChoiceIsNotLogged() {
        support.complete(gameData, bobId, new PermanentChoiceContext.ChooseOpponentThen(followUp(true)));

        verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        assertThat(continuation.opponentId).isEqualTo(bobId);
    }

    private static class RecordingContinuation
            implements ChosenOpponentContinuation<ChosenOpponentFollowUp.RememberedBySource> {

        private UUID opponentId;

        @Override
        public Class<ChosenOpponentFollowUp.RememberedBySource> followUpType() {
            return ChosenOpponentFollowUp.RememberedBySource.class;
        }

        @Override
        public void continueWithOpponent(GameData gameData, UUID opponentId,
                                         ChosenOpponentFollowUp.RememberedBySource followUp) {
            this.opponentId = opponentId;
        }

        @Override
        public Epilogue epilogue() {
            return Epilogue.FINISH;
        }
    }
}
