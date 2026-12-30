package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Cost: exile one permanent you control matching {@code filter}. As an activation cost the activator chooses it as the
 * ability is activated. As an additional cost to cast a spell ("As an additional cost to cast this spell, exile a
 * creature you control" — Necrotic Fumes) the cast names it in the cost's {@code CostPayment} and it is exiled
 * before mana is paid, always linked to the spell's card (Fear of Abduction's "cards exiled with it") and with its last
 * characteristics kept for the spell's effects (Soul Exchange); the tracking components are for activation costs.
 *
 * @param filter the permanents that may be exiled
 * @param description human-readable cost description used in prompts
 * @param excludeSource when true, the ability's own source cannot be exiled
 * @param trackExiledManaValue when true, the exiled permanent's mana value is snapshotted into
 *                             the ability's xValue at payment
 * @param trackWithSource when true, cards exiled for this cost are tracked with the ability's source
 * @param trackExiledCard when true, the exact exiled card is snapshotted for a later effect
 */
public record ExilePermanentCost(PermanentPredicate filter, @RulesTextLabel String description, boolean excludeSource,
                                 boolean trackExiledManaValue, boolean trackWithSource,
                                 boolean trackExiledCard) implements CostEffect {

    public ExilePermanentCost(PermanentPredicate filter, String description) {
        this(filter, description, true, false, false, false);
    }

    public ExilePermanentCost(PermanentPredicate filter, String description, boolean excludeSource) {
        this(filter, description, excludeSource, false, false, false);
    }

    public ExilePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                              boolean trackExiledManaValue) {
        this(filter, description, excludeSource, trackExiledManaValue, false, false);
    }

    public ExilePermanentCost(PermanentPredicate filter, String description, boolean excludeSource,
                              boolean trackExiledManaValue, boolean trackWithSource) {
        this(filter, description, excludeSource, trackExiledManaValue, trackWithSource, false);
    }

    @Override
    public boolean tracksExiledCard() {
        return trackExiledCard;
    }

    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return filter;
    }

    @Override
    public boolean tracksChosenPermanents() {
        return true;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanent(CostAction.EXILE_PERMANENT, "Exile " + description);
    }
}
