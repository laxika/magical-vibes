package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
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
import java.util.stream.Stream;

/**
 * Judges and pays the costs a spell is cast for besides its mana: those a casting option lists (an alternative cost, a
 * flashback cost, the card's own graveyard cast), those of the permission it is cast through and those of the cards
 * spliced onto it. Each cost is its {@link CostHandler}'s; this adds only what one cost can't know: several of them take
 * one life total, one permanent can't be tapped for two of them, nor sacrificed, exiled or returned for two, and one card
 * can't leave the hand or the graveyard for two.
 *
 * <p>Whether a card can be cast is asked for every card a player could cast, so {@link #canPayAll} makes nothing for an
 * empty list, as most are, and weighs costs against each other only when there are several.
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
     * Whether {@code playerId} could pay every one of {@code costs} for {@code spell} now, with some X the caster could
     * announce (CR 118.3, 601.2b).
     */
    public boolean canPayAll(GameData gameData, UUID playerId, Card spell, List<CostEffect> costs) {
        if (costs.isEmpty()) {
            return true;
        }
        CostContext context = CostContext.spellCast(gameData,
                new Player(playerId, gameData.playerIdToName.get(playerId)), spell);
        for (int i = 0; i < costs.size(); i++) {
            CostEffect cost = costs.get(i);
            if (!costHandlerRegistry.handlerFor(cost).canPayWithSomeX(context, cost)) {
                return false;
            }
        }
        return costs.size() == 1
                || hasLifeFor(gameData, playerId, lifePayments(context, ChosenCost.withoutObjects(costs), 0))
                && hasPermanentsForAll(context, costs, 0, PermanentUse.TAPS)
                && hasPermanentsForAll(context, costs, 0, PermanentUse.MOVES)
                && hasCardsForAll(context, costs, 0);
    }

    /**
     * Whether every permanent the costs among {@code costs} that do {@code use} must take can be a different one. A cost
     * that can be paid with none (any number, an X of 0) must take none. Each cost is taken to need as many permanents
     * as its count, so one that a single permanent can pay more than one of (a tap that adds up powers) would be judged
     * too strictly beside another; no option lists such a cost.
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

    /** Whether every card the {@code costs} must take from the hand or the graveyard can be a different one. */
    private boolean hasCardsForAll(CostContext context, List<CostEffect> costs, int xValue) {
        List<List<UUID>> choices = new ArrayList<>();
        int takingCosts = 0;
        for (CostEffect cost : costs) {
            CostHandler<CostEffect> handler = costHandlerRegistry.handlerFor(cost);
            int cards = handler.cardsTaken(cost, xValue);
            if (cards == 0) {
                continue;
            }
            takingCosts++;
            CostObjects candidates = handler.candidates(context, cost, xValue);
            choices.addAll(Collections.nCopies(cards, Stream.concat(candidates.handCards().stream(),
                    candidates.graveyardCards().stream()).map(Card::getId).toList()));
        }
        return takingCosts < 2 || PermanentMatching.eachHasItsOwn(choices);
    }

    /** The handler of {@code cost} when the permanents it takes are used as {@code use}, else {@code null}. */
    private ChosenPermanentsCostHandler<CostEffect> permanentsHandler(CostEffect cost, PermanentUse use) {
        return costHandlerRegistry.handlerFor(cost) instanceof ChosenPermanentsCostHandler<CostEffect> handler
                && handler.permanentUse() == use ? handler : null;
    }

    /**
     * Why {@code costs} can't be paid in full with the objects chosen for them, asked before anything is paid
     * (CR 601.2h); empty when they can.
     */
    public Optional<GameText> check(CostContext context, List<ChosenCost> costs, int xValue) {
        for (ChosenCost chosen : costs) {
            Optional<GameText> unpaid = costHandlerRegistry.handlerFor(chosen.cost())
                    .check(context, chosen.cost(), xValue, chosen.objects());
            if (unpaid.isPresent()) {
                return unpaid;
            }
        }
        Optional<GameText> refusal = checkEachPaysOnce(context, costs);
        if (refusal.isPresent()) {
            return refusal;
        }
        return hasLifeFor(context.gameData(), context.payerId(), lifePayments(context, costs, xValue))
                ? Optional.empty() : Optional.of(GameText.plain("Not enough life to pay every cost"));
    }

    /**
     * Refuses {@code costs} when one permanent or card chosen for them would be tapped, or would leave, for two of
     * them; empty when each pays one.
     */
    public Optional<GameText> checkEachPaysOnce(CostContext context, List<ChosenCost> costs) {
        if (usesOneTwice(costs, PermanentUse.TAPS) || usesOneTwice(costs, PermanentUse.MOVES)) {
            return Optional.of(GameText.plain("One permanent can't pay two of the costs of "
                    + context.source().getName()));
        }
        if (movesOneCardTwice(costs)) {
            return Optional.of(GameText.plain("One card can't pay two of the costs of "
                    + context.source().getName()));
        }
        return Optional.empty();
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

    /** Whether two of {@code costs} would move one card; a card revealed for one may still leave for another. */
    private static boolean movesOneCardTwice(List<ChosenCost> costs) {
        Set<UUID> moved = new HashSet<>();
        for (ChosenCost chosen : costs) {
            CostObjects objects = chosen.objects();
            if (objects.handCards().isEmpty() && objects.graveyardCards().isEmpty()
                    || chosen.cost() instanceof RevealCardFromHandCost) {
                continue;
            }
            if (!Stream.concat(objects.handCards().stream(), objects.graveyardCards().stream())
                    .map(Card::getId).allMatch(moved::add)) {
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
            if (tapsPermanents(chosen.cost())) {
                pay(context, chosen, xValue);
            }
        }
        for (ChosenCost chosen : costs) {
            if (!tapsPermanents(chosen.cost())) {
                pay(context, chosen, xValue);
            }
        }
    }

    /** Whether {@code cost} is paid by tapping permanents its payer chooses. */
    public boolean tapsPermanents(CostEffect cost) {
        return permanentsHandler(cost, PermanentUse.TAPS) != null;
    }

    private void pay(CostContext context, ChosenCost chosen, int xValue) {
        costHandlerRegistry.handlerFor(chosen.cost()).pay(context, chosen.cost(), xValue, chosen.objects());
    }

    /** The permanents paying {@code costs} sacrifices. */
    public List<UUID> sacrificed(CostContext context, List<ChosenCost> costs) {
        return costs.stream().flatMap(chosen -> costHandlerRegistry.handlerFor(chosen.cost())
                .sacrificed(context, chosen.cost(), chosen.objects()).stream()).toList();
    }

    /** The life of each separate life payment that paying {@code costs} makes, none of them 0. */
    public List<Integer> lifePayments(CostContext context, List<ChosenCost> costs, int xValue) {
        List<Integer> payments = new ArrayList<>();
        for (ChosenCost chosen : costs) {
            int life = costHandlerRegistry.handlerFor(chosen.cost()).lifePaid(context, chosen.cost(), xValue);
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
