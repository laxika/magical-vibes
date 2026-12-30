package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;
import com.github.laxika.magicalvibes.service.spell.CastCosts;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/**
 * How an AI answers the mana questions of its own cast that the cast session asks: its payment step
 * ({@link CastStep#PAYMENT}), how many Phyrexian mana symbols it pays with life ({@link CastStep#PHYREXIAN}) and how
 * often it pays a multikicker or another repeatable cost ({@link CastStep#REPEATS}, the live AI only). The
 * live AI and the MCTS simulator share it and differ only in how a mana source is tapped: the live AI through its game
 * actions, the simulator on the simulated game itself, each passed as an {@link AiManaManager.ManaTapAction}.
 */
public final class AiCastPayment {

    private final AiManaManager manaManager;
    private final GameQueryService gameQueryService;
    private final CastingCostService castingCostService;

    public AiCastPayment(AiManaManager manaManager, GameQueryService gameQueryService,
                         CastingCostService castingCostService) {
        this.manaManager = manaManager;
        this.gameQueryService = gameQueryService;
        this.castingCostService = castingCostService;
    }

    /**
     * The key {@code playerId} answers the payment step {@code choice} asks with (CR 601.2g, 601.2h):
     * {@link CastAnnouncer#PAY} once its mana sources are tapped for the cast's total cost and its pool covers it,
     * else the answer that doesn't pay ({@link CastAnnouncer#declinedPayment}). A cast that must be made if able may offer no "Don't cast it": when no plan
     * pays it, it is answered to be paid with nothing tapped, and is asked again with that offer. {@code worthIt} is
     * asked only of a cast that may be declined, before anything is tapped:
     * a cast not worth its mana is not paid. {@code null} when a mana ability asks a question of its own, answered
     * before this step is asked again: then {@code tappedBefore}, as the pool may cover the cost by now.
     */
    public String answerPayment(GameData gameData, UUID playerId, PendingInteraction.ColorChoice choice,
                                boolean tappedBefore, BooleanSupplier worthIt, AiManaManager.ManaTapAction tap) {
        ChoiceContext.CastStepChoice step = (ChoiceContext.CastStepChoice) choice.context();
        if (tappedBefore && step.manaDue() != null && covers(gameData, playerId, step.manaDue())) {
            return CastAnnouncer.PAY;
        }
        String decline = CastAnnouncer.declinedPayment(choice.keys());
        boolean mustPay = decline == null;
        boolean pay = (mustPay || worthIt.getAsBoolean())
                && floatManaForCastPayment(gameData, playerId, step, tap) || mustPay;
        if (gameData.interaction.activeInteraction() != choice) {
            return null;
        }
        return pay ? CastAnnouncer.PAY : decline;
    }

    /**
     * Taps {@code playerId}'s mana sources for the total cost of the cast {@code step} asks to pay (CR 601.2f,
     * 601.2g), as the engine's payment found it ({@link ManaDue}). Returns whether their mana pool then covers that
     * cost. Nothing is tapped for a cost they can't pay. A cost the pool already covers is one the engine still found
     * short, so it isn't paid; nor is one no mana can pay. One of its targets is tapped only when the other sources
     * fall short, and what a cost
     * gives up only when they still do; what a cost taps never is.
     */
    public boolean floatManaForCastPayment(GameData gameData, UUID playerId, ChoiceContext.CastStepChoice step,
                                           AiManaManager.ManaTapAction tap) {
        ManaDue due = step.manaDue();
        if (due == null || covers(gameData, playerId, due)) {
            return false;
        }
        CastRequest request = step.cast().request();
        Set<UUID> given = new HashSet<>(request.convokeCreatureIds() == null ? List.of()
                : request.convokeCreatureIds());
        request.costPayments().forEach(payment -> given.addAll(payment.permanentIds()));
        Set<UUID> named = new HashSet<>(given);
        if (request.targetId() != null) {
            named.add(request.targetId());
        }
        if (request.targetIds() != null) {
            named.addAll(request.targetIds());
        }
        if (request.damageAssignments() != null) {
            named.addAll(request.damageAssignments().keySet());
        }
        Set<UUID> untappable = new HashSet<>(given);
        Set<UUID> givenUp = givenUp(gameData, playerId, step);
        untappable.removeAll(givenUp);
        for (Set<UUID> excluded : new LinkedHashSet<>(List.of(named, given, untappable))) {
            if (manaManager.tapSourcesPaying(gameData, playerId, due, tap, excluded, givenUp)) {
                return covers(gameData, playerId, due);
            }
        }
        return false;
    }

    /**
     * The permanents the cast {@code step} asks to pay sacrifices, exiles or returns to hand for any of its costs, its
     * own or one a permanent imposes on it (Drought): they may give their mana first, as mana abilities are activated
     * before costs are paid (CR 601.2g, 601.2h), by any of theirs that leaves them on the battlefield.
     */
    private Set<UUID> givenUp(GameData gameData, UUID playerId, ChoiceContext.CastStepChoice step) {
        CastRequest request = step.cast().request();
        if (step.face() == null || request.costPayments().isEmpty()) {
            return Set.of();
        }
        CastCosts.CastChoices choices = new CastCosts.CastChoices(paidAlternativeCost(gameQueryService, gameData, playerId,
                step.cast(), step.face()),
                step.cast().castSource(), request.kicked(), request.buyback(), request.repeatedAdditionalCosts(),
                request.payment(CastCosts.SPLICE_REVEAL).handCardIndices());
        Set<CostKey> givingUp = castingCostService.payableCosts(gameData, playerId, step.face(), choices).stream()
                .filter(part -> part.action() == CostAction.SACRIFICE || part.action() == CostAction.EXILE_PERMANENT
                        || part.action() == CostAction.RETURN_TO_HAND)
                .map(CastCosts.PayableCost::key).collect(Collectors.toSet());
        return request.costPayments().stream()
                .filter(payment -> givingUp.contains(payment.key()))
                .flatMap(payment -> payment.permanentIds().stream())
                .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                .collect(Collectors.toSet());
    }

    /**
     * The alternative cost {@code playerId}'s cast {@code cast} of {@code face} is made for: the one it names, or the only one there is
     * when it is forced to pay one and names none; {@code null} for none.
     */
    public static HandAlternativeCost paidAlternativeCost(GameQueryService gameQueryService, GameData gameData,
                                                          UUID playerId, GameData.SpellCastReplay cast, Card face) {
        String named = cast.alternativeCostId();
        if (named == null && !cast.request().forceAlternateCost()) {
            return null;
        }
        return gameQueryService.handAlternativeCosts(gameData, playerId, face, cast.request().xValue(),
                        castZone(cast)).stream()
                .filter(cost -> named == null || cost.id().equals(named)).findFirst().orElse(null);
    }

    /** The zone {@code cast} casts its card from. */
    public static Zone castZone(GameData.SpellCastReplay cast) {
        return cast.castSource() != null ? cast.castSource().zone()
                : cast.commandCastCardId() != null ? Zone.COMMAND : Zone.HAND;
    }

    private boolean covers(GameData gameData, UUID playerId, ManaDue due) {
        return manaManager.covers(gameData, playerId, gameData.playerManaPools.get(playerId), due);
    }

    /**
     * How many Phyrexian mana symbols {@code playerId} pays with 2 life each at the Phyrexian step {@code choice} asks
     * (CR 107.4f, 601.2b): as few as leave a total cost their mana sources can pay, the colored and generic mana of its
     * cost changes, its additional costs and its X included, and within what the step allows never their last life, that
     * its other costs and the mana abilities take included.
     */
    public int phyrexianLifeSymbols(GameData gameData, UUID playerId, PendingInteraction.XValueChoice choice) {
        Card face = choice.castStep().face();
        GameData.SpellCastReplay cast = choice.castStep().cast();
        CastCostQuestions.LeastPayment owed = face == null ? null : castingCostService.leastPayment(gameData, playerId,
                face, castZone(cast), cast.request(), paidAlternativeCost(gameQueryService, gameData, playerId, cast, face));
        if (owed == null) {
            return choice.minValue();
        }
        int spare = Math.max(choice.minValue(),
                Math.min(choice.maxValue(), (gameData.getLife(playerId) - 1 - owed.life()) / 2));
        for (int symbols = choice.minValue(); symbols < spare; symbols++) {
            ManaCost paidWithMana = owed.mana().withoutPhyrexianSymbols(symbols).withPhyrexianSymbolsSettled(0).getFirst();
            if (manaManager.canPay(gameData, playerId,
                    manaManager.dueFor(gameData, playerId, owed.spell(), paidWithMana, owed.x(), owed.additionalGeneric())
                            .besidesLife(owed.life() + 2 * symbols), Set.of())) {
                return symbols;
            }
        }
        return spare;
    }

    /**
     * How many times {@code playerId} pays the repeatable additional cost the step {@code choice} asks about
     * ({@link CastStep#REPEATS}, CR 601.2b): as often as leaves a total cost they pay at the payment step. The engine
     * offers what all their mana abilities could pay, those that sacrifice a creature the spell isn't worth among them,
     * and announcing that would end in the cast not being made. The most offered when creatures or artifacts tapped for
     * the spell may pay too, or when even the fewest payments can't be judged payable.
     */
    public int payableRepeats(GameData gameData, UUID playerId, PendingInteraction.XValueChoice choice) {
        ChoiceContext.CastStepChoice step = choice.castStep();
        HandAlternativeCost alternative = paidAlternativeCost(gameQueryService, gameData, playerId, step.cast(),
                step.face());
        for (int count = choice.maxValue(); count >= choice.minValue(); count--) {
            CastCostQuestions.LeastPayment owed = castingCostService.leastPaymentRepeating(gameData, playerId, step,
                    count, alternative);
            if (owed == null || !owed.keywords().isEmpty()) {
                return choice.maxValue();
            }
            if (manaManager.withinSpareLife(gameData, playerId, owed.mana(), owed.life()).stream()
                    .anyMatch(paid -> manaManager.canPay(gameData, playerId, manaManager.dueFor(gameData, playerId,
                            owed.spell(), paid.cost(), owed.x(), owed.additionalGeneric())
                            .besidesLife(paid.life()), Set.of()))) {
                return count;
            }
        }
        return choice.maxValue();
    }
}
