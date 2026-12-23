package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GainLifeEffectHandlerTest {

    @Mock
    private LifeSupport lifeSupport;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private SubjectResolutionService subjectResolutionService;

    private final UUID controllerId = UUID.randomUUID();
    private final UUID opponentId = UUID.randomUUID();
    private final UUID thirdId = UUID.randomUUID();
    private GameData gameData;
    private StackEntry entry;
    private GainLifeEffectHandler handler;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Controller");
        Card source = new Card();
        source.setName("Seeds of Innocence");
        entry = new StackEntry(source, controllerId);
        handler = new GainLifeEffectHandler(lifeSupport, gameQueryService, amountEvaluationService,
                subjectResolutionService);
        when(lifeSupport.lifeChange(eq(gameData), any(), anyBoolean())).thenReturn(StepOutcome.NONE);
    }

    @Test
    @DisplayName("Each player's amount is evaluated with that player as its controller, and a 0 gains no life")
    void eachPlayerAmountIsEvaluatedForThatPlayer() {
        DynamicAmount amount = new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.MANA_VALUE).controlledByYou();
        GainLifeEffect effect = new GainLifeEffect(amount, Subjects.eachPlayer());
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(controllerId, opponentId, thirdId));
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(controllerId))).thenReturn(2);
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(opponentId))).thenReturn(6);
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(thirdId))).thenReturn(0);

        handler.resolve(gameData, entry, effect);

        verify(lifeSupport).applyGainLife(gameData, controllerId, 2, null, entry.getCard(), entry.getEntryType());
        verify(lifeSupport).applyGainLife(gameData, opponentId, 6, null, entry.getCard(), entry.getEntryType());
        verify(lifeSupport, never()).applyGainLife(eq(gameData), eq(thirdId), anyInt(), any(), any(), any());
    }

    @Test
    @DisplayName("Each opponent gains the same amount, evaluated once for the effect's controller")
    void eachOpponentGainsTheOnceEvaluatedAmount() {
        DynamicAmount amount = new AmountThisWay(StepKind.DESTROY);
        GainLifeEffect effect = new GainLifeEffect(amount, Subjects.eachOpponent());
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.eachOpponent()))
                .thenReturn(List.of(opponentId, thirdId));
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(controllerId))).thenReturn(3);

        handler.resolve(gameData, entry, effect);

        verify(lifeSupport).applyGainLife(gameData, opponentId, 3, null, entry.getCard(), entry.getEntryType());
        verify(lifeSupport).applyGainLife(gameData, thirdId, 3, null, entry.getCard(), entry.getEntryType());
    }

    @Test
    @DisplayName("Each target player's amount is evaluated with that player as its controller")
    void eachTargetPlayerAmountIsEvaluatedForThatPlayer() {
        DynamicAmount amount = new AmountThisWay(StepKind.DESTROY);
        GainLifeEffect effect = new GainLifeEffect(amount, Subjects.targetPlayer());
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.targetPlayer()))
                .thenReturn(List.of(controllerId, opponentId));
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(controllerId))).thenReturn(2);
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(opponentId))).thenReturn(5);

        handler.resolve(gameData, entry, effect);

        verify(lifeSupport).applyGainLife(gameData, controllerId, 2, null, entry.getCard(), entry.getEntryType());
        verify(lifeSupport).applyGainLife(gameData, opponentId, 5, null, entry.getCard(), entry.getEntryType());
    }

    @Test
    @DisplayName("With the amount for you, every target player gains the amount evaluated once for the controller")
    void amountForYouIsEvaluatedOnceForTheController() {
        DynamicAmount amount = new AmountThisWay(StepKind.DESTROY);
        GainLifeEffect effect = new GainLifeEffect(amount, Subjects.targetPlayer()).withAmountForYou();
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.targetPlayer()))
                .thenReturn(List.of(controllerId, opponentId));
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(controllerId))).thenReturn(4);

        handler.resolve(gameData, entry, effect);

        verify(amountEvaluationService).evaluate(eq(gameData), eq(amount), any());
        verify(lifeSupport).applyGainLife(gameData, controllerId, 4, null, entry.getCard(), entry.getEntryType());
        verify(lifeSupport).applyGainLife(gameData, opponentId, 4, null, entry.getCard(), entry.getEntryType());
    }

    @Test
    @DisplayName("You and that player each gain: a player who is both gains twice the amount as one event")
    void playerNamedTwiceGainsTwiceAtOnce() {
        DynamicAmount amount = new AmountThisWay(StepKind.DESTROY);
        GainLifeEffect effect = new GainLifeEffect(amount,
                Subjects.allOf(Subjects.you(), Subjects.triggeringPlayer()));
        when(subjectResolutionService.players(gameData, entry, effect, effect.player()))
                .thenReturn(List.of(controllerId));
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.you()))
                .thenReturn(List.of(controllerId));
        when(subjectResolutionService.players(gameData, entry, effect, Subjects.triggeringPlayer()))
                .thenReturn(List.of(controllerId));
        when(amountEvaluationService.evaluate(eq(gameData), eq(amount), evaluatedFor(controllerId))).thenReturn(3);

        handler.resolve(gameData, entry, effect);

        verify(lifeSupport).applyGainLife(gameData, controllerId, 6, null, entry.getCard(), entry.getEntryType());
    }

    private static AmountContext evaluatedFor(UUID playerId) {
        return argThat(context -> context != null && playerId.equals(context.controllerId()));
    }
}
