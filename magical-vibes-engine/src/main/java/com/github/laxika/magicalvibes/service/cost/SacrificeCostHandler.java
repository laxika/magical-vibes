package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

/**
 * A {@link ChosenPermanentsCostHandler} of a cost paid by sacrificing permanents the payer chooses. An activation
 * only chooses them one at a time: the permanents chosen for all its costs are sacrificed together once every cost is
 * chosen ({@link PermanentSacrificePaymentSupport#sacrifice}).
 *
 * @param <C> the cost record this handler pays
 */
public interface SacrificeCostHandler<C extends CostEffect> extends ChosenPermanentsCostHandler<C> {

    @Override
    default PermanentUse permanentUse() {
        return PermanentUse.MOVES;
    }
}
