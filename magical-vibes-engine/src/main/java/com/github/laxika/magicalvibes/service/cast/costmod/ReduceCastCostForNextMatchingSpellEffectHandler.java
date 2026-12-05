package com.github.laxika.magicalvibes.service.cast.costmod;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.service.cast.CostModificationContext;
import com.github.laxika.magicalvibes.service.cast.CostModificationHandlerBean;
import com.github.laxika.magicalvibes.service.cast.CostModificationSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class ReduceCastCostForNextMatchingSpellEffectHandler implements CostModificationHandlerBean {

    private final ReduceCastCostForMatchingSpellsEffectHandler matchingSpellsHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReduceCastCostForNextMatchingSpellEffect.class;
    }

    /**
     * The reduction, or with {@code costsMore} the increase, for the spell of the player whose next matching spell it
     * waits for (the effect's source controller here: the player its duration is measured from).
     */
    @Override
    public int modifyCost(CostModificationContext context, CardEffect effect, CostModificationSource source) {
        var next = (ReduceCastCostForNextMatchingSpellEffect) effect;
        int reduction = matchingSpellsHandler.modifyCost(context,
                new ReduceCastCostForMatchingSpellsEffect(
                        next.predicate(), next.amount(), CostModificationScope.SELF,
                        Set.of(), false, next.faceDownOnly()), source);
        return next.costsMore() ? -reduction : reduction;
    }

    /**
     * The change applies to the spell's total cost, so it also changes an alternate cost such as dash (CR 601.2f: the
     * alternative cost plus increases and minus reductions).
     */
    @Override
    public int modifyAlternateCost(CostModificationContext context, CardEffect effect,
                                   CostModificationSource source) {
        return modifyCost(context, effect, source);
    }
}
