package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ChoiceContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * Pays one type of cost, the same way whatever it is paid for: a spell's additional cost, an activated ability's cost
 * or a cost a resolving effect asks for ({@link CostPurpose}). The handler owns the payment action, which is the action
 * every payment of the cost takes (the zone move, its events, its replacements), and batches the events of a payment
 * that moves several objects at once into the one event the rules see ("discard your hand" is one discard of all its
 * cards). It never decides when the cost is paid, how its objects are chosen (announced with a cast, prompted one at a
 * time, chosen unasked when there is no choice) or where the abilities its payment triggers wait: those belong to its
 * caller, which defers them until the spell or ability is on the stack (CR 601.2i, 602.2i, 603.3).
 *
 * <p>Every handler is a Spring {@code @Component}; {@link CostHandlerRegistry} looks one up by the cost's class.
 *
 * @param <C> the cost record this handler pays
 */
public interface CostHandler<C extends CostEffect> {

    /** The cost record this handler pays. */
    Class<C> costType();

    /**
     * Whether {@code payer} could pay {@code cost} in full now, with the X it is paid for (CR 118.3); a cost that takes
     * none of the objects it names (an empty hand discarded) can be paid.
     */
    boolean canPay(CostContext context, C cost, int xValue);

    /**
     * Whether {@code payer} could pay {@code cost} in full now with some X they could announce for it, for a cast not
     * announced yet (CR 601.2b).
     */
    default boolean canPayWithSomeX(CostContext context, C cost) {
        return canPay(context, cost, 0);
    }

    /**
     * How many cards paying {@code cost} must move out of the payer's hand or a graveyard, each a different one of its
     * {@link #candidates}; 0 for a cost that moves none or can be paid with none.
     */
    default int cardsTaken(C cost, int xValue) {
        return 0;
    }

    /**
     * The objects that could be chosen to pay {@code cost}, every one of them, for the caller to offer, choose among or
     * validate a choice against. A cost that chooses no object returns {@link CostObjects#NONE}.
     */
    CostObjects candidates(CostContext context, C cost, int xValue);

    /**
     * What a cast asks its caster to choose for {@code cost}, paid with the X {@code xValue}: its {@link #candidates},
     * how many of them, and what for. What only the cast knows, the mana left to pay or the objects its other costs
     * take, the caller narrows. A cost a cast pays without naming an object, or names one at a time, has no question.
     *
     * @throws IllegalStateException when the cost has none
     */
    default CostQuestion question(CostContext context, C cost, int xValue) {
        throw new IllegalStateException("A cast doesn't ask for the objects of " + cost.getClass().getSimpleName());
    }

    /**
     * The least and the most X may be for the X of {@code cost} (CR 107.3a), {@code free} the {@link #candidates} no
     * other cost takes (CR 118.3); empty for a cost X is no part of, or whose X another cost or the spell bounds.
     */
    default Optional<XBounds> xBounds(CostContext context, C cost, CostObjects free) {
        return Optional.empty();
    }

    /**
     * Why {@code objects} don't pay {@code cost} in full, asked before anything is paid (CR 601.2h); empty when each
     * object is a candidate and there are as many as the cost takes.
     */
    Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects);

    /**
     * The counters paying {@code cost} with {@code objects} puts on permanents, before any replacement applies, so an
     * activation or a cast can ask for their order before it pays anything (CR 616.1).
     */
    default List<ChoiceContext.PlannedCounters> countersPut(CostContext context, C cost, int xValue,
                                                            CostObjects objects) {
        return List.of();
    }

    /**
     * The permanents paying {@code cost} with {@code objects} sacrifices, so a cast can ask what replaces their going
     * to a graveyard before it pays anything (CR 616.1).
     */
    default List<UUID> sacrificed(CostContext context, C cost, CostObjects objects) {
        return List.of();
    }

    /** The life paying {@code cost} takes from the payer; 0 for a cost that takes none. */
    default int lifePaid(CostContext context, C cost, int xValue) {
        return 0;
    }

    /**
     * Pays {@code cost} with {@code objects}, which {@link #check} accepted, and logs the payment. A cost that
     * chooses its objects itself (at random, or all of them) ignores {@code objects}.
     */
    PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects);
}
