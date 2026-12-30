package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.ChosenCountersCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Checks what the permission a spell is cast through costs beside mana, before anything is paid, asking for the kinds
 * of the counters it removes.
 */
@Component
@RequiredArgsConstructor
class PermissionCosts {

    private final GameQueryService gameQueryService;
    private final CastCosts castCosts;
    private final OptionCosts optionCosts;
    private final CostHandlerRegistry costHandlerRegistry;

    /**
     * The costs beside mana of the permission {@code player} casts {@code card} through from {@code source} as
     * {@code face} ({@link CastCosts#permissionCostRecords}), each with the objects {@code request} names for it, once
     * they are checked to pay them all with X {@code xValue} before anything is paid (CR 601.2h); with no objects while
     * the cast has yet to ask for them.
     *
     * @throws CastStoppedForCounterKind when its caster has yet to choose a kind of counter to remove
     */
    List<ChosenCost> check(GameData gameData, Player player, Card card, Card face, CastSource source, int xValue,
                           CastRequest request) {
        UUID playerId = player.getId();
        List<CostEffect> costs = castCosts.permissionCostRecords(gameData, playerId, face, source);
        if (costs.isEmpty() || stillAsked(request)) {
            return ChosenCost.withoutObjects(costs);
        }
        CostContext context = CostContext.spellCast(gameData, player, card);
        List<ChosenCost> chosen = CastCosts.chosenCosts(costs, CastCosts.parts(costs), request.costPayments(),
                gameData.playerHands.getOrDefault(playerId, List.of()),
                gameData.playerGraveyards.getOrDefault(playerId, List.of()));
        GameActionException.throwIfPresent(optionCosts.check(context, chosen, xValue));
        return withCounterKinds(context, chosen, request.chosenCounterTypes());
    }

    /**
     * Whether the cast {@code request} makes step by step hasn't asked for the objects of its costs yet ({@link
     * CastAnnouncer#announceCosts}, CR 601.2b): they are judged once it has, with every other cost named.
     */
    static boolean stillAsked(CastRequest request) {
        return request.isOpen(CastStep.COSTS);
    }

    /**
     * {@code costs} with the kinds of the counters those that remove some take, {@code answered} of which the caster
     * has chosen, in the order of the costs.
     *
     * @throws CastStoppedForCounterKind when a kind is still to be chosen (CR 601.2h)
     */
    private List<ChosenCost> withCounterKinds(CostContext context, List<ChosenCost> costs, List<CounterType> answered) {
        List<ChosenCost> withKinds = new ArrayList<>();
        List<CounterType> earlier = new ArrayList<>();
        for (ChosenCost chosen : costs) {
            if (!(costHandlerRegistry.handlerFor(chosen.cost())
                    instanceof ChosenCountersCostHandler<CostEffect> handler)) {
                withKinds.add(chosen);
                continue;
            }
            CounterKindStep step = nextCounterKindStep(context, chosen, handler,
                    answered.subList(Math.min(earlier.size(), answered.size()), answered.size()));
            if (step.promptPermanent() != null) {
                earlier.addAll(step.chosen());
                throw new CastStoppedForCounterKind(
                        new CounterKindStep(List.copyOf(earlier), step.promptPermanent(), step.options()));
            }
            earlier.addAll(step.chosen());
            withKinds.add(new ChosenCost(chosen.cost(),
                    CostObjects.counters(chosen.objects().permanentIds(), step.chosen())));
        }
        return withKinds;
    }

    /**
     * The counter kinds chosen so far for a "remove counters from among [permanents] you control" cost, one per
     * selected permanent (a permanent named twice gives two counters), extended with every kind that is the only one
     * left on its permanent; {@code promptPermanent} is the next permanent whose kind the caster must choose (CR
     * 601.2h: the caster pays the cost, so the caster picks which counter), with {@code options} its kinds, or null
     * once every kind is known. Only removable counters count ({@link CounterReplacements#removableCounterCount}): a stun
     * counter an opponent's Fear of Sleep Paralysis keeps on the permanent can't pay the cost (CR 118.3).
     */
    record CounterKindStep(List<CounterType> chosen, Permanent promptPermanent, List<String> options) {
    }

    /**
     * The kinds of the counters {@code chosen}'s cost removes from the permanents it names ({@link CounterKindStep}),
     * {@code answered} of which its caster has chosen.
     */
    private CounterKindStep nextCounterKindStep(CostContext context, ChosenCost chosen,
                                                ChosenCountersCostHandler<CostEffect> handler,
                                                List<CounterType> answered) {
        GameData gameData = context.gameData();
        List<UUID> permanentIds = chosen.objects().permanentIds();
        List<CounterType> kinds = new ArrayList<>();
        while (kinds.size() < permanentIds.size()) {
            int index = kinds.size();
            UUID permanentId = permanentIds.get(index);
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            List<UUID> earlier = permanentIds.subList(0, index);
            List<CounterType> left = handler.kindsLeft(context, chosen.cost(), permanent, earlier, kinds);
            if (left.isEmpty() || index < answered.size() && !left.contains(answered.get(index))) {
                throw new IllegalStateException("Selected counters are no longer available");
            }
            int toRemove = Collections.frequency(permanentIds.subList(index, permanentIds.size()), permanentId);
            if (index < answered.size()) {
                kinds.add(answered.get(index));
            } else if (left.size() == 1
                    || toRemove == handler.countersLeft(context, chosen.cost(), earlier).get(permanentId)) {
                kinds.add(left.getFirst());
            } else {
                return new CounterKindStep(List.copyOf(kinds), permanent, left.stream().map(Enum::name).toList());
            }
        }
        return new CounterKindStep(List.copyOf(kinds), null, List.of());
    }

    /**
     * Thrown by a cast stopped, before it pays anything, to ask which kind of counter its counter-removal cost removes
     * from the next creature ({@link CounterKindStep#promptPermanent()}).
     */
    static final class CastStoppedForCounterKind extends RuntimeException {
        final transient CounterKindStep step;

        private CastStoppedForCounterKind(CounterKindStep step) {
            super(null, null, false, false);
            this.step = step;
        }
    }
}
