package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect.Part;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrawDiscardAndConniveEffectHandlerTest {

    @Mock
    private PlayerInteractionSupport playerInteractionSupport;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private PlayerInputService playerInputService;
    @Mock
    private SimultaneousCounterSupport simultaneousCounterSupport;
    @InjectMocks
    private DrawDiscardAndConniveEffectHandler handler;

    private final UUID playerId = UUID.randomUUID();
    private final UUID conniverId = UUID.randomUUID();
    private GameData gd;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Alice");
        when(subjectResolutionService.permanentIds(any(), any(), any(), any())).thenReturn(List.of(conniverId));
        when(subjectResolutionService.controllerNowOrLast(any(), any(), any(), any())).thenReturn(playerId);
    }

    private StackEntry resolving(DrawDiscardAndConniveEffect connive) {
        Card card = new Card();
        card.setName("Test");
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, playerId, "Test", List.of(connive));
    }

    @Test
    @DisplayName("A permanent that would connive 0 doesn't connive: nothing is drawn and no step follows (CR 701.50e)")
    void conniveZeroIsNoConnive() {
        var connive = new DrawDiscardAndConniveEffect(new Fixed(0), Subjects.named(conniverId));
        when(amountEvaluationService.evaluate(any(), any(), any())).thenReturn(0);
        StackEntry entry = resolving(connive);

        handler.resolve(gd, entry, connive);

        assertThat(entry.getEffectsToResolve()).containsExactly(connive);
        verifyNoInteractions(playerInteractionSupport);
    }

    @Test
    @DisplayName("The discards are a step of the connive's own, and the counters for them follow it")
    void discardsAreCountedByTheirStep() {
        var discards = new DrawDiscardAndConniveEffect(new Fixed(2), Subjects.named(conniverId), Part.DISCARDS);
        when(amountEvaluationService.evaluate(any(), any(), any())).thenReturn(2);
        gd.playerHands.put(playerId, List.of(new Card(), new Card(), new Card()));
        StackEntry entry = resolving(discards);
        entry.setResolvingEffectIndex(0);
        entry.recordStep(StepKind.DISCARD, StepOutcome.ofAmount(3, List.of(playerId)));

        handler.resolve(gd, entry, discards);

        assertThat(entry.getEffectsToResolve()).containsExactly(discards,
                new DrawDiscardAndConniveEffect(new Fixed(2), Subjects.named(conniverId), Part.COUNTERS));
        assertThat(entry.getResolutionResults().outcome(StepKind.DISCARD)).isEqualTo(StepOutcome.NONE);
        verify(playerInteractionSupport).resolveDiscardCards(gd, playerId, 2);
    }
}
