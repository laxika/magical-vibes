package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectHandlerBean;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code StaticAbilitiesInForce} doesn't look for a granted effect no effect on the board says it grants, so an effect
 * whose handler grants one without saying so gives an ability nobody finds.
 */
class GrantedStaticEffectTypesTest {

    /** They grant triggered abilities only, which aren't static effects. */
    private static final Set<Class<? extends CardEffect>> TRIGGERED_ONLY =
            Set.of(GrantTriggeredAbilityEffect.class, GainActivatedAbilitiesOfExiledCardsEffect.class);

    @Test
    @DisplayName("Every effect whose static handler grants a permanent a static effect names the types it grants")
    void grantingEffectsNameTheirTypes() throws NoSuchMethodException {
        JavaClasses classes = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.github.laxika.magicalvibes.service.effect.staticfx");
        Set<String> granting = classes.stream()
                .filter(type -> type.getMethodCallsFromSelf().stream().anyMatch(call ->
                        call.getTargetOwner().isEquivalentTo(StaticBonusAccumulator.class)
                                && Set.of("addGrantedEffect", "addNonAbilityEffect").contains(call.getName())))
                .map(type -> type.getName())
                .collect(Collectors.toSet());

        List<Class<?>> checked = new ArrayList<>();
        for (StaticEffectHandlerBean handler : GameTestEngineContext.get()
                .getBeansOfType(StaticEffectHandlerBean.class).values()) {
            Class<? extends CardEffect> effect = handler.handledEffect();
            if (granting.contains(handler.getClass().getName()) && !TRIGGERED_ONLY.contains(effect)) {
                checked.add(effect);
                assertThat(effect.getMethod("grantedStaticEffectTypes").getDeclaringClass())
                        .as("%s is granted by %s", effect.getSimpleName(), handler.getClass().getSimpleName())
                        .isNotEqualTo(CardEffect.class);
            }
        }
        assertThat(checked).hasSizeGreaterThan(5);
    }
}
