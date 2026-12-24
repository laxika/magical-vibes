package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChoosePlayerEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private PlayerInputService playerInputService;
    @Mock
    private GameLogService gameLogService;

    private final UUID controllerId = UUID.randomUUID();
    private final UUID firstId = UUID.randomUUID();
    private final UUID secondId = UUID.randomUUID();
    private final ChoosePlayerEffect effect = ChoosePlayerEffect.opponent();
    private GameData gameData;
    private StackEntry entry;
    private ChoosePlayerEffectHandler handler;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Controller");
        gameData.playerIdToName.put(secondId, "Second");
        Card source = new Card();
        source.setName("Source");
        entry = new StackEntry(source, controllerId);
        handler = new ChoosePlayerEffectHandler(subjectResolutionService, playerInputService, gameLogService);
    }

    @Test
    @DisplayName("With several players the controller is asked, and the answer is recorded")
    void asksAndRecordsAnOfferedPlayer() {
        when(subjectResolutionService.players(gameData, entry, effect, effect.players()))
                .thenReturn(List.of(firstId, secondId));

        handler.resolve(gameData, entry, effect);

        verify(playerInputService).beginPlayerChoice(eq(gameData), eq(controllerId), eq(List.of(firstId, secondId)),
                any(), any(GameText.class));
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds()).isEmpty();

        var context = (PermanentChoiceContext.RecordChosenPlayer) lastPermanentChoiceContext(playerInputService);
        gameData.pendingEffectResolutionEntry = entry;
        handler.completeChoice(gameData, secondId, context);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds()).containsExactly(secondId);
        verify(gameLogService).append(eq(gameData), any());
    }

    @Test
    @DisplayName("A named chooser, not the controller, is asked to choose")
    void asksTheNamedChooser() {
        gameData.playerIds.add(firstId);
        ChoosePlayerEffect chosenByOther = new ChoosePlayerEffect(Subjects.eachPlayer(), "a player")
                .chosenBy(Subjects.triggeringPlayer());
        when(subjectResolutionService.players(gameData, entry, chosenByOther, chosenByOther.players()))
                .thenReturn(List.of(controllerId, secondId));
        when(subjectResolutionService.player(gameData, entry, chosenByOther, chosenByOther.chooser()))
                .thenReturn(firstId);

        handler.resolve(gameData, entry, chosenByOther);

        verify(playerInputService).beginPlayerChoice(eq(gameData), eq(firstId),
                eq(List.of(controllerId, secondId)), any(), any(GameText.class));
    }

    @Test
    @DisplayName("A chooser who is no longer in the game chooses nothing")
    void aGoneChooserChoosesNothing() {
        ChoosePlayerEffect chosenByOther = new ChoosePlayerEffect(Subjects.eachPlayer(), "a player")
                .chosenBy(Subjects.triggeringPlayer());
        when(subjectResolutionService.players(gameData, entry, chosenByOther, chosenByOther.players()))
                .thenReturn(List.of(controllerId, secondId));
        when(subjectResolutionService.player(gameData, entry, chosenByOther, chosenByOther.chooser()))
                .thenReturn(firstId);

        handler.resolve(gameData, entry, chosenByOther);

        verifyNoInteractions(playerInputService);
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds()).isEmpty();
    }

    @Test
    @DisplayName("A choice made with the targets fixes a lone player on the entry unasked")
    void choiceWithTargetsFixesALonePlayerUnasked() {
        ChoosePlayerEffect withTargets = new ChoosePlayerEffect(Subjects.eachPlayer(), "a player").chosenWithTargets();
        entry = new StackEntry(entry.getCard(), controllerId);
        entry.insertEffectsToResolve(0, List.of(withTargets));
        when(subjectResolutionService.players(gameData, entry, withTargets, withTargets.players()))
                .thenReturn(List.of(secondId));

        handler.announceChosenWithTargets(gameData, entry);

        verifyNoInteractions(playerInputService);
        assertThat(entry.getEffectsToResolve()).containsExactly(withTargets.fixedTo(secondId));
    }

    @Test
    @DisplayName("A choice made with the targets asks the controller and fixes the answer on the entry")
    void choiceWithTargetsAsksAndFixesTheAnswer() {
        ChoosePlayerEffect withTargets = new ChoosePlayerEffect(Subjects.eachPlayer(), "a player").chosenWithTargets();
        entry = new StackEntry(entry.getCard(), controllerId);
        entry.insertEffectsToResolve(0, List.of(withTargets));
        when(subjectResolutionService.players(gameData, entry, withTargets, withTargets.players()))
                .thenReturn(List.of(controllerId, secondId));

        handler.announceChosenWithTargets(gameData, entry);

        verify(playerInputService).beginPlayerChoice(eq(gameData), eq(controllerId),
                eq(List.of(controllerId, secondId)), any(), any(GameText.class));
        var context = (PermanentChoiceContext.ChosenWithTargetsPlayer) lastPermanentChoiceContext(playerInputService);
        handler.checkChosenWithTargets(context);

        handler.completeChosenWithTargets(gameData, secondId, context);

        assertThat(entry.getEffectsToResolve()).containsExactly(withTargets.fixedTo(secondId));
        verify(gameLogService).append(eq(gameData), any());
    }

    @Test
    @DisplayName("An answer to a choice made with the targets is refused once the choice left the ability")
    void choiceWithTargetsRefusedOnceGone() {
        ChoosePlayerEffect withTargets = new ChoosePlayerEffect(Subjects.eachPlayer(), "a player").chosenWithTargets();
        entry = new StackEntry(entry.getCard(), controllerId);
        var context = new PermanentChoiceContext.ChosenWithTargetsPlayer(entry, withTargets,
                List.of(controllerId, secondId));

        assertThatThrownBy(() -> handler.checkChosenWithTargets(context))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The choice is no longer part of the ability");
    }

    @Test
    @DisplayName("A choice made as the effect resolves is not asked when the ability is put on the stack")
    void resolutionTimeChoiceIsNotAnnounced() {
        entry = new StackEntry(entry.getCard(), controllerId);
        entry.insertEffectsToResolve(0, List.of(effect));

        handler.announceChosenWithTargets(gameData, entry);

        verifyNoInteractions(subjectResolutionService, playerInputService);
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
    }
}
