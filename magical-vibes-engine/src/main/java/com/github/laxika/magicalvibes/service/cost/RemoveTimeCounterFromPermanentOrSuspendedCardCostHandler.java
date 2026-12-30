package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.RemoveTimeCounterFromPermanentOrSuspendedCardCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link RemoveTimeCounterFromPermanentOrSuspendedCardCost}: remove a time counter from a permanent the payer
 * controls or from a suspended card they own. The payer names one of them: a permanent, or an exiled card. A
 * permanent's last time counter removed triggers vanishing's sacrifice (CR 702.63a); a suspended card's is the
 * removal in exile that lets its owner cast it.
 */
@Component
public class RemoveTimeCounterFromPermanentOrSuspendedCardCostHandler
        implements CostHandler<RemoveTimeCounterFromPermanentOrSuspendedCardCost> {

    private final CounterPaymentSupport support;
    private final GameQueryService gameQueryService;
    private final RemoveTimeCounterFromExiledCardEffectHandler exiledCardEffectHandler;

    public RemoveTimeCounterFromPermanentOrSuspendedCardCostHandler(
            CounterPaymentSupport support, @Lazy GameQueryService gameQueryService,
            @Lazy RemoveTimeCounterFromExiledCardEffectHandler exiledCardEffectHandler) {
        this.support = support;
        this.gameQueryService = gameQueryService;
        this.exiledCardEffectHandler = exiledCardEffectHandler;
    }

    @Override
    public Class<RemoveTimeCounterFromPermanentOrSuspendedCardCost> costType() {
        return RemoveTimeCounterFromPermanentOrSuspendedCardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost, int xValue) {
        return !candidates(context, cost, xValue).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost,
                                  int xValue) {
        GameData gameData = context.gameData();
        List<UUID> permanents = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(context.payerId(), List.of())) {
            if (gameQueryService.counterReplacements().removableCounterCount(gameData, permanent, CounterType.TIME) > 0
                    && !gameQueryService.cantBeChosen(gameData, permanent)) {
                permanents.add(permanent.getId());
            }
        }
        List<Card> suspended = new ArrayList<>();
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry entry : gameData.exiledCards) {
                if (context.payerId().equals(entry.ownerId()) && gameData.isSuspended(entry.card().getId())) {
                    suspended.add(entry.card());
                }
            }
        }
        return new CostObjects(permanents, List.of(), List.of(), suspended);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context,
                                           RemoveTimeCounterFromPermanentOrSuspendedCardCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue),
                "a permanent you control or a suspended card you own", "to remove a time counter from"));
    }

    @Override
    public List<Card> mixedCandidates(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost) {
        CostObjects candidates = candidates(context, cost, 0);
        List<Card> cards = new ArrayList<>();
        for (UUID permanentId : candidates.permanentIds()) {
            cards.add(gameQueryService.findPermanentById(context.gameData(), permanentId).getCard());
        }
        cards.addAll(candidates.exiledCards());
        return cards;
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost,
                                        int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty() : Optional.of(GameText.plain(
                "No permanent you control or suspended card you own has a time counter to remove"));
    }

    @Override
    public Optional<GameText> check(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost, int xValue,
                                    CostObjects objects) {
        if (objects.permanentIds().size() + objects.exiledCards().size() != 1) {
            return Optional.of(GameText.plain(
                    "Must choose a permanent you control or a suspended card you own to remove a time counter from"));
        }
        CostObjects candidates = candidates(context, cost, xValue);
        boolean valid = objects.permanentIds().isEmpty()
                ? candidates.exiledCards().stream().anyMatch(card -> card.getId()
                .equals(objects.exiledCards().getFirst().getId()))
                : candidates.permanentIds().contains(objects.permanentIds().getFirst());
        if (!valid) {
            return Optional.of(GameText.plain("Chosen card no longer has a time counter to remove"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, RemoveTimeCounterFromPermanentOrSuspendedCardCost cost, int xValue,
                        CostObjects objects) {
        if (!objects.permanentIds().isEmpty()) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(),
                    objects.permanentIds().getFirst());
            support.remove(context, List.of(new CounterPaymentSupport.Removal(permanent, List.of(CounterType.TIME))));
            return new PaidCost(List.of(), objects.permanentIds(), null);
        }
        Card card = objects.exiledCards().getFirst();
        exiledCardEffectHandler.removeTimeCounter(context.gameData(), card.getId());
        return PaidCost.ofCards(List.of(card));
    }
}
