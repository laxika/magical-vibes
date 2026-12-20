package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cost.ChosenPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeCostHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/**
 * The costs of an activated ability other than its mana cost, as the {@link AbilityActivationPipeline} pays them: the
 * ability's {@link CostEffect}s in order, the one at position {@code i} paid with the objects an
 * {@link ActivationRequest} names under {@link CostKey#ability(int) CostKey.ability(i)}, through its
 * {@link CostHandler}. Cost modifiers ({@link ActivationCostModifierEffect}) belong to the mana cost and energy
 * ({@link PayEnergyCost}) is paid by the pipeline, so neither takes objects.
 *
 * <p>Every cost is checked before any is paid (CR 601.2h via 602.2b). A cost whose objects the request doesn't name
 * yet is chosen first: unasked when there is no choice, otherwise by asking the player, one prompt at a time. The open
 * prompt holds the request in {@link GameData#pendingActivation}, and the answer makes the activation again with the
 * object added; nothing is paid until every object is chosen.
 */
@Service
public class ActivationCosts {

    private final CostHandlerRegistry costHandlerRegistry;
    private final LifeSupport lifeSupport;
    private final DepartureService departureService;
    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameMutationCoordinator mutationCoordinator;

    public ActivationCosts(CostHandlerRegistry costHandlerRegistry, @Lazy LifeSupport lifeSupport,
                           @Lazy DepartureService departureService, @Lazy PlayerInputService playerInputService,
                           @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                           @Lazy GameMutationCoordinator mutationCoordinator) {
        this.costHandlerRegistry = costHandlerRegistry;
        this.lifeSupport = lifeSupport;
        this.departureService = departureService;
        this.playerInputService = playerInputService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.mutationCoordinator = mutationCoordinator;
    }

    /** The costs of {@code ability} in order; {@link CostKey#ability(int)} names each by its position here. */
    static List<CostEffect> costsOf(ActivatedAbility ability) {
        return ability.getEffects().stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .toList();
    }

    /** Whether {@code cost} takes no objects and no handler pays it: a change to the mana cost, or energy. */
    private static boolean paidOutsideHandlers(CostEffect cost) {
        return cost instanceof ActivationCostModifierEffect || cost instanceof PayEnergyCost;
    }

    /**
     * Refuses an activation one of whose {@code costs} can't be paid with the X {@code xValue}, whatever objects would
     * be chosen for it, before any of them is chosen.
     */
    void requirePayable(CostContext context, List<CostEffect> costs, int xValue) {
        for (CostEffect cost : costs) {
            if (!paidOutsideHandlers(cost)) {
                requirePayable(context, cost, xValue);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> void requirePayable(CostContext context, C cost, int xValue) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.exactFromYourGraveyard() || exile.xForm() -> {
                int needed = exile.xForm() ? xValue : exile.count();
                if (handler.candidates(context, cost, xValue).graveyardCards().size() < needed) {
                    throw new IllegalStateException("Not enough "
                            + AbilityActivationService.graveyardExileFilterLabel(exile.requiredType(),
                            exile.xForm() ? null : exile.predicate())
                            + "cards in graveyard to exile (need " + needed + ")");
                }
            }
            case HandCardCost hand -> {
                if (handler.candidates(context, cost, xValue).handCards().size() < hand.requiredCount(xValue)) {
                    handler.validate(context, cost, xValue, CostObjects.NONE);
                    throw new IllegalStateException("No valid card to discard for the activation cost");
                }
            }
            default -> {
                if (handler instanceof ChosenPermanentsCostHandler<?> chosen) {
                    ChosenPermanentsCostHandler<C> permanents = (ChosenPermanentsCostHandler<C>) chosen;
                    if (!permanents.canPay(context, cost, xValue)) {
                        throw new IllegalStateException(permanents.cannotPayMessage(context, cost, xValue));
                    }
                } else {
                    handler.validate(context, cost, xValue, CostObjects.NONE);
                }
            }
        }
    }

    /**
     * {@code request} with the objects of every cost of {@code costs} it doesn't name yet chosen unasked where there is
     * no choice, or {@code null} when the player is asked first: the prompt is open and
     * {@link GameData#pendingActivation} holds the request as made so far.
     */
    ActivationRequest chooseObjects(CostContext context, List<CostEffect> costs, ActivationRequest request) {
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (paidOutsideHandlers(cost)) {
                continue;
            }
            request = chooseObjects(context, cost, CostKey.ability(part), request);
            if (request == null) {
                return null;
            }
        }
        return request;
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> ActivationRequest chooseObjects(CostContext context, C cost, CostKey key,
                                                                   ActivationRequest request) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        CostPayment payment = request.payment(key);
        int xValue = request.x();
        switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.exactFromYourGraveyard() || exile.xForm() -> {
                if (!payment.isEmpty()) {
                    return request;
                }
                List<Card> candidates = handler.candidates(context, cost, xValue).graveyardCards();
                int needed = exile.xForm() ? xValue : exile.count();
                if (!exile.xForm() && candidates.size() > needed) {
                    beginGraveyardCardChoice(context, request, key, candidates, needed);
                    return null;
                }
                return request.toBuilder().pay(CostPayment.cardIds(key, candidates.subList(0,
                        Math.min(needed, candidates.size())).stream().map(Card::getId).toList())).build();
            }
            case HandCardCost hand -> {
                int remaining = hand.requiredCount(xValue) - payment.handCardIndices().size();
                if (remaining <= 0) {
                    return request;
                }
                beginHandCardChoice(context, hand, handler.candidates(context, cost, xValue).handCards(), request,
                        key, remaining);
                return null;
            }
            default -> {
                if (handler instanceof ChosenPermanentsCostHandler<?> chosen
                        && !(cost instanceof SacrificePermanentCost sacrifice && sacrifice.allForm())) {
                    return choosePermanents(context, (ChosenPermanentsCostHandler<C>) chosen, cost, key, request);
                }
                return request;
            }
        }
    }

    /**
     * Chooses the permanents a cost paid with permanents chosen one at a time takes, after those the request names
     * (each checked as the next pick once the ones before it are chosen): unasked while every permanent that may be
     * chosen next is needed, otherwise asking for the next one.
     */
    private <C extends CostEffect> ActivationRequest choosePermanents(CostContext context,
                                                                      ChosenPermanentsCostHandler<C> handler, C cost,
                                                                      CostKey key, ActivationRequest request) {
        int xValue = request.x();
        GameData gameData = context.gameData();
        List<UUID> chosen = new ArrayList<>();
        int remaining = handler.count(context, cost, xValue);
        for (UUID permanentId : request.payment(key).permanentIds()) {
            Permanent permanent = controlledPermanent(gameData, context.payerId(), permanentId);
            handler.validateNext(context, cost, xValue, chosen, permanent);
            remaining -= handler.weight(context, cost, permanent);
            chosen.add(permanentId);
        }
        while (remaining > 0) {
            if (!handler.canFinish(context, cost, xValue, chosen, remaining)) {
                throw new IllegalStateException("Not enough permanents remaining");
            }
            if (!handler.forced(context, cost, xValue, chosen, remaining)) {
                gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
                gameData.interaction.setPermanentChoiceContext(
                        new PermanentChoiceContext.PendingActivationCostChoice(context.payerId()));
                playerInputService.beginPermanentChoice(gameData, context.payerId(),
                        handler.choosableNext(context, cost, xValue, chosen), handler.prompt(cost, chosen, remaining));
                mutationCoordinator.invalidateAllPlayerViews(gameData);
                return null;
            }
            List<UUID> forced = handler.forcedPicks(context, cost, xValue, chosen, remaining);
            if (forced.isEmpty()) {
                throw new IllegalStateException("Not enough permanents remaining");
            }
            for (UUID permanentId : forced) {
                Permanent permanent = controlledPermanent(gameData, context.payerId(), permanentId);
                handler.validateNext(context, cost, xValue, chosen, permanent);
                remaining -= handler.weight(context, cost, permanent);
                chosen.add(permanentId);
            }
            request = request.toBuilder().pay(CostPayment.permanents(key, chosen)).build();
        }
        return request;
    }

    private static Permanent controlledPermanent(GameData gameData, UUID playerId, UUID permanentId) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(permanentId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Must choose a permanent you control"));
    }

    /** Asks for {@code count} of {@code candidates}, cards in the payer's graveyard, to exile for the cost {@code key}. */
    private void beginGraveyardCardChoice(CostContext context, ActivationRequest request, CostKey key,
                                          List<Card> candidates, int count) {
        GameData gameData = context.gameData();
        gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ActivatedAbilityGraveyardExileCostChoice(
                context.payerId(), null, request.abilityIndex(), request.targetId(), null, candidates,
                "Choose " + count + " cards from your graveyard to exile as an activation cost.", count, count,
                false));
    }

    /**
     * Asks for the next card of the payer's hand that pays the hand-card cost {@code key}, {@code remaining} still to
     * choose: one of {@code candidates} not chosen yet, of the chosen cards' name for a same-name cost.
     */
    private void beginHandCardChoice(CostContext context, HandCardCost cost, List<Card> candidates,
                                     ActivationRequest request, CostKey key, int remaining) {
        GameData gameData = context.gameData();
        List<Card> hand = gameData.playerHands.getOrDefault(context.payerId(), List.of());
        List<Integer> chosen = request.payment(key).handCardIndices();
        String requiredName = cost.sameName() && !chosen.isEmpty() && chosen.getFirst() < hand.size()
                ? hand.get(chosen.getFirst()).getName() : null;
        List<Integer> valid = new ArrayList<>();
        for (int index = 0; index < hand.size(); index++) {
            Card card = hand.get(index);
            if (!chosen.contains(index) && candidates.contains(card)
                    && (requiredName == null || requiredName.equals(card.getName()))) {
                valid.add(index);
            }
        }
        if (valid.size() < remaining) {
            throw new IllegalStateException("No valid card to discard for the activation cost");
        }
        String label = cost.label() != null ? cost.label() + " " : "";
        String prompt = "Choose a " + label + "card to " + cost.payVerb() + " as an activation cost"
                + (cost.requiredCount(request.x()) > 1 ? " (" + remaining + " remaining)." : ".");
        gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.DiscardCostChoice(context.payerId(), valid,
                prompt));
    }

    /**
     * The objects that pay each of {@code costs}, as {@code request} names them, each set checked against its cost
     * before any is paid (CR 601.2h via 602.2b). Indices name cards of the payer's hand and graveyard as they are now,
     * card ids cards in a graveyard or in exile; a cost that sacrifices every matching permanent takes them all.
     */
    List<CostObjects> validate(CostContext context, List<CostEffect> costs, ActivationRequest request) {
        List<CostObjects> objects = new ArrayList<>(costs.size());
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            CostObjects named = objectsOf(context, cost, request.payment(CostKey.ability(part)), request.x());
            if (!paidOutsideHandlers(cost)) {
                validate(context, cost, request.x(), named);
            }
            objects.add(named);
        }
        return objects;
    }

    private <C extends CostEffect> void validate(CostContext context, C cost, int xValue, CostObjects objects) {
        costHandlerRegistry.handlerFor(cost).validate(context, cost, xValue, objects);
    }

    private <C extends CostEffect> CostObjects objectsOf(CostContext context, C cost, CostPayment payment,
                                                         int xValue) {
        GameData gameData = context.gameData();
        if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.allForm() && payment.isEmpty()) {
            return costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue);
        }
        List<Card> graveyardCards = new ArrayList<>(cardsAt(gameData.playerGraveyards.get(context.payerId()),
                payment.graveyardCardIndices(), "graveyard"));
        List<Card> exiledCards = new ArrayList<>();
        for (UUID cardId : payment.cardIds()) {
            Card inGraveyard = graveyardCard(gameData, cardId);
            if (inGraveyard != null) {
                graveyardCards.add(inGraveyard);
                continue;
            }
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled == null) {
                throw new IllegalStateException("That card is no longer there");
            }
            exiledCards.add(exiled.card());
        }
        return new CostObjects(payment.permanentIds(),
                cardsAt(gameData.playerHands.get(context.payerId()), payment.handCardIndices(), "hand"),
                graveyardCards, exiledCards);
    }

    private static Card graveyardCard(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                if (card.getId().equals(cardId)) {
                    return card;
                }
            }
        }
        return null;
    }

    private static List<Card> cardsAt(List<Card> zone, List<Integer> indices, String zoneName) {
        if (new HashSet<>(indices).size() != indices.size()) {
            throw new IllegalStateException("The same " + zoneName + " card can't pay a cost twice");
        }
        List<Card> cards = new ArrayList<>(indices.size());
        for (int index : indices) {
            if (zone == null || index < 0 || index >= zone.size()) {
                throw new IllegalStateException("Invalid " + zoneName + " card index");
            }
            cards.add(zone.get(index));
        }
        return cards;
    }

    /**
     * Asks, before anything is paid, the death replacement questions (CR 616.1) of the permanents {@code costs}
     * sacrifice with {@code objects} and of the Lich's Duel Mastery their life payments would sacrifice instead
     * (paying life is losing it, CR 119.4). When one is asked, nothing is paid and the activation is to be made again
     * with {@code request} once every answer is in ({@link GameData.ActivationReplay}); the sacrifices then consume
     * the answers.
     *
     * @return {@code true} when the activation stopped to ask
     */
    boolean askDeparturesFirst(CostContext context, List<CostEffect> costs, List<CostObjects> objects,
                               ActivationRequest request) {
        GameData gameData = context.gameData();
        List<DepartureIntent> asked = new ArrayList<>();
        int lifePayment = 0;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (cost instanceof PayLifeCost life) {
                lifePayment += lifeCostHandler().amount(context, life, request.x());
            } else if (!paidOutsideHandlers(cost)
                    && costHandlerRegistry.handlerFor(cost) instanceof SacrificeCostHandler<?>) {
                objects.get(part).permanentIds().forEach(id -> asked.add(DepartureIntent.sacrifice(id)));
            }
        }
        DepartureIntent lifeSacrifice = lifePayment > 0
                ? lifeSupport.lifeLossSacrifice(gameData, context.payerId(), lifePayment) : null;
        if (lifeSacrifice != null && !asked.contains(lifeSacrifice)) {
            asked.add(lifeSacrifice);
        }
        if (asked.isEmpty() || !departureService.askBeforePayment(gameData, DepartureBatch.of(asked))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = new GameData.ActivationReplay(context.payer(), request);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        return true;
    }

    /**
     * Pays each of {@code costs} with its {@code objects}, which {@link #validate} accepted, in order. The objects of
     * one cost move together, as one batch of events, so a "one or more" trigger sees them once (The Gitrog Monster);
     * the abilities a payment triggers wait until the ability is on the stack (CR 603.3).
     *
     * @return the X of the ability once its costs are paid: {@code xValue}, unless a hand-card cost gives the paid
     *         cards' mana value as X, or a sacrifice cost the sacrificed permanent's mana value, power or toughness
     *         ("X is the sacrificed creature's power")
     */
    int pay(CostContext context, List<CostEffect> costs, int xValue, List<CostObjects> objects) {
        int abilityX = xValue;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (paidOutsideHandlers(cost)) {
                continue;
            }
            int stackBefore = context.gameData().stack.size();
            PaidCost paid;
            context.gameData().rulesEvents.beginBatch();
            try {
                paid = pay(context, cost, xValue, objects.get(part));
            } finally {
                context.gameData().rulesEvents.endBatch();
            }
            AbilityActivationService.deferActivatedAbilityCostTriggers(context.gameData(), stackBefore);
            if (paid.xValue() != null && (cost instanceof HandCardCost hand && hand.trackManaValue()
                    || cost instanceof SacrificePermanentCost sacrifice && sacrifice.tracksSacrificedValue())) {
                abilityX = paid.xValue();
            }
        }
        return abilityX;
    }

    private <C extends CostEffect> PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        return costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }

    /** Any life cost, to find the life cost's handler by. */
    private static final PayLifeCost LIFE_COST_KEY = new PayLifeCost(0);

    private PayLifeCostHandler lifeCostHandler() {
        return (PayLifeCostHandler) costHandlerRegistry.handlerFor(LIFE_COST_KEY);
    }
}
