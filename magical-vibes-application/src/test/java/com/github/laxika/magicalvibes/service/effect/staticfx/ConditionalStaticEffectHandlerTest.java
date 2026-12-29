package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Coven;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which permanents {@link ConditionalStaticEffectHandler} judges a condition for. It runs for every permanent whose
 * characteristics are asked for, and a condition may ask for other permanents' characteristics in turn, so judging one
 * that can't matter makes a query's cost multiply with each such ability on the battlefield.
 */
class ConditionalStaticEffectHandlerTest {

    private static final Condition CONDITION = new Coven();

    private final ConditionEvaluationService conditions = mock(ConditionEvaluationService.class);
    private final StaticEffectSupport support = mock(StaticEffectSupport.class);
    private final StaticEffectHandlerRegistry registry = new StaticEffectHandlerRegistry();
    private final ConditionalStaticEffectHandler handler =
            new ConditionalStaticEffectHandler(conditions, registry, support);
    private final List<CardEffect> applied = new ArrayList<>();

    private GameData gd;
    private UUID controllerId;
    private Permanent source;
    private Permanent target;

    @BeforeEach
    void setUp() {
        var game = EffectHandlerTestFixtures.newTwoPlayerGameData(false);
        gd = game.gameData();
        controllerId = game.player1Id();
        source = permanent();
        target = permanent();
        registry.register(GrantKeywordEffect.class, (context, effect, accumulator) -> applied.add(effect));
        registry.register(ProtectionFromColorsEffect.class, (context, effect, accumulator) -> applied.add(effect));
    }

    private static Permanent permanent() {
        Card card = new Card();
        card.setName("Test Creature");
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    private void apply(CardEffect wrapped) {
        handler.apply(new StaticEffectContext(source, target, controllerId, true, gd),
                new ConditionalEffect(CONDITION, wrapped), new StaticBonusAccumulator());
    }

    private void subjectNamesTarget(boolean names) {
        when(support.names(any(), any(PermanentSubject.class), isNull())).thenReturn(names);
    }

    private void conditionMet(boolean met) {
        when(conditions.isMet(any(GameData.class), any(Condition.class), any())).thenReturn(met);
    }

    private void assertConditionNeverJudged() {
        verify(conditions, never()).isMet(any(GameData.class), any(Condition.class), any());
        assertThat(applied).isEmpty();
    }

    @Test
    @DisplayName("Doesn't judge the condition of an effect that changes no permanent's characteristics")
    void skipsConditionOfEffectWithoutStaticHandler() {
        apply(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.CREATURE)));

        assertConditionNeverJudged();
    }

    @Test
    @DisplayName("Doesn't judge the condition of a source-only keyword grant for another permanent")
    void skipsConditionOfSourceOnlyGrantForAnotherPermanent() {
        subjectNamesTarget(false);

        apply(new GrantKeywordEffect(Keyword.FLYING, Subjects.source()));

        assertConditionNeverJudged();
    }

    @Test
    @DisplayName("Doesn't judge the condition of the source's own protection for another permanent")
    void skipsConditionOfOwnProtectionForAnotherPermanent() {
        subjectNamesTarget(false);

        apply(new ProtectionFromColorsEffect(Set.of(CardColor.RED)));

        assertConditionNeverJudged();
    }

    @Test
    @DisplayName("Doesn't judge the condition of an equipped creature's grant for a creature it isn't attached to")
    void skipsConditionOfAttachedGrantForUnattachedCreature() {
        subjectNamesTarget(false);

        apply(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()));

        assertConditionNeverJudged();
    }

    @Test
    @DisplayName("Applies an equipped creature's grant to its host while the condition holds")
    void appliesAttachedGrantToHostWhileConditionHolds() {
        subjectNamesTarget(true);
        conditionMet(true);
        CardEffect grant = new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature());

        apply(grant);

        assertThat(applied).containsExactly(grant);
    }

    @Test
    @DisplayName("Applies nothing to the host while the condition doesn't hold")
    void appliesNothingToHostWhileConditionFails() {
        subjectNamesTarget(true);
        conditionMet(false);

        apply(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()));

        assertThat(applied).isEmpty();
    }

    @Test
    @DisplayName("Leaves a set of permanents to the wrapped effect's own handler")
    void leavesSetToWrappedEffectsHandler() {
        conditionMet(true);
        CardEffect grant = new GrantKeywordEffect(Keyword.FLYING, Subjects.otherCreaturesYouControl());

        apply(grant);

        verify(support, never()).names(any(), any(), any());
        assertThat(applied).containsExactly(grant);
    }
}
