package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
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
 * tapped, untapped, returned, exiled or unattached by the handler as one payment.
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
        if (pickAction != null) {
            pickAction.pick(gameData, player, chosen);
        }
    }

    @Override
    public void finishPayment(GameData gameData, Player player) {
        if (pickAction == null && !chosenSoFar.isEmpty()) {
            handler.pay(context(gameData, player), cost, xValue, CostObjects.permanents(chosenSoFar));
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
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        return !neverForced && handler.forced(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }
}
