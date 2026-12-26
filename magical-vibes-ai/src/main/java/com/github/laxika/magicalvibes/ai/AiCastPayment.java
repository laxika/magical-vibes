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
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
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
 * ({@link CastStep#PAYMENT}) and how many Phyrexian mana symbols it pays with life ({@link CastStep#PHYREXIAN}). The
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
     * else {@link CastAnnouncer#DONT_PAY}. A cast that must be made if able offers no "Don't cast it", so it is paid
     * whatever was tapped. {@code worthIt} is asked only of a cast that may be declined, before anything is tapped:
     * a cast not worth its mana is not paid. {@code null} when a mana ability asks a question of its own, answered
     * before this step is asked again: then {@code tappedBefore}, as the pool may cover the cost by now.
     */
    public String answerPayment(GameData gameData, UUID playerId, PendingInteraction.ColorChoice choice,
                                boolean tappedBefore, BooleanSupplier worthIt, AiManaManager.ManaTapAction tap) {
        ChoiceContext.CastStepChoice step = (ChoiceContext.CastStepChoice) choice.context();
        if (tappedBefore && step.manaDue() != null && covers(gameData, playerId, step.manaDue())) {
            return CastAnnouncer.PAY;
        }
        boolean mustPay = !choice.keys().contains(CastAnnouncer.DONT_PAY);
        boolean pay = (mustPay || worthIt.getAsBoolean())
                && floatManaForCastPayment(gameData, playerId, step, mustPay, tap) || mustPay;
        if (gameData.interaction.activeInteraction() != choice) {
            return null;
        }
        return pay ? CastAnnouncer.PAY : CastAnnouncer.DONT_PAY;
    }

    /**
     * Taps {@code playerId}'s mana sources for the total cost of the cast {@code step} asks to pay (CR 601.2f,
     * 601.2g), as the engine's payment found it ({@link ManaDue}). Returns whether their mana pool then covers that
     * cost. Nothing is tapped for a cost they can't pay unless the cast must be made. A cost the pool already covers is
     * one the engine still found short, so every source is tapped when the cast must be made, and else it isn't paid;
     * nor is one no mana can pay. One of its targets is tapped only when the other sources fall short, and what a cost
     * gives up only when they still do; what a cost taps never is.
     */
    public boolean floatManaForCastPayment(GameData gameData, UUID playerId, ChoiceContext.CastStepChoice step,
                                           boolean mustPay, AiManaManager.ManaTapAction tap) {
        ManaDue due = step.manaDue();
        if (due == null) {
            return false;
        }
        if (covers(gameData, playerId, due)) {
            if (!mustPay) {
                return false;
            }
            manaManager.tapSourcesFor(gameData, playerId, due,
                    manaManager.buildVirtualManaPool(gameData, playerId).getTotal(), tap, Set.of());
            return true;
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
        untappable.removeAll(givenUpUntapped(gameData, playerId, step));
        for (Set<UUID> excluded : new LinkedHashSet<>(List.of(named, given, untappable))) {
            if (manaManager.tapSourcesPaying(gameData, playerId, due, tap, excluded)) {
                return covers(gameData, playerId, due);
            }
        }
        if (mustPay) {
            manaManager.tapSourcesFor(gameData, playerId, due, 0, tap, untappable);
        }
        return covers(gameData, playerId, due);
    }

    /**
     * The permanents the cast {@code step} asks to pay sacrifices, exiles or returns to hand for any of its costs, its
     * own or one a permanent imposes on it (Drought): they may give their mana first, as mana abilities are activated
     * before costs are paid (CR 601.2g, 601.2h), unless one of their abilities sacrifices them itself.
     */
    private Set<UUID> givenUpUntapped(GameData gameData, UUID playerId, ChoiceContext.CastStepChoice step) {
        CastRequest request = step.cast().request();
        if (step.face() == null || request.costPayments().isEmpty()) {
            return Set.of();
        }
        CastCosts.CastChoices choices = new CastCosts.CastChoices(paidAlternativeCost(gameData, playerId, step),
                step.cast().castSource(), request.kicked(), request.buyback(), request.repeatedAdditionalCosts());
        Set<CostKey> givingUp = castingCostService.payableCosts(gameData, playerId, step.face(), choices).stream()
                .filter(part -> part.action() == CostAction.SACRIFICE || part.action() == CostAction.EXILE_PERMANENT
                        || part.action() == CostAction.RETURN_TO_HAND)
                .map(CastCosts.PayableCost::key).collect(Collectors.toSet());
        return request.costPayments().stream()
                .filter(payment -> givingUp.contains(payment.key()))
                .flatMap(payment -> payment.permanentIds().stream())
                .filter(id -> {
                    Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                    return permanent != null && permanent.getCard().getActivatedAbilities().stream()
                            .noneMatch(ability -> ability.getEffects().stream()
                                    .anyMatch(SacrificeSelfCost.class::isInstance));
                })
                .collect(Collectors.toSet());
    }

    /**
     * The alternative cost the cast {@code step} asks to pay is made for: the one it names, or the only one there is
     * when it is forced to pay one and names none; {@code null} for none.
     */
    private HandAlternativeCost paidAlternativeCost(GameData gameData, UUID playerId,
                                                    ChoiceContext.CastStepChoice step) {
        GameData.SpellCastReplay cast = step.cast();
        String named = cast.alternativeCostId();
        if (named == null && !cast.request().forceAlternateCost()) {
            return null;
        }
        return gameQueryService.handAlternativeCosts(gameData, playerId, step.face(), cast.request().xValue(),
                        castZone(cast)).stream()
                .filter(cost -> named == null || cost.id().equals(named)).findFirst().orElse(null);
    }

    private static Zone castZone(GameData.SpellCastReplay cast) {
        return cast.castSource() != null ? cast.castSource().zone()
                : cast.commandCastCardId() != null ? Zone.COMMAND : Zone.HAND;
    }

    private boolean covers(GameData gameData, UUID playerId, ManaDue due) {
        return manaManager.covers(gameData, playerId, gameData.playerManaPools.get(playerId), due);
    }

    /**
     * How many Phyrexian mana symbols {@code playerId} pays with 2 life each at the Phyrexian step {@code choice} asks
     * (CR 107.4f, 601.2b): as few as leave a cost their mana sources can pay, cost changes and X included, and within
     * what the step allows never their last life.
     */
    public int phyrexianLifeSymbols(GameData gameData, UUID playerId, PendingInteraction.XValueChoice choice) {
        Card face = choice.castStep().face();
        int spare = Math.max(choice.minValue(),
                Math.min(choice.maxValue(), (gameData.getLife(playerId) - 1) / 2));
        ManaCost cost = face == null ? null : gameData.manaCostOf(face);
        if (cost == null) {
            return choice.minValue();
        }
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        GameData.SpellCastReplay cast = choice.castStep().cast();
        int x = Math.max(0, cast.request().xValue());
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, face, x, castZone(cast));
        for (int symbols = choice.minValue(); symbols < spare; symbols++) {
            ManaCost paidWithMana = cost.withoutPhyrexianSymbols(symbols).withPhyrexianSymbolsSettled(0).getFirst();
            if (manaManager.canPay(gameData, playerId,
                    manaManager.dueFor(gameData, playerId, face, paidWithMana, x, modifier), Set.of())) {
                return symbols;
            }
        }
        return spare;
    }
}
