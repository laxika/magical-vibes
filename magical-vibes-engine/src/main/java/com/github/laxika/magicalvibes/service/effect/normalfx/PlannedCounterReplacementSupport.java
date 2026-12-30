package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Works out how many counters each of the placements made at once puts, before any of them is put: each placement's
 * counter replacements apply to it, in the order the controller of its permanent, or the player who gets the counters,
 * chooses where the order changes the result (CR 616.1). {@link PermanentCounterSupport#putPlannedCounters} and
 * {@link LifeSupport#putPlannedPlayerCounters} then put them all.
 */
@Component
@RequiredArgsConstructor
public class PlannedCounterReplacementSupport {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * {@code placements} with the counts their replacements leave (a placement that puts none is left out), or empty
     * when a player is asked for an order first; {@link #resolveOrder} goes on with the answer and {@code then} says
     * what the counters are for. The active player orders the replacements that are theirs to order before the other
     * players do (CR 101.4).
     */
    public Optional<List<ChoiceContext.PlannedCounters>> applyReplacements(
            GameData gameData, List<ChoiceContext.PlannedCounters> placements,
            ChoiceContext.AfterPlannedCounters then) {
        List<ChoiceContext.PlannedCounters> inTurnOrder = new ArrayList<>(placements);
        inTurnOrder.sort(Comparator.comparing(placement -> !Objects.equals(gameData.activePlayerId,
                affectedPlayer(gameData, placement))));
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
        int count = gameQueryService.counterReplacements()
                .applyCounterReplacement(gameData, placement.type(), placement.count(), selected);
        if (orderOrApply(gameData, placements, order.index(), count, remaining, order.then())) {
            return Optional.empty();
        }
        return applyReplacementsFrom(gameData, placements, order.index() + 1, order.then());
    }

    /** Whether {@link #applyReplacements} would ask a player for the order of the replacements of {@code placements}. */
    public boolean ordersMatter(GameData gameData, List<ChoiceContext.PlannedCounters> placements) {
        return placements.stream().anyMatch(placement -> {
            int count = countBeforeReplacements(gameData, placement);
            return count > 0 && affectedPlayer(gameData, placement) != null
                    && gameQueryService.counterReplacements()
                            .counterReplacementOrderMatters(gameData, placement.type(), count,
                    replacementsFor(gameData, placement));
        });
    }

    private Optional<List<ChoiceContext.PlannedCounters>> applyReplacementsFrom(
            GameData gameData, List<ChoiceContext.PlannedCounters> placements, int from,
            ChoiceContext.AfterPlannedCounters then) {
        for (int index = from; index < placements.size(); index++) {
            ChoiceContext.PlannedCounters placement = placements.get(index);
            int count = countBeforeReplacements(gameData, placement);
            if (count <= 0) {
                placements.set(index, placement.withCount(0));
                continue;
            }
            if (orderOrApply(gameData, placements, index, count, replacementsFor(gameData, placement), then)) {
                return Optional.empty();
            }
        }
        return Optional.of(placements.stream().filter(placement -> placement.count() > 0).toList());
    }

    /** How many counters {@code placement} would put before any replacement a player orders applies. */
    private int countBeforeReplacements(GameData gameData, ChoiceContext.PlannedCounters placement) {
        if (placement.onPlayer()) {
            return countForPlayer(gameData, placement);
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, placement.recipientId());
        return permanent == null || cantHave(gameData, permanent, placement.type()) ? 0 : placement.count();
    }

    private List<ChoiceContext.CounterReplacement> replacementsFor(GameData gameData,
                                                                   ChoiceContext.PlannedCounters placement) {
        return placement.onPlayer()
                ? gameQueryService.counterReplacements().playerCounterReplacementsFor(gameData, placement.recipientId(),
                placement.playerKind(), placement.placerId())
                : gameQueryService.counterReplacements().counterReplacementsFor(gameData,
                gameQueryService.findPermanentById(gameData, placement.recipientId()), placement.type(),
                placement.placerId(), placement.cause());
    }

    /**
     * How many counters the player of {@code placement} would get before the replacements they order: none if they can't
     * get counters, and for poison what its own suppressions (Melira) leave.
     */
    private int countForPlayer(GameData gameData, ChoiceContext.PlannedCounters placement) {
        if (gameQueryService.counterReplacements().playerCantGetCounters(gameData, placement.recipientId())) {
            return 0;
        }
        return placement.playerKind() == PlayerCounterType.POISON
                ? gameQueryService.counterReplacements()
                        .applyPoisonCounterReplacement(gameData, placement.recipientId(), placement.count())
                : placement.count();
    }

    /** Who orders the replacements of {@code placement}: the player who gets it, or its permanent's controller. */
    private UUID affectedPlayer(GameData gameData, ChoiceContext.PlannedCounters placement) {
        return placement.onPlayer() ? placement.recipientId()
                : gameQueryService.findPermanentController(gameData, placement.recipientId());
    }

    /**
     * Asks the player affected by the placement at {@code index} which of {@code remaining} applies next to its
     * {@code count} counters and returns whether it asked; with nothing to choose they all apply.
     */
    private boolean orderOrApply(GameData gameData, List<ChoiceContext.PlannedCounters> placements, int index,
                                 int count, List<ChoiceContext.CounterReplacement> remaining,
                                 ChoiceContext.AfterPlannedCounters then) {
        ChoiceContext.PlannedCounters placement = placements.get(index);
        Permanent permanent = placement.onPlayer() ? null
                : gameQueryService.findPermanentById(gameData, placement.recipientId());
        UUID affectedPlayerId = affectedPlayer(gameData, placement);
        if (count > 0 && affectedPlayerId != null && gameQueryService.counterReplacements()
                .counterReplacementOrderMatters(
                gameData, placement.type(), count, remaining)) {
            placements.set(index, placement.withCount(count));
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(affectedPlayerId, null, null,
                    new ChoiceContext.PlannedCountersOrder(placements, index, remaining, then),
                    remaining.stream().map(ChoiceContext.CounterReplacement::option).toList(),
                    prompt(gameData, placement, permanent)));
            return true;
        }
        for (ChoiceContext.CounterReplacement replacement : remaining) {
            count = gameQueryService.counterReplacements()
                    .applyCounterReplacement(gameData, placement.type(), count, replacement);
        }
        placements.set(index, placement.withCount(placement.onPlayer() ? count
                : gameQueryService.counterReplacements()
                        .limitCounters(gameData, permanent, affectedPlayerId, placement.type(), count)));
        return false;
    }

    private static GameText prompt(GameData gameData, ChoiceContext.PlannedCounters placement, Permanent permanent) {
        String kind = "Choose the counter replacement effect to apply next to the ";
        if (placement.onPlayer()) {
            return GameText.plain(kind + placement.playerKind().name().toLowerCase(Locale.ROOT)
                    + " counters you would get.");
        }
        return GameText.builder().text(kind + counterName(placement.type()) + " counters put on ")
                .ref(FaceDownVisibility.ref(gameData, permanent)).text(".").build();
    }

    private boolean cantHave(GameData gameData, Permanent permanent, CounterType type) {
        return gameQueryService.counterReplacements().cantHaveCounters(gameData, permanent)
                || type == CounterType.PLUS_ONE_PLUS_ONE
                && gameQueryService.counterReplacements().cantHavePlusOnePlusOneCounters(gameData, permanent)
                || type == CounterType.MINUS_ONE_MINUS_ONE
                && gameQueryService.counterReplacements().cantHaveMinusOneMinusOneCounters(gameData, permanent);
    }

    private static String counterName(CounterType type) {
        return switch (type) {
            case PLUS_ONE_PLUS_ONE -> "+1/+1";
            case MINUS_ONE_MINUS_ONE -> "-1/-1";
            default -> type.name().toLowerCase().replace('_', ' ');
        };
    }
}
