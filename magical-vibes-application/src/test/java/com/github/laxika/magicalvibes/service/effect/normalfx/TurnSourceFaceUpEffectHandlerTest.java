package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TurnSourceFaceUpEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private GameService gameService;
    @Mock private ObjectProvider<GameService> gameServiceProvider;

    private TurnSourceFaceUpEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private StackEntry entry;
    private final TurnSourceFaceUpEffect effect = new TurnSourceFaceUpEffect(Subjects.returnedThisResolution());

    @BeforeEach
    void setUp() {
        handler = new TurnSourceFaceUpEffectHandler(subjectResolutionService, gameQueryService, gameLogService,
                gameServiceProvider);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        gd.playerIdToName.put(controllerId, "Player1");
        entry = new StackEntry(StackEntryType.INSTANT_SPELL, new Card(), controllerId, "Source", List.of(effect));
        lenient().when(gameServiceProvider.getObject()).thenReturn(gameService);
        lenient().when(gameQueryService.findPermanentController(any(), any())).thenReturn(controllerId);
    }

    private Permanent faceDown(CardType type) {
        Card card = new Card();
        card.setType(type);
        Permanent permanent = new Permanent(card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    private void named(Permanent... permanents) {
        when(subjectResolutionService.permanents(gd, entry, effect, effect.subject())).thenReturn(List.of(permanents));
    }

    @Test
    @DisplayName("Records the permanent it turned face up and its controller as a TURN_FACE_UP step")
    void recordsThePermanentTurnedFaceUp() {
        Permanent permanent = faceDown(CardType.CREATURE);
        named(permanent);
        doAnswer(invocation -> {
            permanent.turnFaceUp();
            return null;
        }).when(gameService).turnPermanentFaceUpWithoutPayingManaCost(gd, permanent);

        handler.resolve(gd, entry, effect);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.TURN_FACE_UP);
        assertThat(outcome.objectIds()).containsExactly(permanent.getId());
        assertThat(outcome.playerIds()).containsExactly(controllerId);
        assertThat(outcome.amount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Records nothing when turning it face up was prevented and it stays face down")
    void recordsNothingWhenItStaysFaceDown() {
        Permanent permanent = faceDown(CardType.CREATURE);
        named(permanent);

        handler.resolve(gd, entry, effect);

        verify(gameService).turnPermanentFaceUpWithoutPayingManaCost(gd, permanent);
        assertThat(entry.getResolutionResults().outcome(StepKind.TURN_FACE_UP).amount()).isZero();
    }

    @Test
    @DisplayName("Reveals a face-down instant or sorcery card, leaves it face down and records nothing")
    void instantOrSorceryCardStaysFaceDown() {
        Permanent permanent = faceDown(CardType.SORCERY);
        named(permanent);

        handler.resolve(gd, entry, effect);

        verify(gameService, never()).turnPermanentFaceUpWithoutPayingManaCost(any(), any());
        verify(gameLogService).appendRevealing(any(), any());
        assertThat(permanent.isFaceDown()).isTrue();
        assertThat(entry.getResolutionResults().outcome(StepKind.TURN_FACE_UP).amount()).isZero();
    }

    @Test
    @DisplayName("A permanent that is already face up can't be turned face up and isn't recorded")
    void faceUpPermanentIsNotRecorded() {
        Permanent permanent = new Permanent(new Card());
        named(permanent);

        handler.resolve(gd, entry, effect);

        verify(gameService, never()).turnPermanentFaceUpWithoutPayingManaCost(any(), any());
        assertThat(entry.getResolutionResults().outcome(StepKind.TURN_FACE_UP).amount()).isZero();
    }

    @Test
    @DisplayName("With nothing named it records an empty step, replacing an earlier turn-face-up step's outcome")
    void nothingNamedRecordsAnEmptyStep() {
        entry.recordStep(StepKind.TURN_FACE_UP, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(controllerId)));
        named();

        handler.resolve(gd, entry, effect);

        assertThat(entry.getResolutionResults().outcome(StepKind.TURN_FACE_UP).objectIds()).isEmpty();
    }
}
