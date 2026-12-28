package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ContinueAfterDepartureEffect;
import com.github.laxika.magicalvibes.model.effect.DepartPermanentsEffect;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.effect.ContinuesAfterDeparture;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Sacrifices or destroys permanents as the resolving step ({@link DepartureService#departAsStep}) for the
 * "sacrifice it, then …" and "destroy it, then …" handlers, and runs what follows only once the permanents have
 * left (CR 608.2c): right away when the departure is done, or as the step inserted after this one when a CR 616.1
 * question ended the step. Logs, "whenever you sacrifice" triggers and orphaned Auras are handled by the departure
 * itself.
 */
@Component
@RequiredArgsConstructor
public class StepDepartureSupport {

    private final DepartureService departureService;

    /** Sacrifices {@code permanentId} as {@code step}; nothing follows it. */
    public void sacrifice(GameData gameData, StackEntry entry, CardEffect step, UUID permanentId) {
        departureService.departAsStep(gameData, entry, step, sacrificeBatch(permanentId));
    }

    /**
     * Sacrifices {@code permanentId} as {@code step}, then runs {@code continuation}'s
     * {@link ContinuesAfterDeparture#continueAfterDeparture} for it.
     */
    public void sacrificeThenContinue(GameData gameData, StackEntry entry, CardEffect step, UUID permanentId,
                                      ContinuesAfterDeparture continuation) {
        departThenContinue(gameData, entry, step, sacrificeBatch(permanentId), continuation);
    }

    /** Departs {@code batch} (one event) as {@code step}; nothing follows it. */
    public void depart(GameData gameData, StackEntry entry, CardEffect step, DepartureBatch batch) {
        departureService.departAsStep(gameData, entry, step, batch);
    }

    /**
     * Destroys {@code permanents} as {@code step}, all as one event ({@code cantBeRegenerated} as the effect says);
     * nothing follows it. Does nothing when the list is empty. This is the handler's last action: the handler is not
     * run again when a question ends the step, so it may have changed the game before the call (picked at random,
     * flipped coins, dealt damage, countered a spell).
     */
    public void destroy(GameData gameData, StackEntry entry, CardEffect step, List<Permanent> permanents,
                        boolean cantBeRegenerated) {
        List<DepartureIntent> intents = permanents.stream()
                .map(Permanent::getId)
                .distinct()
                .map(permanentId -> DepartureIntent.destroy(permanentId, cantBeRegenerated))
                .toList();
        if (intents.isEmpty()) {
            return;
        }
        departureService.departAsStep(gameData, entry, step, DepartureBatch.of(intents));
    }

    /**
     * Departs {@code batch} as {@code step}, then runs {@code continuation}'s
     * {@link ContinuesAfterDeparture#continueAfterDeparture}, which reads the departure from the scratchpad.
     */
    public void departThenContinue(GameData gameData, StackEntry entry, CardEffect step, DepartureBatch batch,
                                   ContinuesAfterDeparture continuation) {
        if (departureService.departAsStep(gameData, entry, step, batch) instanceof DepartureService.Outcome.Done) {
            continuation.continueAfterDeparture(gameData, entry, step);
        } else {
            insertAfterResolvingStep(entry, new ContinueAfterDepartureEffect(step));
        }
    }

    /**
     * Makes the departure of {@code intents} (one event) the step at {@code index} of {@code entry}, followed by
     * {@code followUps}, for a handler or choice completion that has changed the game before it (CR 608.2c): as a
     * step of its own, the departure can end on its CR 616.1 questions before anything leaves. Does nothing but
     * insert {@code followUps} when {@code intents} is empty.
     */
    public void departAsStepAt(StackEntry entry, int index, List<DepartureIntent> intents,
                               List<CardEffect> followUps) {
        List<CardEffect> steps = new ArrayList<>();
        if (!intents.isEmpty()) {
            steps.add(new DepartPermanentsEffect(intents));
        }
        steps.addAll(followUps);
        if (!steps.isEmpty()) {
            entry.insertEffectsToResolve(index, steps);
        }
    }

    /**
     * {@link #departAsStepAt} for a choice completion: the departure becomes the step the parked resolution resumes
     * with. Returns {@code false}, changing nothing, when no resolution is parked; the caller must then depart at once.
     */
    public boolean departAfterChoice(GameData gameData, List<DepartureIntent> intents, List<CardEffect> followUps) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked == null) {
            return false;
        }
        departAsStepAt(parked, gameData.pendingEffectResolutionIndex, intents, followUps);
        return true;
    }

    /** Sacrifice intents, one per distinct permanent, in order. */
    public static List<DepartureIntent> sacrifices(List<UUID> permanentIds) {
        return permanentIds.stream().distinct().map(DepartureIntent::sacrifice).toList();
    }

    /** Destroy intents, one per distinct permanent, in order ({@code cantBeRegenerated} as the effect says). */
    public static List<DepartureIntent> destructions(List<UUID> permanentIds, boolean cantBeRegenerated) {
        return permanentIds.stream().distinct()
                .map(permanentId -> DepartureIntent.destroy(permanentId, cantBeRegenerated)).toList();
    }

    private static DepartureBatch sacrificeBatch(UUID permanentId) {
        return DepartureBatch.of(List.of(DepartureIntent.sacrifice(permanentId)));
    }

    /** A departure only ends the step of an effect the resolution loop is dispatching, so its index is set. */
    private static void insertAfterResolvingStep(StackEntry entry, CardEffect next) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(next));
    }
}
