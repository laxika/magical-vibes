package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.BoostBySharedCreatureTypeEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * What {@link BoostBySharedCreatureTypeEffectHandler} counts, and which permanents it asks the board-wide creature
 * question about: it compares every creature with every permanent, so asking it about each one makes a large board's
 * queries take minutes.
 */
class BoostBySharedCreatureTypeEffectHandlerTest {

    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final PredicateEvaluationService predicates = mock(PredicateEvaluationService.class);
    private final StaticEffectSupport support =
            new StaticEffectSupport(gameQueryService, mock(AmountEvaluationService.class));
    private final BoostBySharedCreatureTypeEffectHandler handler = new BoostBySharedCreatureTypeEffectHandler(support);

    private GameData gd;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        var game = EffectHandlerTestFixtures.newTwoPlayerGameData(false);
        gd = game.gameData();
        controllerId = game.player1Id();
        ReflectionTestUtils.setField(support, "predicateEvaluationService", predicates);
        when(predicates.recursionSafeCreatureSubtypes(any())).thenAnswer(invocation ->
                GameQueryService.permanentCreatureSubtypes(invocation.getArgument(0)));
        when(predicates.matchesStaticFilter(any(), any(), any())).thenReturn(true);
    }

    private Permanent add(CardType type, CardSubtype... subtypes) {
        Card card = new Card();
        card.setName("Test Permanent");
        card.setType(type);
        card.setSubtypes(List.of(subtypes));
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(controllerId).add(permanent);
        return permanent;
    }

    private StaticBonusAccumulator boostOf(Permanent target) {
        Permanent source = add(CardType.ARTIFACT);
        StaticBonusAccumulator accumulator = new StaticBonusAccumulator();
        handler.apply(new StaticEffectContext(source, target, controllerId, true, gd),
                new BoostBySharedCreatureTypeEffect(), accumulator);
        return accumulator;
    }

    @Test
    @DisplayName("Gives +1/+1 for each other creature that shares a creature type")
    void countsOtherCreaturesSharingAType() {
        Permanent target = add(CardType.CREATURE, CardSubtype.SAPROLING);
        add(CardType.CREATURE, CardSubtype.SAPROLING);
        add(CardType.CREATURE, CardSubtype.SAPROLING, CardSubtype.GOBLIN);
        add(CardType.CREATURE, CardSubtype.GOBLIN);

        StaticBonusAccumulator bonus = boostOf(target);

        assertThat(bonus.getPower()).isEqualTo(2);
        assertThat(bonus.getToughness()).isEqualTo(2);
    }

    @Test
    @DisplayName("Doesn't ask whether a permanent sharing no creature type is a creature")
    void skipsCreatureQuestionForUnrelatedPermanents() {
        Permanent target = add(CardType.CREATURE, CardSubtype.SAPROLING);
        Permanent forest = add(CardType.LAND, CardSubtype.FOREST);
        Permanent kindred = add(CardType.ENCHANTMENT, CardSubtype.SAPROLING);

        assertThat(boostOf(target).getPower()).isZero();

        verify(gameQueryService, never()).hasSelfBecomeCreatureEffect(any(), same(forest));
        verify(gameQueryService).hasSelfBecomeCreatureEffect(any(), same(kindred));
    }
}
