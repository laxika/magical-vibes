package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Judges and pays the costs a spell is cast for besides its mana: those a casting option lists (an alternative cost, a
 * flashback cost, the card's own graveyard cast), those of the permission it is cast through and those of the cards
 * spliced onto it. Each cost is its {@link CostHandler}'s; this adds only what one cost can't know, that several of
 * them take one life total. A {@link CastingCost} has no handler, so it is passed over here and its cast judges and pays
 * it itself.
 *
 * <p>Whether a card can be cast is asked for every card a player could cast, so {@link #canPayAll} makes nothing for a
 * list that has no cost with a handler, as most have none.
 */
@Component
public class OptionCosts {

    private final CostHandlerRegistry costHandlerRegistry;
    private final LifeSupport lifeSupport;

    public OptionCosts(@Lazy CostHandlerRegistry costHandlerRegistry, @Lazy LifeSupport lifeSupport) {
        this.costHandlerRegistry = costHandlerRegistry;
        this.lifeSupport = lifeSupport;
    }

    /**
     * Whether {@code playerId} could pay every one of {@code costs} for {@code spell} now, with the X {@code xValue}
     * (CR 118.3).
     */
    public boolean canPayAll(GameData gameData, UUID playerId, Card spell, List<CostEffect> costs, int xValue) {
        CostContext context = null;
        boolean several = false;
        for (int i = 0; i < costs.size(); i++) {
            CostEffect cost = costs.get(i);
            if (cost instanceof CastingCost) {
                continue;
            }
            several = context != null;
            if (context == null) {
                context = CostContext.spellCast(gameData,
                        new Player(playerId, gameData.playerIdToName.get(playerId)), spell);
            }
            if (!costHandlerRegistry.handlerFor(cost).canPay(context, cost, xValue)) {
                return false;
            }
        }
        return !several || hasLifeFor(gameData, playerId, lifePayments(context, costs, xValue));
    }

    /**
     * Why {@code costs} can't be paid in full, asked before anything is paid (CR 601.2h); empty when they can.
     */
    public Optional<GameText> check(CostContext context, List<CostEffect> costs, int xValue) {
        for (CostEffect cost : costs) {
            if (cost instanceof CastingCost) {
                continue;
            }
            Optional<GameText> refusal = costHandlerRegistry.handlerFor(cost)
                    .check(context, cost, xValue, CostObjects.NONE);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return hasLifeFor(context.gameData(), context.payerId(), lifePayments(context, costs, xValue))
                ? Optional.empty() : Optional.of(GameText.plain("Not enough life to pay every cost"));
    }

    /** Pays {@code costs}, which {@link #check} accepted, in the order they are listed (CR 601.2h). */
    public void pay(CostContext context, List<CostEffect> costs, int xValue) {
        for (CostEffect cost : costs) {
            if (!(cost instanceof CastingCost)) {
                costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, CostObjects.NONE);
            }
        }
    }

    /** The life of each separate life payment that paying {@code costs} makes, none of them 0. */
    public List<Integer> lifePayments(CostContext context, List<CostEffect> costs, int xValue) {
        List<Integer> payments = new ArrayList<>();
        for (CostEffect cost : costs) {
            int life = cost instanceof CastingCost ? 0
                    : costHandlerRegistry.handlerFor(cost).lifePaid(context, cost, xValue);
            if (life > 0) {
                payments.add(life);
            }
        }
        return payments;
    }

    /**
     * The life the separate life payments {@code payments} of {@code playerId} take together: each can be made only with
     * the life the others leave (CR 119.4). A payment a permanent is sacrificed for instead (Lich's Duel Mastery) takes
     * none, the largest ones being left out for those.
     */
    public int lifeTaken(GameData gameData, UUID playerId, List<Integer> payments) {
        if (payments.isEmpty()) {
            return 0;
        }
        int replaced = lifeSupport.successiveLifeLossSacrifices(gameData, playerId, payments.size()).size();
        return payments.stream().sorted().limit(Math.max(0, payments.size() - replaced))
                .mapToInt(Integer::intValue).sum();
    }

    /** Whether {@code playerId} has the life {@code payments} take together; one alone is its handler's to judge. */
    private boolean hasLifeFor(GameData gameData, UUID playerId, List<Integer> payments) {
        return payments.size() < 2 || hasLife(gameData, playerId, lifeTaken(gameData, playerId, payments));
    }

    /**
     * Whether {@code playerId}'s life total lets them pay {@code life} (CR 119.4); 0 life always, even at a negative
     * total (CR 119.4b).
     */
    public boolean hasLife(GameData gameData, UUID playerId, int life) {
        return life <= 0 || life <= gameData.getLife(playerId);
    }
}
