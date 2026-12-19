package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.service.cost.ChosenCountersCostHandler;
import com.github.laxika.magicalvibes.service.cost.ChosenPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostObjects;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * An activated ability's cost paid with permanents chosen one at a time: the {@link PermanentChoiceCostHandler} adapter
 * of a {@link ChosenPermanentsCostHandler}, which owns what may be chosen, how much each pays and the messages.
 * {@code chosenSoFar} (the choices of earlier prompts) grows as permanents are chosen, so the next pick is judged with
 * them. With a {@code pickAction} (a sacrifice) each chosen permanent is handed to it, which only chooses it: every
 * permanent chosen for the activation's sacrifices is sacrificed together once all of them are chosen. Without one,
 * the cost is paid once its last permanent is chosen ({@link #finishPayment}): every permanent chosen for it is
 * tapped, untapped, returned, exiled, unattached or has its counters removed by the handler as one payment. A counter
 * cost ({@link ChosenCountersCostHandler}) keeps the kinds of counter its payer chose for each pick
 * ({@code GameData.chosenCostCounterType(s)} as the permanent is chosen; {@code null} where none was chosen) and
 * removes them with the payment.
 *
 * @param <C> the cost
 */
public class PermanentCostChoice<C extends CostEffect> implements PermanentChoiceCostHandler {

    /** What is done with a permanent as it is chosen, instead of paying the cost through the handler at the end. */
    @FunctionalInterface
    public interface PickAction {

        /** Chooses {@code permanent}, which {@code player} picked for the cost. */
        void pick(GameData gameData, Player player, Permanent permanent);
    }

    private final ChosenPermanentsCostHandler<C> handler;
    private final C cost;
    private final CardEffect costEffect;
    private final Function<UUID, Player> players;
    private final Card source;
    private final UUID sourcePermanentId;
    private final boolean sourceTapsToo;
    private final int xValue;
    private final List<UUID> chosenSoFar;
    private final PickAction pickAction;
    private final boolean neverForced;
    private final int requiredCount;
    private final List<CounterType> chosenKinds;
    private int lastWeight = 1;

    /**
     * @param costEffect    the cost the activation records as the one being chosen for ({@code cost}, or the forage the
     *                      Food sacrifice pays)
     * @param players       the player of an id, for the payment's context
     * @param sourceTapsToo whether the ability also has {T} in its cost
     * @param pickAction    what is done with each permanent as it is chosen, or {@code null} to pay the cost through
     *                      the handler once every permanent is chosen
     * @param neverForced   whether the player is always asked, even when only one permanent could be chosen
     * @param requiredCount how much the activation counts down ({@link ChosenPermanentsCostHandler#count}; 1 for a
     *                      cost that chooses all of them unasked)
     */
    public PermanentCostChoice(ChosenPermanentsCostHandler<C> handler, C cost, CardEffect costEffect,
                               Function<UUID, Player> players, Card source, UUID sourcePermanentId,
                               boolean sourceTapsToo, int xValue, List<UUID> chosenSoFar,
                               PickAction pickAction, boolean neverForced, int requiredCount) {
        this(handler, cost, costEffect, players, source, sourcePermanentId, sourceTapsToo, xValue, chosenSoFar,
                List.of(), pickAction, neverForced, requiredCount);
    }

    /**
     * @param chosenKinds the kinds of counter chosen for the picks {@code chosenSoFar} of a counter cost, one for each
     *                    ({@code null}: none chosen)
     */
    public PermanentCostChoice(ChosenPermanentsCostHandler<C> handler, C cost, CardEffect costEffect,
                               Function<UUID, Player> players, Card source, UUID sourcePermanentId,
                               boolean sourceTapsToo, int xValue, List<UUID> chosenSoFar,
                               List<CounterType> chosenKinds, PickAction pickAction, boolean neverForced,
                               int requiredCount) {
        this.handler = handler;
        this.cost = cost;
        this.costEffect = costEffect;
        this.players = players;
        this.source = source;
        this.sourcePermanentId = sourcePermanentId;
        this.sourceTapsToo = sourceTapsToo;
        this.xValue = xValue;
        this.chosenSoFar = new ArrayList<>(chosenSoFar == null ? List.of() : chosenSoFar);
        this.pickAction = pickAction;
        this.neverForced = neverForced;
        this.requiredCount = requiredCount;
        this.chosenKinds = new ArrayList<>(chosenKinds == null ? List.of() : chosenKinds);
    }

    /** The cost this choice pays. */
    public C cost() {
        return cost;
    }

    private CostContext context(GameData gameData, Player player) {
        return CostContext.activation(gameData, player, source, sourcePermanentId).withSourceTapsToo(sourceTapsToo);
    }

    private CostContext context(GameData gameData, UUID playerId) {
        return context(gameData, players.apply(playerId));
    }

    @Override
    public CardEffect costEffect() {
        return costEffect;
    }

    @Override
    public void validateCanPay(GameData gameData, UUID playerId) {
        CostContext context = context(gameData, playerId);
        if (!handler.canPay(context, cost, xValue)) {
            throw new IllegalStateException(handler.cannotPayMessage(context, cost, xValue));
        }
    }

    @Override
    public List<UUID> getValidChoiceIds(GameData gameData, UUID playerId) {
        return handler.choosableNext(context(gameData, playerId), cost, xValue, chosenSoFar);
    }

    @Override
    public void validateAndPay(GameData gameData, Player player, Permanent chosen) {
        CostContext context = context(gameData, player);
        handler.validateNext(context, cost, xValue, chosenSoFar, chosen);
        lastWeight = handler.weight(context, cost, chosen);
        chosenSoFar.add(chosen.getId());
        if (handler instanceof ChosenCountersCostHandler<C>) {
            if (gameData.chosenCostCounterTypes != null) {
                chosenKinds.addAll(gameData.chosenCostCounterTypes);
            } else {
                chosenKinds.add(gameData.chosenCostCounterType);
            }
            // The kinds chosen belong to this pick only, not to the picks made unasked after it.
            gameData.chosenCostCounterType = null;
            gameData.chosenCostCounterTypes = null;
        }
        if (pickAction != null) {
            pickAction.pick(gameData, player, chosen);
        }
    }

    @Override
    public void finishPayment(GameData gameData, Player player) {
        if (pickAction == null && !chosenSoFar.isEmpty()) {
            handler.pay(context(gameData, player), cost, xValue, handler instanceof ChosenCountersCostHandler<C>
                    ? CostObjects.counters(chosenSoFar, chosenKinds) : CostObjects.permanents(chosenSoFar));
        }
    }

    @Override
    public String getPromptMessage(int remaining) {
        return handler.prompt(cost, chosenSoFar, remaining);
    }

    @Override
    public int requiredCount() {
        return requiredCount;
    }

    @Override
    public int lastPaymentWeight() {
        return lastWeight;
    }

    @Override
    public boolean canPayRemaining(GameData gameData, UUID playerId, int remaining) {
        return handler.canFinish(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }

    @Override
    public List<UUID> autoPayIds(GameData gameData, UUID playerId, int remaining) {
        return handler.forcedPicks(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }

    /** The permanents chosen so far for the cost, a permanent once for each counter a counter cost removes from it. */
    public List<UUID> chosenSoFar() {
        return List.copyOf(chosenSoFar);
    }

    /** The kinds of counter chosen for the picks so far of a counter cost ({@code null}: none chosen). */
    public List<CounterType> chosenKinds() {
        return java.util.Collections.unmodifiableList(new ArrayList<>(chosenKinds));
    }

    /**
     * The kinds of counter {@code permanent} has left for a counter cost to remove whose payer must choose among them
     * for its next pick, or an empty list when there is no such choice (not a counter cost, or one kind left).
     */
    public List<CounterType> counterKindChoice(GameData gameData, UUID playerId, Permanent permanent) {
        if (!(handler instanceof ChosenCountersCostHandler<C> counters)) {
            return List.of();
        }
        CostContext context = context(gameData, playerId);
        return counters.needsKindChoice(context, cost, xValue, chosenSoFar, chosenKinds, permanent)
                ? counters.kindsLeft(context, cost, permanent, chosenSoFar, chosenKinds) : List.of();
    }

    /** How many counters one pick of a counter cost removes, so how many kinds its payer chooses for it. */
    public int kindsPerPick() {
        return handler instanceof ChosenCountersCostHandler<C> counters ? counters.kindsPerPick(cost, xValue) : 1;
    }

    @Override
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        return !neverForced && handler.forced(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }
}
