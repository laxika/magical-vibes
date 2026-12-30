package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnFaceUpRequest;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.SacrificeCostHandler;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Turns a face-down permanent face up: as the special action its controller takes for its morph, disguise or mana cost
 * (CR 116.2b), or as an effect turns it up.
 */
@Service
@RequiredArgsConstructor
public class TurnFaceUpService {

    /** What a permanent an effect turns face up must be: a creature now, a creature card, or anything. */
    public enum TypeCheck { EFFECTIVE_CREATURE, ORIGINAL_CREATURE, NONE }

    private final GameQueryService gameQueryService;
    private final CastingCostService castingCostService;
    private final PotentialManaService potentialManaService;
    private final AmountEvaluationService amountEvaluationService;
    private final CostHandlerRegistry costHandlerRegistry;
    private final PrePaymentQuestions prePaymentQuestions;
    private final SpecialActionPayments specialActionPayments;
    private final TurnFaceUpCopyService turnFaceUpCopyService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final StateBasedActionService stateBasedActionService;
    private final TurnProgressionService turnProgressionService;
    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    /**
     * Turns {@code player}'s face-down permanent at {@code permanentIndex} of their battlefield face up, revealing
     * the hand card at {@code revealedHandCardIndex} or paying with {@code costPermanentIds} where its morph cost asks.
     */
    public void turnFaceUp(GameData gameData, Player player, int permanentIndex, Integer revealedHandCardIndex,
                           List<UUID> costPermanentIds) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        if (battlefield == null || permanentIndex < 0 || permanentIndex >= battlefield.size()) {
            throw new IllegalArgumentException("Invalid permanent index");
        }
        Permanent permanent = battlefield.get(permanentIndex);
        turnFaceUpAndCheckState(gameData, player, permanent, new TurnFaceUpRequest(permanent.getId(),
                revealedHandCardIndex, costPermanentIds, null, null));
    }

    /**
     * Makes {@code request} again with the answer it stopped for: the X, the payment method, or the death replacements
     * of what its costs sacrifice (CR 616.1), which the payments then consume.
     */
    public void turnFaceUpAgain(GameData gameData, Player player, TurnFaceUpRequest request) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        Permanent permanent = gameQueryService.findPermanentById(gameData, request.permanentId());
        if (battlefield == null || permanent == null || !battlefield.contains(permanent)) {
            throw new IllegalStateException("Permanent is no longer controlled by the player");
        }
        turnFaceUpAndCheckState(gameData, player, permanent, request);
    }

    private void turnFaceUpAndCheckState(GameData gameData, Player player, Permanent permanent,
                                         TurnFaceUpRequest request) {
        turnFaceUp(gameData, player, permanent, request);
        // State-based actions are checked before the player next receives priority (CR 704.3), e.g. an aura it no
        // longer may enchant falls off. While a face-up choice is still pending (Vesuvan Shapeshifter's copy choice), the
        // permanent is not yet in its final state, so the check waits until the choice completes.
        if (!gameData.interaction.isAwaitingInput()) {
            stateBasedActionService.performStateBasedActions(gameData);
        }
    }

    /**
     * Turns {@code permanent} face up as an effect does, without paying for it, when it passes {@code typeCheck} and
     * nothing keeps it face down.
     */
    public void turnFaceUpWithoutPaying(GameData gameData, Permanent permanent, TypeCheck typeCheck) {
        if (permanent == null || !permanent.isFaceDown()
                || !typeCheckPasses(gameData, permanent, typeCheck)
                || gameQueryService.isTurnFaceUpPrevented(gameData, permanent)) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        if (controllerId == null) {
            return;
        }
        finishTurningFaceUp(gameData, permanent, controllerId, null, false, false);
    }

    /** Turns {@code player}'s face-down {@code permanent} face up as {@code request} says, paying its face-up cost. */
    private void turnFaceUp(GameData gameData, Player player, Permanent permanent, TurnFaceUpRequest request) {
        Boolean payMorphCost = request.payMorphCost();
        Integer xValue = request.xValue();
        if (!permanent.isFaceDown()) {
            throw new IllegalStateException("Permanent is not face down");
        }
        if (gameQueryService.isTurnFaceUpPrevented(gameData, permanent)) {
            throw new IllegalStateException("Permanent can't be turned face up during this turn");
        }
        boolean cloaked = permanent.isCloaked();
        boolean manifestedOrCloaked = permanent.isManifested() || cloaked;
        String morphCost = permanent.getCard().getMorphCost();
        if (manifestedOrCloaked && morphCost != null) {
            boolean normalPayable = permanent.getCard().hasType(CardType.CREATURE)
                    && canPayTurnFaceUpManaCost(gameData, player.getId(), permanent, false);
            boolean morphPayable = canPayTurnFaceUpManaCost(gameData, player.getId(), permanent, true);
            if (payMorphCost == null && normalPayable && morphPayable) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        player.getId(), permanent.getId(), null,
                        new ChoiceContext.TurnFaceUpCostChoice(request),
                        List.of("Mana cost", "Morph cost"), "Choose how to turn the creature face up."));
                return;
            }
            if (Boolean.TRUE.equals(payMorphCost) || (payMorphCost == null && !normalPayable && morphPayable)) {
                manifestedOrCloaked = false;
            }
        }
        String faceUpCost = manifestedOrCloaked
                ? gameData.manaCostStringOf(permanent.getCard()) : morphCost;
        if (manifestedOrCloaked && !permanent.getCard().hasType(CardType.CREATURE)) {
            throw new IllegalStateException("Face-down permanent is not a creature card");
        }
        if (!manifestedOrCloaked && permanent.getCard().isSpellmorph()) {
            throw new IllegalStateException("Spellmorph cards are cast from the battlefield instead");
        }
        if ((!manifestedOrCloaked && morphCost == null) || (manifestedOrCloaked && faceUpCost == null)
                || (!manifestedOrCloaked && (gameData.losesAllAbilitiesByEffect(permanent)
                || gameQueryService.computeStaticBonus(gameData, permanent).losesAllAbilities()))) {
            throw new IllegalStateException("Permanent cannot be turned face up");
        }
        Integer handCardIndex = request.handCardIndex();
        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        CostObjects costObjects = new CostObjects(request.costPermanentIds(),
                handCardIndex == null || handCardIndex < 0 || handCardIndex >= hand.size()
                        ? List.of() : List.of(hand.get(handCardIndex)), List.of());
        CostContext costContext = CostContext.turningFaceUp(gameData, player, permanent);
        List<CostEffect> nonManaCosts = manifestedOrCloaked ? List.of() : permanent.getCard().getMorphNonManaCosts();
        nonManaCosts.forEach(cost -> requirePayable(costContext, cost, costObjects));

        ManaCost cost = turnFaceUpManaCost(gameData, player.getId(), permanent, !manifestedOrCloaked);
        List<ManaCost> payableCosts = castingCostService.withinPayableLifeForSpecialAction(
                gameData, player.getId(), cost);
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        if (pool == null) {
            pool = new ManaPool();
        }
        // The X choice keeps the payment method, which isn't asked again once X is chosen.
        Boolean pickedPayment = manifestedOrCloaked ? payMorphCost : Boolean.TRUE;
        ManaPaidFor.SpecialAction turnFaceUp = ManaPaidFor.turnFaceUp(permanent,
                faceUpCost(permanent, !manifestedOrCloaked));
        ManaSpendContext context = specialActionPayments.context(gameData, player.getId(), pool, turnFaceUp);
        if (manifestedOrCloaked && cost.hasX() && xValue == null) {
            // CR 107.3g: a card off the stack treats the {X} in its mana cost as 0, so a manifested or
            // cloaked creature turned face up for its mana cost never asks for X.
            xValue = 0;
        }
        int effectiveXValue = xValue != null ? xValue : 0;
        boolean payableNow = effectiveXValue >= 0 && canPayAny(payableCosts, pool, context, effectiveXValue);
        boolean asksX = cost.hasX() && xValue == null;
        if (asksX || !payableNow) {
            ManaPool potentialPool = potentialManaService.buildManaWindowPool(gameData, player.getId());
            ManaSpendContext potentialContext = specialActionPayments.context(gameData, player.getId(), potentialPool,
                    turnFaceUp);
            int maxX = payableCosts.stream()
                    .mapToInt(payable -> payable.calculateMaxX(potentialPool, potentialContext, 0)).max().orElse(0);
            if (asksX ? maxX <= 0 && !payableNow
                    : !canPayAny(payableCosts, potentialPool, potentialContext, effectiveXValue)) {
                throw new IllegalStateException("Not enough mana to turn the permanent face up");
            }
            beginTurnFaceUpXChoice(gameData, player, permanent, faceUpCost, maxX,
                    request.withPayMorphCost(pickedPayment));
            return;
        }

        Set<UUID> sacrificeIds = nonManaCosts.stream()
                .anyMatch(nonMana -> costHandlerRegistry.handlerFor(nonMana) instanceof SacrificeCostHandler<?>)
                ? new LinkedHashSet<>(request.costPermanentIds()) : Set.of();
        int lifePayments = (int) nonManaCosts.stream().filter(PayLifeCost.class::isInstance).count()
                + SpecialActionPayments.lifePayments(cost, pool, context, effectiveXValue);
        if (prePaymentQuestions.ask(gameData, player, sacrificeIds, lifePayments)) {
            gameData.pendingDeathReplacementChoiceReplay = new GameData.TurnFaceUpReplay(player, request);
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return;
        }
        gameData.priorityPassedBy.clear();
        specialActionPayments.pay(gameData, player.getId(), cost, pool, context, effectiveXValue);
        nonManaCosts.forEach(nonMana ->
                costHandlerRegistry.handlerFor(nonMana).pay(costContext, nonMana, 0, costObjects));
        finishTurningFaceUp(gameData, permanent, player.getId(), xValue, !manifestedOrCloaked, !manifestedOrCloaked);
    }

    /** Refuses {@code objects} that {@code cost}, a part of turning a permanent face up, can't be paid with. */
    private <C extends CostEffect> void requirePayable(CostContext context, C cost, CostObjects objects) {
        GameActionException.throwIfPresent(costHandlerRegistry.handlerFor(cost).check(context, cost, 0, objects));
    }

    private static boolean canPayAny(List<ManaCost> costs, ManaPool pool, ManaSpendContext context, int xValue) {
        return costs.stream().anyMatch(cost -> cost.canPay(pool, context, xValue));
    }

    /**
     * The mana it takes {@code playerId} to turn {@code permanent} face up: its morph or disguise cost's when
     * {@code morphPayment}, else the card's mana cost, as the effects that change it leave it. Cost increases are paid
     * for a cost that has no mana of its own too.
     */
    private ManaCost turnFaceUpManaCost(GameData gameData, UUID playerId, Permanent permanent, boolean morphPayment) {
        Card card = permanent.getCard();
        ManaCost cost = new ManaCost(morphPayment ? card.getMorphCost() : gameData.manaCostStringOf(card));
        int modifier = castingCostService.getTurnFaceUpCostModifier(gameData, playerId, card, permanent.getId());
        if (morphPayment && card.getMorphCostReduction() != null) {
            modifier -= amountEvaluationService.evaluate(gameData, card.getMorphCostReduction(),
                    AmountContext.forCasting(playerId));
        }
        if (faceUpCost(permanent, morphPayment) == ManaPaidFor.FaceUpCost.MORPH) {
            // Disguise is a separate keyword from morph, so "morph costs" effects leave it alone, however the
            // permanent became face down (CR 701.40d, 701.58d).
            modifier += castingCostService.getMorphCostModifier(gameData, playerId, card);
        }
        if (modifier > 0) {
            cost = cost.increasedBy(new ManaCost("{" + modifier + "}"));
        } else if (modifier < 0) {
            cost = cost.reducedBy(new ManaCost("{" + -modifier + "}"));
        }
        cost = castingCostService.applyManaCostPaymentAlternatives(gameData, playerId, cost);
        return gameQueryService.canPayBlackManaWithLife(gameData, playerId) ? cost.withBlackManaAsPhyrexian() : cost;
    }

    private boolean canPayTurnFaceUpManaCost(GameData gameData, UUID playerId, Permanent permanent,
                                             boolean morphPayment) {
        if (!morphPayment && gameData.manaCostStringOf(permanent.getCard()) == null) {
            return false;
        }
        ManaPool actualPool = gameData.playerManaPools.get(playerId);
        ManaPool pool = actualPool == null ? new ManaPool() : actualPool;
        return canPayAny(castingCostService.withinPayableLifeForSpecialAction(gameData, playerId,
                turnFaceUpManaCost(gameData, playerId, permanent, morphPayment)), pool,
                specialActionPayments.context(gameData, playerId, pool,
                        ManaPaidFor.turnFaceUp(permanent, faceUpCost(permanent, morphPayment))), 0);
    }

    /**
     * The cost paid to turn {@code permanent} face up: its morph or disguise cost when {@code payingFaceUpAbilityCost}
     * (a cloaked or manifested card with morph or disguise may be turned face up for it, CR 701.58c, 701.58d),
     * otherwise the mana cost of the manifested or cloaked card.
     */
    private static ManaPaidFor.FaceUpCost faceUpCost(Permanent permanent, boolean payingFaceUpAbilityCost) {
        if (payingFaceUpAbilityCost) {
            return permanent.isFaceDownWard() || permanent.getCard().hasKeyword(Keyword.DISGUISE)
                    ? ManaPaidFor.FaceUpCost.DISGUISE : ManaPaidFor.FaceUpCost.MORPH;
        }
        return permanent.isCloaked()
                ? ManaPaidFor.FaceUpCost.CLOAKED_MANA_COST : ManaPaidFor.FaceUpCost.MANIFESTED_MANA_COST;
    }

    private boolean typeCheckPasses(GameData gameData, Permanent permanent, TypeCheck typeCheck) {
        return switch (typeCheck) {
            case EFFECTIVE_CREATURE -> gameQueryService.isCreature(gameData, permanent);
            case ORIGINAL_CREATURE -> permanent.getOriginalCard().hasType(CardType.CREATURE);
            case NONE -> true;
        };
    }

    private void finishTurningFaceUp(GameData gameData, Permanent permanent, UUID controllerId,
                                     Integer xValue, boolean autoPass, boolean paidTurnFaceUpCost) {
        permanent.turnFaceUp();
        // An effect that turns up a creature that "has not been turned face up" is over for it (Illusionary Mask).
        permanent.setTurnsFaceUpOnDamageOrTap(false);
        turnFaceUpCopyService.applyTurnFaceUpReplacements(gameData, controllerId, permanent, paidTurnFaceUpCost,
                xValue != null ? xValue : 0);
        if (turnFaceUpCopyService.prepareChoice(gameData, permanent, controllerId, paidTurnFaceUpCost)) {
            return;
        }
        gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), " is turned face up."));
        turnFaceUpCopyService.turnedFaceUp(gameData, permanent, controllerId, xValue != null ? xValue : 0);
        if (autoPass) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    private void beginTurnFaceUpXChoice(GameData gameData, Player player, Permanent permanent,
                                        String morphCost, int maxX, TurnFaceUpRequest request) {
        GameText.ObjectRef name = FaceDownVisibility.ref(gameData, permanent);
        GameText prompt = GameText.builder().text("Choose a value for X to turn ").ref(name)
                .text(" face up (" + morphCost + ").").build();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.TurnFaceUpXValueChoice(
                player.getId(), request, morphCost, maxX, prompt, GameText.of(name)));
    }
}
