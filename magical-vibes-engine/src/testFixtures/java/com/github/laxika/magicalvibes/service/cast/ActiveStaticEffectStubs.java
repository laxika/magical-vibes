package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.battlefield.TriggerCounts;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifiers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForceWiring;
import com.github.laxika.magicalvibes.service.combat.CombatTaxes;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.util.List;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * Gives a mocked {@link GameQueryService} a real {@link StaticAbilitiesInForce} over it, so static abilities are read as
 * the application reads them. No permanent is granted an ability, and none has lost its own, unless a test stubs it
 * ({@code hasLostPrintedAbilities}). The other services it hands out ({@link CastGrants}, {@link CombatTaxes},
 * {@link DamageModifiers}, {@link CounterReplacements}, {@link ProtectionRules}, {@link TriggerCounts}) are mocks: a
 * test stubs what it needs of them.
 */
public final class ActiveStaticEffectStubs {

    private ActiveStaticEffectStubs() {
    }

    /** As {@link #stub(GameQueryService, ConditionEvaluationService)}, its conditions judged for real over the mocks. */
    public static void stub(GameQueryService gameQueryService, PredicateEvaluationService predicateEvaluationService) {
        stub(gameQueryService, new ConditionEvaluationService(gameQueryService, predicateEvaluationService));
    }

    public static void stub(GameQueryService gameQueryService, ConditionEvaluationService conditionEvaluationService) {
        StaticAbilitiesInForce staticAbilitiesInForce = StaticAbilitiesInForceWiring.over(gameQueryService,
                Mockito.mock(LayerSystemService.class), conditionEvaluationService);
        // Stubbed without calling the mock, which may answer already.
        lenient().doReturn(staticAbilitiesInForce).when(gameQueryService).staticAbilitiesInForce();
        lenient().doReturn(Mockito.mock(CastGrants.class)).when(gameQueryService).castGrants();
        lenient().doReturn(Mockito.mock(TriggerCounts.class)).when(gameQueryService).triggerCounts();
        lenient().doReturn(Mockito.mock(ProtectionRules.class)).when(gameQueryService).protectionRules();
        lenient().doReturn(Mockito.mock(CounterReplacements.class)).when(gameQueryService).counterReplacements();
        lenient().doReturn(Mockito.mock(DamageModifiers.class)).when(gameQueryService).damageModifiers();
        lenient().doReturn(Mockito.mock(CombatTaxes.class)).when(gameQueryService).combatTaxes();
        lenient().doReturn(GameQueryService.StaticBonus.NONE).when(gameQueryService).computeStaticBonus(any(), any());
        lenient().doAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get())
                .when(gameQueryService).withQueryScope(any(GameData.class), any());
        lenient().doAnswer(invocation -> invocation.getArgument(2)).when(gameQueryService)
                .asTextChanged(any(GameData.class), any(Permanent.class), ArgumentMatchers.<List<CardEffect>>any());
    }
}
