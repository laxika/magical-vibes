package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExileTopCardOfOwnLibraryEffectHandlerTest {

    @Mock
    private ExileService exileService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private GameQueryService gameQueryService;
    @InjectMocks
    private ExileTopCardOfOwnLibraryEffectHandler handler;

    private GameData gd;
    private UUID drawerId;
    private UUID opponentId;
    private UUID sourcePermanentId;
    private Card top;
    private Card next;

    @BeforeEach
    void setUp() {
        drawerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        sourcePermanentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", drawerId, "Drawer");
        gd.playerIdToName.put(opponentId, "Opponent");
        top = new Card();
        top.setName("Top");
        next = new Card();
        next.setName("Next");
        gd.playerDecks.put(opponentId, new ArrayList<>(List.of(top, next)));
    }

    private static ExileTopCardOfOwnLibraryEffect sharedFateExile() {
        return ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.playersThisWay(StepKind.CHOOSE))
                .exiledFaceDown()
                .exiledBy(Subjects.triggeringPlayer())
                .lookedAtByExiler();
    }

    private StackEntry resolve(ExileTopCardOfOwnLibraryEffect effect, UUID exilerId) {
        StackEntry entry = TestStackDoor.triggered(new Card(), drawerId, "Replacement",
                new ArrayList<>(List.of(effect)), 0, sourcePermanentId);
        when(amountEvaluationService.evaluate(any(), any(), any())).thenReturn(1);
        when(subjectResolutionService.players(gd, entry, effect, effect.player())).thenReturn(List.of(opponentId));
        if (effect.exiler() != null) {
            when(subjectResolutionService.player(gd, entry, effect, effect.exiler())).thenReturn(exilerId);
        }
        handler.resolve(gd, entry, effect);
        return entry;
    }

    @Nested
    @DisplayName("A face-down exile from another player's library by an exiler")
    class ByAnExiler {

        @Test
        @DisplayName("Exiles that library's top card face down with the source, the exiler recorded as who exiled it")
        void exilesTheTopCardRecordingTheExiler() {
            StackEntry entry = resolve(sharedFateExile(), drawerId);

            verify(exileService).exileCardFaceDown(gd, opponentId, top, sourcePermanentId, drawerId);
            assertThat(gd.playerDecks.get(opponentId)).containsExactly(next);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(top.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).playerIds()).containsExactly(opponentId);
        }

        @Test
        @DisplayName("Lets the exiler, and nobody else, look at the card for as long as it stays exiled")
        void exilerMayLookAtTheCard() {
            resolve(sharedFateExile(), drawerId);

            assertThat(gd.exileLookViewers(top.getId())).containsExactly(drawerId);
        }

        @Test
        @DisplayName("Grants no look without the option")
        void noLookWithoutTheOption() {
            resolve(ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.playersThisWay(StepKind.CHOOSE))
                    .exiledFaceDown().exiledBy(Subjects.triggeringPlayer()), drawerId);

            assertThat(gd.exileLookViewers(top.getId())).isEmpty();
        }

        @Test
        @DisplayName("Exiles nothing when the exiler is gone")
        void nothingWithoutAnExiler() {
            ExileTopCardOfOwnLibraryEffect effect = sharedFateExile();
            StackEntry entry = TestStackDoor.triggered(new Card(), drawerId, "Replacement",
                    new ArrayList<>(List.of(effect)), 0, sourcePermanentId);
            when(amountEvaluationService.evaluate(any(), any(), any())).thenReturn(1);
            when(subjectResolutionService.player(gd, entry, effect, effect.exiler())).thenReturn(null);

            handler.resolve(gd, entry, effect);

            verify(exileService, never()).exileCardFaceDown(any(), any(), any(), any(), any());
            assertThat(gd.playerDecks.get(opponentId)).containsExactly(top, next);
        }
    }

    @Test
    @DisplayName("Without an exiler each library's owner exiles its top card face down, nobody allowed to look")
    void ownerExilesWithoutAnExiler() {
        resolve(ExileTopCardOfOwnLibraryEffect.of(Subjects.playersThisWay(StepKind.CHOOSE)).exiledFaceDown(), null);

        verify(exileService).exileCardFaceDown(gd, opponentId, top, null, opponentId);
        assertThat(gd.exileLookViewers(top.getId())).isEmpty();
    }

    @Test
    @DisplayName("Only a face-down exile is looked at by permission")
    void lookNeedsAFaceDownExile() {
        assertThatThrownBy(() -> ExileTopCardOfOwnLibraryEffect.of(Subjects.you()).lookedAtByExiler())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
