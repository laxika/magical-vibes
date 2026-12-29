package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandler;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Generic static handler for {@link ConditionalEffect}: evaluates the condition via
 * {@link ConditionEvaluationService} and, when met, delegates to the wrapped effect's own
 * registered static handler. Replaces the former per-condition handler classes
 * (metalcraft, controller-turn, life-threshold, …) whose class count multiplied as
 * conditions × contexts.
 */
@Component
@RequiredArgsConstructor
public class ConditionalStaticEffectHandler implements StaticEffectHandlerBean {

    private final ConditionEvaluationService conditionEvaluationService;
    private final StaticEffectHandlerRegistry registry;
    private final StaticEffectSupport support;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ConditionalEffect.class;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var conditional = (ConditionalEffect) effect;
        CardEffect wrapped = conditional.wrapped();
        StaticEffectHandler handler = registry.getHandler(wrapped);
        if (handler == null || !canReachTarget(context, wrapped)) {
            return;
        }
        if (conditionEvaluationService.isMet(context.gameData(), conditional.condition(),
                ConditionContext.forStaticEffect(context.source(), context.sourceControllerId()))) {
            handler.apply(context, wrapped, accumulator);
        }
    }

    /**
     * Whether {@code wrapped} could apply to the context's target at all, judged before the condition: this handler runs
     * for every permanent assembled, and a condition that reads the board (coven, "an opponent controls a creature with
     * flying") assembles other permanents in turn, so conditions judged for targets they can't matter to multiply. Only
     * a subject naming one permanent is judged here; a set is left to the wrapped effect's handler.
     */
    private boolean canReachTarget(StaticEffectContext context, CardEffect wrapped) {
        PermanentSubject subject = switch (wrapped) {
            case GrantKeywordEffect grant -> grant.subject();
            case RemoveKeywordEffect removal -> removal.subject();
            // Protection without a subject is the source's own.
            case ProtectionFromColorsEffect protection ->
                    protection.subject() == null ? Subjects.source() : protection.subject();
            case StaticBoostEffect boost -> boost.subject();
            case DynamicStaticBoostEffect boost -> boost.subject();
            case GrantEffectEffect grant -> grant.subject();
            case GrantActivatedAbilityEffect grant -> grant.subject();
            case GrantTriggeredAbilityEffect grant -> grant.subject();
            default -> null;
        };
        return switch (subject) {
            case PermanentSubject.Source source -> support.names(context, source, null);
            case PermanentSubject.Attached attached -> support.names(context, attached, null);
            case null, default -> true;
        };
    }
}
