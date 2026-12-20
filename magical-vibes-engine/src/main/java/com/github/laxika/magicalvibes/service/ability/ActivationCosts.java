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
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.ExileArtifactsWithTotalManaValueCost;
import com.github.laxika.magicalvibes.model.effect.ExileInstantOrSorcerySpellCost;
import com.github.laxika.magicalvibes.model.effect.PayMulticoloredSourceManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealChosenPlayerCost;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.cost.CraftMaterialCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealXCardsFromHandCostHandler;
import com.github.laxika.magicalvibes.model.effect.SacrificeSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.ExileSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromGrantingPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveTimeCounterFromPermanentOrSuspendedCardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.TapEnchantedPermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapGrantingEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.UntapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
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
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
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
 * {@link CostHandler}. Cost modifiers ({@link ActivationCostModifierEffect}) belong to the mana cost, so they take no
 * objects and no handler pays them.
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
    private final GameQueryService gameQueryService;
    private final PermanentSacrificePaymentSupport sacrificeSupport;

    public ActivationCosts(CostHandlerRegistry costHandlerRegistry, @Lazy LifeSupport lifeSupport,
                           @Lazy DepartureService departureService, @Lazy PlayerInputService playerInputService,
                           @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                           @Lazy GameMutationCoordinator mutationCoordinator,
                           @Lazy GameQueryService gameQueryService,
                           @Lazy PermanentSacrificePaymentSupport sacrificeSupport) {
        this.gameQueryService = gameQueryService;
        this.sacrificeSupport = sacrificeSupport;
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

    /** Whether {@code cost} takes no objects and no handler pays it: a change to the mana cost. */
    private static boolean paidOutsideHandlers(CostEffect cost) {
        return cost instanceof ActivationCostModifierEffect;
    }

    /**
     * Whether {@code cost} is part of the ability's mana payment, paid through its handler with the mana and before
     * it ({@link #payWithMana}) rather than with the costs paid after the mana: one mana of a kind the pool must hold
     * ({Z}).
     */
    static boolean paidWithMana(CostEffect cost) {
        return cost instanceof PayMulticoloredSourceManaCost;
    }

    /**
     * Pays the costs of {@code costs} that are part of the mana payment ({@link #paidWithMana}) through their
     * handlers, as the ability's mana is paid and before the rest of it, so the mana they take isn't spent on it.
     */
    void payWithMana(CostContext context, List<CostEffect> costs, int xValue) {
        for (CostEffect cost : costs) {
            if (paidWithMana(cost)) {
                payWithHandler(context, cost, xValue, CostObjects.NONE);
            }
        }
    }

    /**
     * Refuses an activation of {@code ability} one of whose {@code costs} can't be paid with the X {@code xValue},
     * whatever objects would be chosen for it, before any of them is chosen (CR 601.2h via 602.2b, 118.3). Every route
     * asks this, a permanent's activation and the AI's dry run of one too: {@code context} names the permanent whose
     * ability it is, or none for an ability of a card in another zone. Waterbend, which no {@link CostHandler} pays,
     * is checked by the permanent's route itself.
     */
    void requirePayable(CostContext context, ActivatedAbility ability, List<CostEffect> costs, int xValue) {
        boolean manaAbility = AbilityActivationService.isManaAbility(ability);
        context = context.withAbility(ability);
        for (CostEffect cost : costs) {
            if (!paidOutsideHandlers(cost) && costHandlerRegistry.find(cost).isPresent()) {
                requirePayable(context, ability, cost, xValue, manaAbility);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> void requirePayable(CostContext context, ActivatedAbility ability, C cost,
                                                       int xValue, boolean manaAbility) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        GameData gameData = context.gameData();
        switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.anyNumberForm() || exile.allForm() -> {
            }
            case ExileCardsFromGraveyardCost exile when exile.oneFromYourGraveyard() -> {
                if (handler.candidates(context, cost, xValue).graveyardCards().isEmpty()) {
                    throw new IllegalStateException("No " + AbilityActivationService.graveyardExileFilterLabel(
                            exile.requiredType(), exile.predicate()) + "card in graveyard to exile");
                }
            }
            case ExileCardsFromGraveyardCost exile when exile.fromSingleGraveyard() -> {
                if (!handler.canPay(context, cost, xValue)) {
                    throw new IllegalStateException("Not enough matching cards in a single graveyard to exile");
                }
            }
            case ExileCardsFromGraveyardCost exile -> {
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
                    String label = hand.label() != null ? hand.label() + " " : "";
                    throw new IllegalStateException("Must " + hand.payVerb() + " a " + label
                            + "card to activate ability");
                }
            }
            // Karn's Sylex prohibits paying life for an ability that isn't a mana ability only.
            case PayLifeCost life -> lifeCostHandler().validate(context, life, xValue, manaAbility);
            case SacrificeSelfCost ignored -> {
                Permanent source = sourcePermanent(context);
                if (source != null && !gameQueryService.canSacrificePermanentForCosts(gameData, source)) {
                    throw new IllegalStateException("Players can't sacrifice this permanent to activate abilities");
                }
                handler.validate(context, cost, xValue, CostObjects.NONE);
            }
            case ForageCost ignored -> requireCanPay(handler, context, cost, xValue,
                    "Cannot forage without a Food or three graveyard cards");
            case RemoveTimeCounterFromPermanentOrSuspendedCardCost ignored -> requireCanPay(handler, context, cost,
                    xValue, "No permanent you control or suspended card you own has a time counter to remove");
            case ExileTopCardOfGraveyardCost ignored -> requireCanPay(handler, context, cost, xValue,
                    "No card in graveyard to exile");
            case PutCardExiledWithSourceIntoGraveyardCost ignored -> requireCanPay(handler, context, cost, xValue,
                    "No card is exiled with this permanent");
            case PutOpponentOwnedExiledCardIntoGraveyardCost ignored -> requireCanPay(handler, context, cost, xValue,
                    "No card an opponent owns is in exile");
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> requireCanPay(handler, context, cost, xValue,
                    "Not enough cards in graveyard to pay the library cost (need " + bottom.count() + ")");
            case CollectEvidenceCost evidence -> requireCanPay(handler, context, cost, evidence.minimumManaValue(),
                    "Not enough value in graveyard to pay the evidence cost (need " + evidence.minimumManaValue()
                            + ")");
            case DiscardRandomCardCost random -> {
                if (gameData.playerHands.getOrDefault(context.payerId(), List.of()).size() < random.count()) {
                    throw new IllegalStateException("Must have " + random.count()
                            + " cards to discard at random to activate ability");
                }
                handler.validate(context, cost, xValue, CostObjects.NONE);
            }
            case RemoveXCountersFromSourceCost all when all.all() -> {
            }
            case RemoveCounterFromSourceCost ignored ->
                    handler.validate(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveCounterFromGrantingPermanentCost ignored ->
                    handler.validate(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveXCountersFromSourceCost ignored ->
                    handler.validate(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveOneOrMoreCountersFromSourceCost ignored ->
                    handler.validate(context, cost, xValue, ownObjects(context, cost, ability));
            case ExileSourceEquipmentCost ignored -> handler.validate(context, cost, 0, ownObjects(context, cost, ability));
            case UnattachSourceEquipmentCost ignored ->
                    handler.validate(context, cost, 0, ownObjects(context, cost, ability));
            case TapGrantingEquipmentCost ignored -> handler.validate(context, cost, 0, ownObjects(context, cost, ability));
            case SacrificeSourceEquipmentCost ignored ->
                    handler.validate(context, cost, 0, ownObjects(context, cost, ability));
            case TapEnchantedPermanentCost ignored -> handler.validate(context, cost, xValue, CostObjects.NONE);
            case MillControllerCost ignored -> handler.validate(context, cost, xValue, CostObjects.NONE);
            case ExileTopCardOfLibraryCost ignored -> handler.validate(context, cost, xValue, CostObjects.NONE);
            case PutCounterOnSourceCost ignored -> handler.validate(context, cost, 0, CostObjects.NONE);
            case ExileArtifactsWithTotalManaValueCost artifacts -> requireCanPay(handler, context, cost, xValue,
                    "Must control at least " + artifacts.minimumCount() + " other artifacts to exile as a cost");
            case CraftMaterialCost craft -> requireCanPay(handler, context, cost, xValue,
                    ((CraftMaterialCostHandler) handler).cannotPayMessage(craft));
            case ExileInstantOrSorcerySpellCost spell -> requireCanPay(handler, context, cost, xValue,
                    spell.anySpell() ? "No spell you control to exile from the stack"
                            : "No instant or sorcery spell you control to exile from the stack");
            case RevealTwoCardsSharingColorCost ignored -> requireCanPay(handler, context, cost, xValue,
                    "Must reveal two cards that share a color to activate ability");
            case RevealXCardsFromHandCost reveal -> requireCanPay(handler, context, cost, xValue,
                    ((RevealXCardsFromHandCostHandler) handler).cannotPayMessage(context, reveal, xValue));
            case RevealChosenPlayerCost ignored -> handler.validate(context, cost, xValue, CostObjects.NONE);
            case SacrificePermanentCost sacrifice when sacrifice.halfForm() -> throw new IllegalStateException(
                    "Sacrificing half the matching permanents is a spell's additional cost only");
            default -> {
                if (handler instanceof ChosenPermanentsCostHandler<?> chosen) {
                    if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.sacrificesChosenCreature()
                            && !gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
                        throw new IllegalStateException("Players can't sacrifice creatures to activate abilities");
                    }
                    ChosenPermanentsCostHandler<C> permanents = (ChosenPermanentsCostHandler<C>) chosen;
                    CostContext judged = context.withSourceTapsToo(untapsAlongsideTap(cost, ability));
                    if (!permanents.canPay(judged, cost, xValue)) {
                        throw new IllegalStateException(permanents.cannotPayMessage(judged, cost, xValue));
                    }
                } else if (!handler.canPay(context, cost, xValue)) {
                    handler.validate(context, cost, xValue, CostObjects.NONE);
                    throw new IllegalStateException("That activation cost can't be paid");
                }
            }
        }
    }

    /** Refuses {@code cost} with {@code message} unless its handler could pay it with the X {@code xValue}. */
    private static <C extends CostEffect> void requireCanPay(CostHandler<C> handler, CostContext context, C cost,
                                                             int xValue, String message) {
        if (!handler.canPay(context, cost, xValue)) {
            throw new IllegalStateException(message);
        }
    }

    /**
     * Whether {@code cost} untaps permanents for an ability whose cost has {T} too, so its source, tapped by the same
     * payment, may be among them (CR 601.2h).
     */
    static boolean untapsAlongsideTap(CostEffect cost, ActivatedAbility ability) {
        return cost instanceof UntapMultiplePermanentsCost && ability.isRequiresTap();
    }

    /**
     * The objects {@code ability} names for {@code cost} itself, which aren't chosen: the permanent that granted the
     * ability for a cost on the granting Equipment or removing counters from the granting permanent (the permanent
     * whose ability it is, for unattaching its own Equipment), none otherwise.
     */
    static CostObjects ownObjects(CostContext context, CostEffect cost, ActivatedAbility ability) {
        UUID granter = ability.getGrantSourcePermanentId();
        return switch (cost) {
            case RemoveCounterFromGrantingPermanentCost ignored -> permanentsOf(granter);
            case RemoveXCountersFromSourceCost counters when counters.fromGrantingEquipment() -> permanentsOf(granter);
            case ExileSourceEquipmentCost ignored -> permanentsOf(granter);
            case TapGrantingEquipmentCost ignored -> permanentsOf(granter);
            case SacrificeSourceEquipmentCost ignored -> permanentsOf(granter);
            case UnattachSourceEquipmentCost ignored ->
                    permanentsOf(granter != null ? granter : context.sourcePermanentId());
            default -> CostObjects.NONE;
        };
    }

    private static CostObjects permanentsOf(UUID permanentId) {
        return permanentId == null ? CostObjects.NONE : CostObjects.permanents(List.of(permanentId));
    }

    private Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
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
     * card ids cards in a graveyard or in exile; a cost that sacrifices every matching permanent takes them all. No
     * permanent is sacrificed for two costs.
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
        requireDistinctSacrifices(costs, objects);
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
        List<Card> stackCards = new ArrayList<>();
        for (UUID cardId : payment.cardIds()) {
            Card inGraveyard = graveyardCard(gameData, cardId);
            if (inGraveyard != null) {
                graveyardCards.add(inGraveyard);
                continue;
            }
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                exiledCards.add(exiled.card());
                continue;
            }
            stackCards.add(gameData.stack.stream()
                    .map(StackEntry::getCard)
                    .filter(card -> card.getId().equals(cardId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("That card is no longer there")));
        }
        return new CostObjects(payment.permanentIds(),
                cardsAt(gameData.playerHands.get(context.payerId()), payment.handCardIndices(), "hand"),
                graveyardCards, exiledCards, List.of(), stackCards);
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
     * What paying an activation's costs left: each cost's payment at its position ({@link PaidCost#NOTHING} for one
     * no handler paid), and the X of the ability once they are paid.
     */
    record Payment(List<PaidCost> paid, int xValue) {
    }

    /**
     * Pays each of {@code costs} of {@code ability} with its {@code objects}, which were checked before anything was
     * paid, through its handler (CR 601.2h via 602.2b): first every cost that has no random element and moves no card
     * from a library to a public zone, in order, the permanents sacrificed for every cost sacrificed together as one
     * event at the end of them (CR 603.10a: their dies triggers see one another leave), then the random and library
     * ones. A cost named with no objects takes those the ability names for it itself ({@link #ownObjects}): its
     * source, the permanent that granted it, the Equipment attached to it. The objects of one cost move together, as
     * one batch of events, so a "one or more" trigger sees them once (The Gitrog Monster); the abilities a payment
     * triggers wait until the ability is on the stack (CR 603.3). A cost no handler pays is paid by its route.
     *
     * @param xValue the ability's X as its costs are paid; a cost that gives the ability its X ("X is the discarded
     *               card's mana value", "the sacrificed creature's power", "the number of counters removed") sets it
     *               for the costs after it and for the ability
     */
    Payment pay(CostContext context, ActivatedAbility ability, List<CostEffect> costs, int xValue,
                List<CostObjects> objects) {
        GameData gameData = context.gameData();
        List<PaidCost> paid = new ArrayList<>(java.util.Collections.nCopies(costs.size(), PaidCost.NOTHING));
        List<Integer> sacrifices = new ArrayList<>();
        List<Integer> paidLast = new ArrayList<>();
        int abilityX = xValue;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (paidOutsideHandlers(cost) || paidWithMana(cost) || costHandlerRegistry.find(cost).isEmpty()) {
                continue;
            }
            CostObjects named = objectsFor(context, ability, cost, objects.get(part));
            if (sacrifices(cost, named)) {
                sacrifices.add(part);
            } else if (paidAfterOthers(cost)) {
                paidLast.add(part);
            } else {
                abilityX = payOne(context, cost, part, abilityX, named, paid);
            }
        }
        if (!sacrifices.isEmpty()) {
            // The source is named first and the Equipment that granted the ability last, as one batch.
            sacrifices.sort(java.util.Comparator.comparingInt(part -> costs.get(part) instanceof SacrificeSelfCost ? 0
                    : costs.get(part) instanceof SacrificeSourceEquipmentCost ? 2 : 1));
            int stackBefore = gameData.stack.size();
            int[] runningX = {abilityX};
            sacrificeSupport.together(gameData, () -> {
                for (int part : sacrifices) {
                    CostEffect cost = costs.get(part);
                    PaidCost payment = payWithHandler(context, cost, runningX[0],
                            objectsFor(context, ability, cost, objects.get(part)));
                    paid.set(part, payment);
                    runningX[0] = xAfter(cost, payment, runningX[0]);
                }
                return null;
            });
            abilityX = runningX[0];
            AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        }
        for (int part : paidLast) {
            CostEffect cost = costs.get(part);
            abilityX = payOne(context, cost, part, abilityX, objectsFor(context, ability, cost, objects.get(part)),
                    paid);
        }
        return new Payment(List.copyOf(paid), abilityX);
    }

    /** Pays {@code cost} at {@code part} with {@code objects} as one batch of events; returns the ability's X after. */
    private int payOne(CostContext context, CostEffect cost, int part, int xValue, CostObjects objects,
                       List<PaidCost> paid) {
        GameData gameData = context.gameData();
        int stackBefore = gameData.stack.size();
        PaidCost payment;
        gameData.rulesEvents.beginBatch();
        try {
            payment = payWithHandler(context, cost, xValue, objects);
        } finally {
            gameData.rulesEvents.endBatch();
        }
        AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        paid.set(part, payment);
        return xAfter(cost, payment, xValue);
    }

    /**
     * The objects that pay {@code cost}: those {@code named} for it, or those the ability names for it itself (its
     * source, the permanent that granted it) when nothing is named or only the kinds of counter to remove from them.
     */
    private CostObjects objectsFor(CostContext context, ActivatedAbility ability, CostEffect cost,
                                   CostObjects named) {
        if (!named.isEmpty()) {
            return named;
        }
        CostObjects own = ownObjects(context, cost, ability);
        return named.counterKinds().isEmpty() ? own : CostObjects.counters(own.permanentIds(), named.counterKinds());
    }

    /** Whether paying {@code cost} with {@code objects} sacrifices them. */
    private boolean sacrifices(CostEffect cost, CostObjects objects) {
        return cost instanceof SacrificeSelfCost || cost instanceof SacrificeSourceEquipmentCost
                || cost instanceof ForageCost && !objects.permanentIds().isEmpty()
                || costHandlerRegistry.handlerFor(cost) instanceof SacrificeCostHandler<?>;
    }

    /**
     * Whether {@code cost} has a random element or moves cards from a library to a public zone, so it is paid after
     * the activation's other costs (CR 601.2h).
     */
    static boolean paidAfterOthers(CostEffect cost) {
        return cost instanceof DiscardRandomCardCost || cost instanceof MillControllerCost
                || cost instanceof ExileTopCardOfLibraryCost;
    }

    /**
     * The ability's X once {@code cost} is paid as {@code payment}: the value the payment read, for a cost that gives
     * the ability its X; {@code xValue} otherwise.
     */
    private static int xAfter(CostEffect cost, PaidCost payment, int xValue) {
        boolean givesX = cost instanceof HandCardCost hand && hand.trackManaValue()
                || cost instanceof SacrificePermanentCost sacrifice && sacrifice.tracksSacrificedValue()
                || cost instanceof SacrificeSelfCost self && self.trackPower()
                || cost instanceof RemoveXCountersFromSourceCost counters && counters.all()
                || cost instanceof ExileArtifactsWithTotalManaValueCost;
        return givesX && payment.xValue() != null ? payment.xValue() : xValue;
    }

    /**
     * Refuses objects that pay two of {@code costs}' sacrifices with one permanent: once sacrificed it is in a
     * graveyard, so it can't pay the other (CR 701.21a, 118.3).
     */
    static void requireDistinctSacrifices(List<CostEffect> costs, List<CostObjects> objects) {
        java.util.Set<UUID> sacrificed = new HashSet<>();
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (cost instanceof SacrificePermanentCost || cost instanceof ForageCost
                    || cost.sacrificesChosenPermanent()) {
                for (UUID permanentId : objects.get(part).permanentIds()) {
                    if (!sacrificed.add(permanentId)) {
                        throw new IllegalStateException("That permanent is already being sacrificed");
                    }
                }
            }
        }
    }

    private <C extends CostEffect> PaidCost payWithHandler(CostContext context, C cost, int xValue,
                                                           CostObjects objects) {
        return costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }

    /** Any life cost, to find the life cost's handler by. */
    private static final PayLifeCost LIFE_COST_KEY = new PayLifeCost(0);

    private PayLifeCostHandler lifeCostHandler() {
        return (PayLifeCostHandler) costHandlerRegistry.handlerFor(LIFE_COST_KEY);
    }
}
