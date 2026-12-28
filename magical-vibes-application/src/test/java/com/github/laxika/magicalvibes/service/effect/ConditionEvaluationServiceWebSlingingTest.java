package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.CastUsingWebSlinging;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** {@link CastUsingWebSlinging} as {@link ConditionEvaluationService} judges it on the entering permanent. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceWebSlingingTest {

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
    @DisplayName("A permanent cast by returning a creature for web-slinging, its own or a granted one, meets it")
    void castUsingWebSlingingIsMet() {
        Permanent spider = castPermanent();
        spider.setAlternativeCost(AlternativeCostKind.OTHER);
        spider.setGrantedAlternativeCost(true);
        spider.setWebSlingingReturnedCreatureManaValue(2);

        assertThat(service.isMet(gd, new CastUsingWebSlinging(), ConditionContext.forPermanent(spider, controllerId)))
                .isTrue();
    }

    @Test
    @DisplayName("Another alternative cost isn't web-slinging")
    void otherAlternativeCostIsNotMet() {
        Permanent spider = castPermanent();
        spider.setAlternativeCost(AlternativeCostKind.OTHER);

        assertThat(service.isMet(gd, new CastUsingWebSlinging(), ConditionContext.forPermanent(spider, controllerId)))
                .isFalse();
    }

    @Test
    @DisplayName("A copy that wasn't cast wasn't cast using web-slinging")
    void uncastCopyIsNotMet() {
        Permanent copy = new Permanent(creature());
        copy.setWebSlingingReturnedCreatureManaValue(2);

        assertThat(service.isMet(gd, new CastUsingWebSlinging(), ConditionContext.forPermanent(copy, controllerId)))
                .isFalse();
    }

    private static Permanent castPermanent() {
        Permanent permanent = new Permanent(creature());
        permanent.setCast(true);
        return permanent;
    }

    private static Card creature() {
        Card card = new Card();
        card.setName("Scarlet Spider, Ben Reilly");
        card.setType(CardType.CREATURE);
        return card;
    }
}
