package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChoosePermanentsEffectHandlerTest {

    private static final PlayerSubject CHOSEN_PLAYER = Subjects.playersThisWay(StepKind.CHOOSE);

    @Mock private GameQueryService gameQueryService;
    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private PlayerInputService playerInputService;
    @Mock private GameLogService gameLogService;
    @Mock private EquipSupport equipSupport;
    @Mock private ValidTargetService validTargetService;

    private ChoosePermanentsEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        handler = new ChoosePermanentsEffectHandler(gameQueryService, subjectResolutionService,
                amountEvaluationService, playerInputService, gameLogService, equipSupport, validTargetService);
        controllerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        gd.playerIdToName.put(controllerId, "Player1");
        gd.playerIdToName.put(opponentId, "Player2");
    }

    private static Permanent land(String name) {
        Card card = new Card();
        card.setName(name);
        return new Permanent(card);
    }

    private StackEntry entry(CardEffect effect) {
        Card card = new Card();
        card.setName("Demonic Hordes");
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, "ability", List.of(effect));
    }

    /** "Sacrifice a land of an opponent's choice": the opponent chosen by an earlier step picks one of yours. */
    private static ChoosePermanentsEffect landOfAnOpponentsChoice() {
        return ChoosePermanentsEffect.exactly(1,
                        Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()), "a land")
                .chosenBy(CHOSEN_PLAYER)
                .toBeSacrificedBy(Subjects.you());
    }

    @Test
    @DisplayName("The player an earlier step chose picks among the sacrificer's lands that could be sacrificed")
    void chosenPlayerPicksAmongTheSacrificersSacrificeableLands() {
        Permanent first = land("Swamp");
        Permanent second = land("Island");
        Permanent unsacrificeable = land("Plains");
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(first, second, unsacrificeable));
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        for (Permanent land : List.of(first, second, unsacrificeable)) {
            when(gameQueryService.findPermanentController(gd, land.getId())).thenReturn(controllerId);
            when(gameQueryService.cantBeChosenToSacrifice(gd, land)).thenReturn(land == unsacrificeable);
        }
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        verify(playerInputService).beginPermanentChoice(eq(gd), eq(opponentId),
                eq(List.of(first.getId(), second.getId())), any(PermanentChoiceContext.class), anyString());
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds())
                .as("the earlier choice stands until this one is made")
                .containsExactly(opponentId);
    }

    @Test
    @DisplayName("A lone sacrificeable land is chosen unasked and replaces the earlier choice")
    void loneLandIsChosenUnasked() {
        Permanent only = land("Swamp");
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates())).thenReturn(List.of(only));
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        when(gameQueryService.findPermanentController(gd, only.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(),
                any(PermanentChoiceContext.class), anyString());
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).containsExactly(only.getId());
    }

    @Test
    @DisplayName("With no land to choose, the step records that nothing was chosen")
    void nothingToChooseRecordsAnEmptyStep() {
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates())).thenReturn(List.of());
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.CHOOSE);
        assertThat(outcome.objectIds()).isEmpty();
        assertThat(outcome.playerIds()).isEmpty();
    }

    @Test
    @DisplayName("A choice to sacrifice names its sacrificer only as one choice to sacrifice")
    void sacrificerNeedsASacrificeChoice() {
        ChoosePermanentsEffect plain = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature");

        assertThat(plain.toBeSacrificedBy(Subjects.you()).sacrificingPlayer()).isEqualTo(Subjects.you());
        assertThat(plain.toSacrifice().sacrificingPlayer()).isEqualTo(Subjects.you());
        assertThat(plain.chosenBy(CHOSEN_PLAYER).toSacrifice().sacrificingPlayer()).isEqualTo(CHOSEN_PLAYER);
        assertThatThrownBy(() -> new ChoosePermanentsEffect(
                        plain.candidates(), plain.minimum(), plain.maximum(), null, "a creature", null, false, null,
                        null, null, null, false, false, Subjects.you(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
