package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import org.springframework.test.util.ReflectionTestUtils;

/** Gives a {@link GameQueryService} a test builds without Spring its {@link StaticAbilitiesInForce}. */
public final class StaticAbilitiesInForceWiring {

    private StaticAbilitiesInForceWiring() {
    }

    /** One that reads through {@code gameQueryService}, a mock or a real one. */
    public static StaticAbilitiesInForce over(GameQueryService gameQueryService, LayerSystemService layerSystemService,
                                              ConditionEvaluationService conditionEvaluationService) {
        StaticAbilitiesInForce staticAbilitiesInForce = new StaticAbilitiesInForce();
        ReflectionTestUtils.setField(staticAbilitiesInForce, "gameQueryService", gameQueryService);
        ReflectionTestUtils.setField(staticAbilitiesInForce, "layerSystemService", layerSystemService);
        ReflectionTestUtils.setField(staticAbilitiesInForce, "conditionEvaluationService", conditionEvaluationService);
        return staticAbilitiesInForce;
    }

    public static void wire(GameQueryService gameQueryService, LayerSystemService layerSystemService,
                            ConditionEvaluationService conditionEvaluationService) {
        ReflectionTestUtils.setField(gameQueryService, "staticAbilitiesInForce",
                over(gameQueryService, layerSystemService, conditionEvaluationService));
    }
}
