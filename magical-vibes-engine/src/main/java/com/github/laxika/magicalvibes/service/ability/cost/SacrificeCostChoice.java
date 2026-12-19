package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.SacrificeCostHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * An activated ability's sacrifice cost chosen one permanent at a time: the {@link PermanentChoiceCostHandler} adapter
 * of a {@link SacrificeCostHandler}, which owns what may be chosen and the messages. Each chosen permanent is handed to
 * {@code sacrificeAction}, which only chooses it: every permanent chosen for the activation's costs is sacrificed
 * together once all of them are chosen. {@code chosenSoFar} (the choices of earlier prompts) grows as permanents are
 * chosen, so the next pick is judged with them.
 *
 * @param <C> the sacrifice cost
 */
public class SacrificeCostChoice<C extends CostEffect> implements PermanentChoiceCostHandler {

    private final SacrificeCostHandler<C> handler;
    private final C cost;
    private final CardEffect costEffect;
    private final Function<UUID, Player> players;
    private final Card source;
    private final UUID sourcePermanentId;
    private final int xValue;
    private final List<UUID> chosenSoFar;
    private final PermanentSacrificeAction sacrificeAction;
    private final boolean neverForced;
    private final int requiredCount;

    /**
     * @param costEffect  the cost the activation records as the one being chosen for ({@code cost}, or the forage the
     *                    Food sacrifice pays)
     * @param players     the player of an id, for the payment's context
     * @param neverForced whether the player is always asked, even when only one permanent could be chosen
     * @param requiredCount how many permanents the activation counts down ({@link SacrificeCostHandler#count}; 1 for
     *                      a cost that chooses all of them unasked)
     */
    public SacrificeCostChoice(SacrificeCostHandler<C> handler, C cost, CardEffect costEffect,
                               Function<UUID, Player> players, Card source, UUID sourcePermanentId, int xValue,
                               List<UUID> chosenSoFar, PermanentSacrificeAction sacrificeAction, boolean neverForced,
                               int requiredCount) {
        this.handler = handler;
        this.cost = cost;
        this.costEffect = costEffect;
        this.players = players;
        this.source = source;
        this.sourcePermanentId = sourcePermanentId;
        this.xValue = xValue;
        this.chosenSoFar = new ArrayList<>(chosenSoFar == null ? List.of() : chosenSoFar);
        this.sacrificeAction = sacrificeAction;
        this.neverForced = neverForced;
        this.requiredCount = requiredCount;
    }

    /** The cost this choice pays. */
    public C cost() {
        return cost;
    }

    private CostContext context(GameData gameData, UUID playerId) {
        return CostContext.activation(gameData, players.apply(playerId), source, sourcePermanentId);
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
        CostContext context = CostContext.activation(gameData, player, source, sourcePermanentId);
        handler.validateNext(context, cost, xValue, chosenSoFar, chosen);
        chosenSoFar.add(chosen.getId());
        sacrificeAction.sacrifice(gameData, player, chosen);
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
    public boolean canPayRemaining(GameData gameData, UUID playerId, int remaining) {
        return handler.canFinish(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }

    @Override
    public boolean shouldAutoPayAll(GameData gameData, UUID playerId, int remaining) {
        return !neverForced && handler.forced(context(gameData, playerId), cost, xValue, chosenSoFar, remaining);
    }
}
