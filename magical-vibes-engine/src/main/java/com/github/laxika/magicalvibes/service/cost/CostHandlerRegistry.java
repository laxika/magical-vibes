package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.CostEffect;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the {@link CostHandler} of a cost by the cost's class, for every caller that pays costs: the spell cast, the
 * activation and the resolution cost payment. Each cost type has at most one handler.
 */
@Component
public class CostHandlerRegistry {

    private final Map<Class<?>, CostHandler<?>> handlers = new HashMap<>();

    public CostHandlerRegistry(List<CostHandler<?>> handlers) {
        for (CostHandler<?> handler : handlers) {
            CostHandler<?> previous = this.handlers.put(handler.costType(), handler);
            if (previous != null) {
                throw new IllegalStateException("Two cost handlers for " + handler.costType().getSimpleName() + ": "
                        + previous.getClass().getSimpleName() + " and " + handler.getClass().getSimpleName());
            }
        }
    }

    /** The handler of {@code cost}'s type, if it has one. */
    @SuppressWarnings("unchecked")
    public <C extends CostEffect> Optional<CostHandler<C>> find(C cost) {
        return Optional.ofNullable((CostHandler<C>) handlers.get(cost.getClass()));
    }

    /**
     * The handler of {@code cost}'s type.
     *
     * @throws IllegalStateException when the type has no handler
     */
    public <C extends CostEffect> CostHandler<C> handlerFor(C cost) {
        return find(cost).orElseThrow(() -> new IllegalStateException(
                "No cost handler for " + cost.getClass().getSimpleName()));
    }
}
