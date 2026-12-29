package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.cost.ChosenPermanentsCostHandler.PermanentUse;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Judges and pays the costs a spell is cast for besides its mana: those a casting option lists (an alternative cost, a
 * flashback cost, the card's own graveyard cast), those of the permission it is cast through and those of the cards
 * spliced onto it. Each cost is its {@link CostHandler}'s; this adds only what one cost can't know: several of them take
 * one life total, and one permanent can't be tapped for two of them, nor sacrificed, exiled or returned for two. A
 * {@link CastingCost} has no handler, so it is passed over here and its cast judges and pays it itself.
 *
 * <p>Whether a card can be cast is asked for every card a player could cast, so {@link #canPayAll} makes nothing for a
 * list that has no cost with a handler, as most have none, and weighs costs against each other only when there are
 * several.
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
        return !several || hasLifeFor(gameData, playerId, lifePayments(context, ChosenCost.withoutObjects(costs), xValue))
                && hasPermanentsForAll(context, costs, xValue, PermanentUse.TAPS)
                && hasPermanentsForAll(context, costs, xValue, PermanentUse.MOVES);
    }

    /**
     * Whether every permanent the costs among {@code costs} that do {@code use} must take can be a different one. A cost
     * that can be paid with none (any number, an X of 0) must take none.
     */
    private boolean hasPermanentsForAll(CostContext context, List<CostEffect> costs, int xValue, PermanentUse use) {
        List<List<UUID>> choices = new ArrayList<>();
        int takingCosts = 0;
        for (CostEffect cost : costs) {
            ChosenPermanentsCostHandler<CostEffect> handler = permanentsHandler(cost, use);
            if (handler == null || handler.check(context, cost, xValue, CostObjects.NONE).isEmpty()) {
                continue;
            }
            takingCosts++;
            choices.addAll(Collections.nCopies(handler.count(context, cost, xValue),
                    handler.candidates(context, cost, xValue).permanentIds()));
        }
        return takingCosts < 2 || PermanentMatching.eachHasItsOwn(choices);
    }

    /** The handler of {@code cost} when the permanents it takes are used as {@code use}, else {@code null}. */
    private ChosenPermanentsCostHandler<CostEffect> permanentsHandler(CostEffect cost, PermanentUse use) {
        return !(cost instanceof CastingCost)
                && costHandlerRegistry.handlerFor(cost) instanceof ChosenPermanentsCostHandler<CostEffect> handler
                && handler.permanentUse() == use ? handler : null;
    }

    /**
     * Why {@code costs} can't be paid in full with the objects chosen for them, asked before anything is paid
     * (CR 601.2h); empty when they can.
     */
    public Optional<GameText> check(CostContext context, List<ChosenCost> costs, int xValue) {
        for (ChosenCost chosen : costs) {
            if (chosen.cost() instanceof CastingCost) {
                continue;
            }
            Optional<GameText> refusal = costHandlerRegistry.handlerFor(chosen.cost())
                    .check(context, chosen.cost(), xValue, chosen.objects());
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        if (usesOneTwice(costs, PermanentUse.TAPS) || usesOneTwice(costs, PermanentUse.MOVES)) {
            return Optional.of(GameText.plain("One permanent can't pay two of the costs of "
                    + context.source().getName()));
        }
        return hasLifeFor(context.gameData(), context.payerId(), lifePayments(context, costs, xValue))
                ? Optional.empty() : Optional.of(GameText.plain("Not enough life to pay every cost"));
    }

    private boolean usesOneTwice(List<ChosenCost> costs, PermanentUse use) {
        Set<UUID> used = new HashSet<>();
        for (ChosenCost chosen : costs) {
            if (!chosen.objects().permanentIds().isEmpty() && permanentsHandler(chosen.cost(), use) != null
                    && !chosen.objects().permanentIds().stream().allMatch(used::add)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pays {@code costs}, which {@link #check} accepted: first those that tap permanents, as a permanent tapped for one
     * cost may leave for another, then the rest in the order they are listed. The caster may pay them in any order
     * (CR 601.2h).
     */
    public void pay(CostContext context, List<ChosenCost> costs, int xValue) {
        for (ChosenCost chosen : costs) {
            if (permanentsHandler(chosen.cost(), PermanentUse.TAPS) != null) {
                pay(context, chosen, xValue);
            }
        }
        for (ChosenCost chosen : costs) {
            if (!(chosen.cost() instanceof CastingCost)
                    && permanentsHandler(chosen.cost(), PermanentUse.TAPS) == null) {
                pay(context, chosen, xValue);
            }
        }
    }

    private void pay(CostContext context, ChosenCost chosen, int xValue) {
        costHandlerRegistry.handlerFor(chosen.cost()).pay(context, chosen.cost(), xValue, chosen.objects());
    }

    /** The permanents chosen to be sacrificed for {@code costs}. */
    public List<UUID> sacrificed(List<ChosenCost> costs) {
        return costs.stream()
                .filter(chosen -> !(chosen.cost() instanceof CastingCost)
                        && costHandlerRegistry.handlerFor(chosen.cost()) instanceof SacrificeCostHandler<?>)
                .flatMap(chosen -> chosen.objects().permanentIds().stream()).toList();
    }

    /** The life of each separate life payment that paying {@code costs} makes, none of them 0. */
    public List<Integer> lifePayments(CostContext context, List<ChosenCost> costs, int xValue) {
        List<Integer> payments = new ArrayList<>();
        for (ChosenCost chosen : costs) {
            int life = chosen.cost() instanceof CastingCost ? 0
                    : costHandlerRegistry.handlerFor(chosen.cost()).lifePaid(context, chosen.cost(), xValue);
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
