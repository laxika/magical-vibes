package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** {@link TriggeringPermanentMatches} as {@link ConditionEvaluationService} judges it on a resolving entry. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceTriggeringPermanentTest {

    private static final PermanentHasCountersPredicate EGG = new PermanentHasCountersPredicate(CounterType.EGG);

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private GameData gd;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
    }

    @Test
    @DisplayName("An entry that records the permanent only as it last existed is judged on that permanent")
    void judgesTheLastKnownPermanentOfTheEntry() {
        Permanent marked = new Permanent(creature());
        marked.setCounterCount(CounterType.EGG, 1);
        StackEntry entry = StackEntry.carrier(creature(), controllerId, "Xira, the Golden Sting's ability", List.of());
        entry.setTriggeringPermanent(marked);
        when(predicateEvaluationService.matchesPermanentPredicate(
                argThat((Permanent permanent) -> permanent.getId().equals(marked.getId())), eq(EGG),
                any(FilterContext.class))).thenReturn(true);

        assertThat(service.isMet(gd, new TriggeringPermanentMatches(EGG), ConditionContext.forStackEntry(entry)))
                .isTrue();
    }

    @Test
    @DisplayName("An entry with no triggering permanent doesn't meet the condition")
    void entryWithoutATriggeringPermanentIsNotMet() {
        StackEntry entry = StackEntry.carrier(creature(), controllerId, "Some ability", List.of());

        assertThat(service.isMet(gd, new TriggeringPermanentMatches(EGG), ConditionContext.forStackEntry(entry)))
                .isFalse();
    }

    private static Card creature() {
        Card card = new Card();
        card.setName("Grizzly Bears");
        card.setType(CardType.CREATURE);
        return card;
    }
}
