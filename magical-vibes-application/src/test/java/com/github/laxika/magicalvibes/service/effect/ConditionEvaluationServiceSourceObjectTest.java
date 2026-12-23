package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

/** How {@link ConditionEvaluationService} finds the object a condition's source is. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceSourceObjectTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private GameData gd;
    private UUID controllerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        controllerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        for (UUID playerId : List.of(controllerId, opponentId)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerBattlefields.put(playerId, new ArrayList<>());
            gd.playerGraveyards.put(playerId, new ArrayList<>());
        }
    }

    @Test
    @DisplayName("A condition's permanent filter is told which permanent the source is, not only its card")
    void filterKnowsTheSourcePermanent() {
        Permanent source = new Permanent(new Card());
        gd.playerBattlefields.get(controllerId).add(source);

        service.isMet(gd, new ControlsPermanent(new PermanentIsSourceCardPredicate()),
                ConditionContext.forPermanent(source, controllerId));

        ArgumentCaptor<FilterContext> context = ArgumentCaptor.forClass(FilterContext.class);
        verify(predicateEvaluationService, atLeastOnce()).matchesPermanentPredicate(any(Permanent.class),
                eq(new PermanentIsSourceCardPredicate()), context.capture());
        assertThat(context.getValue().sourcePermanentId()).isEqualTo(source.getId());
    }

    @Test
    @DisplayName("\"In your graveyard\" isn't met by the source's card in an opponent's graveyard")
    void yourGraveyardIsNotAnOpponents() {
        Card card = new Card();
        gd.playerGraveyards.get(opponentId).add(card);
        ConditionContext context = ConditionContext.forStackEntry(
                StackEntry.carrier(card, controllerId, "Some ability", List.of()));

        assertThat(service.isMet(gd, SourceCardInGraveyard.yours(), context)).isFalse();
        assertThat(service.isMet(gd, new SourceCardInGraveyard(), context)).isTrue();

        gd.playerGraveyards.get(opponentId).clear();
        gd.playerGraveyards.get(controllerId).add(card);
        assertThat(service.isMet(gd, SourceCardInGraveyard.yours(), context)).isTrue();
    }
}
