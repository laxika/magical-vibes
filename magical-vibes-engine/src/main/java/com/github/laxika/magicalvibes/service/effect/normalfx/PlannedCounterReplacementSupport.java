package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Works out how many counters each of several placements made at once puts, before any of them is put: each placement's
 * counter replacements apply to it, in the order the controller of its permanent chooses where the order changes the
 * result (CR 616.1). {@link PermanentCounterSupport#putPlannedCounters} then puts them all.
 */
@Component
@RequiredArgsConstructor
public class PlannedCounterReplacementSupport {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * {@code placements} with the counts their replacements leave (a placement that puts none is left out), or empty
     * when a player is asked for an order first; {@link #resolveOrder} goes on with the answer and {@code then} says
     * what the counters are for. The active player orders their permanents' counters before the other players do theirs
     * (CR 101.4).
     */
    public Optional<List<ChoiceContext.PlannedCounters>> applyReplacements(
            GameData gameData, List<ChoiceContext.PlannedCounters> placements,
            ChoiceContext.AfterPlannedCounters then) {
        List<ChoiceContext.PlannedCounters> inTurnOrder = new ArrayList<>(placements);
        inTurnOrder.sort(Comparator.comparing(placement -> !Objects.equals(gameData.activePlayerId,
                gameQueryService.findPermanentController(gameData, placement.permanentId()))));
        return applyReplacementsFrom(gameData, inTurnOrder, 0, then);
    }

    /** Applies the chosen replacement of {@code order} next, then goes on as {@link #applyReplacements} does. */
    public Optional<List<ChoiceContext.PlannedCounters>> resolveOrder(
            GameData gameData, ChoiceContext.PlannedCountersOrder order, String key) {
        List<ChoiceContext.CounterReplacement> remaining = new ArrayList<>(order.remaining());
        ChoiceContext.CounterReplacement selected = remaining.stream()
                .filter(replacement -> replacement.key().equals(key)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid counter replacement effect"));
        remaining.remove(selected);
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>(order.placements());
        ChoiceContext.PlannedCounters placement = placements.get(order.index());
        int count = gameQueryService.applyCounterReplacement(gameData, placement.type(), placement.count(), selected);
        if (orderOrApply(gameData, placements, order.index(), count, remaining, order.then())) {
            return Optional.empty();
        }
        return applyReplacementsFrom(gameData, placements, order.index() + 1, order.then());
    }

    private Optional<List<ChoiceContext.PlannedCounters>> applyReplacementsFrom(
            GameData gameData, List<ChoiceContext.PlannedCounters> placements, int from,
            ChoiceContext.AfterPlannedCounters then) {
        for (int index = from; index < placements.size(); index++) {
            ChoiceContext.PlannedCounters placement = placements.get(index);
            Permanent permanent = gameQueryService.findPermanentById(gameData, placement.permanentId());
            if (permanent == null || cantHave(gameData, permanent, placement.type())) {
                placements.set(index, withCount(placement, 0));
                continue;
            }
            List<ChoiceContext.CounterReplacement> replacements = gameQueryService.counterReplacementsFor(
                    gameData, permanent, placement.type(), placement.placerId(), false);
            if (orderOrApply(gameData, placements, index, placement.count(), replacements, then)) {
                return Optional.empty();
            }
        }
        return Optional.of(placements.stream().filter(placement -> placement.count() > 0).toList());
    }

    /**
     * Asks the controller of the placement at {@code index} which of {@code remaining} applies next to its
     * {@code count} counters and returns whether it asked; with nothing to choose they all apply.
     */
    private boolean orderOrApply(GameData gameData, List<ChoiceContext.PlannedCounters> placements, int index,
                                 int count, List<ChoiceContext.CounterReplacement> remaining,
                                 ChoiceContext.AfterPlannedCounters then) {
        ChoiceContext.PlannedCounters placement = placements.get(index);
        Permanent permanent = gameQueryService.findPermanentById(gameData, placement.permanentId());
        UUID controllerId = gameQueryService.findPermanentController(gameData, placement.permanentId());
        if (count > 0 && controllerId != null && gameQueryService.counterReplacementOrderMatters(
                gameData, placement.type(), count, remaining)) {
            placements.set(index, withCount(placement, count));
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(controllerId, null, null,
                    new ChoiceContext.PlannedCountersOrder(placements, index, remaining, then),
                    remaining.stream().map(ChoiceContext.CounterReplacement::option).toList(),
                    GameText.builder().text("Choose the counter replacement effect to apply next to the "
                                    + counterName(placement.type()) + " counters put on ")
                            .ref(FaceDownVisibility.ref(gameData, permanent)).text(".").build()));
            return true;
        }
        for (ChoiceContext.CounterReplacement replacement : remaining) {
            count = gameQueryService.applyCounterReplacement(gameData, placement.type(), count, replacement);
        }
        placements.set(index, withCount(placement,
                gameQueryService.limitCounters(gameData, permanent, controllerId, placement.type(), count)));
        return false;
    }

    private boolean cantHave(GameData gameData, Permanent permanent, CounterType type) {
        return gameQueryService.cantHaveCounters(gameData, permanent)
                || type == CounterType.PLUS_ONE_PLUS_ONE
                && gameQueryService.cantHavePlusOnePlusOneCounters(gameData, permanent)
                || type == CounterType.MINUS_ONE_MINUS_ONE
                && gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, permanent);
    }

    private static String counterName(CounterType type) {
        return switch (type) {
            case PLUS_ONE_PLUS_ONE -> "+1/+1";
            case MINUS_ONE_MINUS_ONE -> "-1/-1";
            default -> type.name().toLowerCase().replace('_', ' ');
        };
    }

    private static ChoiceContext.PlannedCounters withCount(ChoiceContext.PlannedCounters placement, int count) {
        return new ChoiceContext.PlannedCounters(placement.permanentId(), placement.type(), count,
                placement.placerId());
    }
}
