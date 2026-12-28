package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RulesEventPipelineTest {

    @Mock
    private TriggerIndex triggerIndex;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @InjectMocks
    private RulesEventPipeline pipeline;

    @Test
    @DisplayName("The abilities that see a permanent enter are found inside one query scope")
    void enteringObserversFoundInOneQueryScope() {
        UUID controllerId = UUID.randomUUID();
        GameData gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        Card card = new Card();
        card.setName("Squirrel");
        card.setType(CardType.CREATURE);
        card.setOwnerId(controllerId);
        Permanent entering = new Permanent(card);
        AtomicBoolean inScope = new AtomicBoolean();
        AtomicBoolean scannedInScope = new AtomicBoolean();
        when(permanentRemovalService.snapshotEffectivePermanentCard(gd, entering)).thenReturn(card);
        when(gameQueryService.withQueryScope(same(gd), any())).thenAnswer(invocation -> {
            inScope.set(true);
            try {
                return invocation.<Supplier<?>>getArgument(1).get();
            } finally {
                inScope.set(false);
            }
        });
        when(triggerIndex.observerCandidates(same(gd), any(), any())).thenAnswer(invocation -> {
            scannedInScope.set(inScope.get());
            return List.of();
        });

        pipeline.triggerEnteringObservers(gd, entering, controllerId);

        assertThat(scannedInScope).isTrue();
        verify(gameQueryService, times(1)).withQueryScope(same(gd), any());
    }
}
