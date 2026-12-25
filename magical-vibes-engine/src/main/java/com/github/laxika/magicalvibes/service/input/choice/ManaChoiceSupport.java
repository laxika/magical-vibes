package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent.ProducedMana;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TapTriggers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What the mana colour choice continuations share once the chosen mana is in a pool: completing the mana ability that
 * was parked for the choice, and resolving the triggered mana abilities that waited for the colour.
 */
@Component
@RequiredArgsConstructor
public class ManaChoiceSupport {

    private final GameQueryService gameQueryService;
    private final TapTriggers tapTriggers;

    /**
     * Completes {@code parkedActivation}, a mana ability parked until a choice decided its mana, once that mana is in a
     * pool: the abilities held for the types it produced are finished with, the land-tap watchers see the land tapped
     * for them (CR 106.12a), the ability counts as resolved, and the triggers this raises go with the activation, so
     * reverting it removes them.
     */
    private void completeParkedManaActivation(GameData gameData, PendingManaActivation parkedActivation) {
        UUID playerId = parkedActivation.playerId();
        Map<UUID, Map<ManaColor, Integer>> manaAfter = gameData.manaByPlayer();
        // Read before any triggered mana ability adds its own mana, which the permanent didn't produce.
        ProducedMana produced = ProducedMana.between(parkedActivation.allManaBefore(), manaAfter);
        int manaProduced = total(manaAfter.get(playerId)) - total(parkedActivation.allManaBefore().get(playerId));
        // Resolved before the activation is recorded, so reverting it takes their mana back as well.
        recordProducedMana(gameData, produced.types());
        finishHeldTriggers(gameData);
        Permanent source = gameQueryService.findPermanentById(gameData, parkedActivation.permanentId());
        // The source may have left the battlefield as its mana ability resolved (Gemstone Mine's final use): it was
        // still tapped for mana, so land-tap watchers see it as it last existed.
        Permanent asLastExisted = source != null ? source : gameData.turnRecords.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> snapshot.getId().equals(parkedActivation.permanentId()))
                .findFirst().orElse(null);
        boolean land = source != null ? gameQueryService.isLand(gameData, source)
                : asLastExisted != null && asLastExisted.getCard().hasType(CardType.LAND);
        int stackBeforeTriggers = gameData.stack.size();
        int pendingBeforeTriggers = gameData.pendingManaAbilityTriggers.size();
        gameData.manaAbilityActivationDepth++;
        try {
            if (land) {
                gameData.rulesEvents.occur(parkedActivation.withoutTap()
                        ? new TapEvent.LandManaAbilityAddedMana(playerId, asLastExisted.getId(), produced)
                        : new TapEvent.LandTappedForMana(playerId, asLastExisted.getId(), produced));
            }
            if (source != null) {
                gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(
                        new SpellEvent.ManaAbilityResolved(source, playerId, manaProduced)));
            }
        } finally {
            gameData.manaAbilityActivationDepth--;
        }
        if (gameData.stack.size() > stackBeforeTriggers) {
            List<StackEntry> triggers = gameData.stack.subList(stackBeforeTriggers, gameData.stack.size());
            gameData.pendingManaAbilityTriggers.addAll(triggers);
            triggers.clear();
        }
        // Triggers the choice fires belong to the activation too: reverting it removes them, and a standalone
        // activation that has any stops being revertable. A held one that resolved as a mana ability waits no more.
        List<StackEntry> waiting = new ArrayList<>(parkedActivation.deferredTriggers());
        waiting.retainAll(gameData.pendingManaAbilityTriggers.subList(0, pendingBeforeTriggers));
        waiting.addAll(gameData.pendingManaAbilityTriggers.subList(pendingBeforeTriggers,
                gameData.pendingManaAbilityTriggers.size()));
        AbilityActivationService.completeParkedManaActivation(gameData,
                parkedActivation.withDeferredTriggers(waiting));
    }

    private static int total(Map<ManaColor, Integer> mana) {
        return mana == null ? 0 : mana.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Runs {@code answer}, a choice of the mana an activated mana ability adds, which is the parked activation's own
     * when one is parked ({@link GameData#pendingRevertableManaActivation}): that activation is completed once the
     * answer asks for no further mana ({@link Epilogue#NEXT_PROMPT}), and stays parked until then. The abilities
     * held for the mana are finished with as {@link #addingProducedMana} does.
     */
    public Epilogue addingManaOfActivation(GameData gameData, Supplier<Epilogue> answer) {
        return addingProducedMana(gameData, () -> {
            PendingManaActivation parked = gameData.pendingRevertableManaActivation;
            gameData.pendingRevertableManaActivation = null;
            Epilogue epilogue = answer.get();
            if (parked != null && epilogue == Epilogue.NEXT_PROMPT) {
                gameData.pendingRevertableManaActivation = parked;
            } else if (parked != null) {
                completeParkedManaActivation(gameData, parked);
            }
            return epilogue;
        });
    }

    /**
     * Runs {@code answer}, a choice that decides what mana an activated mana ability adds, and records the types it
     * adds to any player's pool on the abilities held for them: a permanent tapped for a combination of colours
     * produced each of them (CR 106.12a). Unless the answer asks for more ({@link Epilogue#NEXT_PROMPT}), all the
     * mana is known then, and the held abilities are finished with ({@link TapTriggers#finishHeld}).
     */
    public Epilogue addingProducedMana(GameData gameData, Supplier<Epilogue> answer) {
        if (!anyHeldForProducedMana(gameData)) {
            return answer.get();
        }
        Map<UUID, Map<ManaColor, Integer>> manaBefore = gameData.manaByPlayer();
        Epilogue epilogue = answer.get();
        if (!anyHeldForProducedMana(gameData)) {
            return epilogue;
        }
        recordProducedMana(gameData, ProducedMana.between(manaBefore, gameData.manaByPlayer()).types());
        if (epilogue != Epilogue.NEXT_PROMPT) {
            finishHeldTriggers(gameData);
        }
        return epilogue;
    }

    /**
     * Finishes with the abilities held for the mana of {@code resolved}, a mana ability that resolved step by step
     * ({@code StackEntry.isManaAbility()}), now that its last step has; its mana-adding steps recorded what they added
     * ({@link GameData#recordManaProducedBy}).
     */
    public void finishManaAbilityResolvedInSteps(GameData gameData, StackEntry resolved) {
        finishHeldTriggers(gameData, trigger -> isOfManaAbility(trigger, resolved));
    }

    private static boolean isOfManaAbility(StackEntry trigger, StackEntry manaAbility) {
        return manaAbility.getSourcePermanentId() != null
                && manaAbility.getSourcePermanentId().equals(trigger.getTriggeringPermanentId());
    }

    /**
     * Whether {@code trigger} is held for a mana choice that is being answered: not one held for a mana ability that is
     * still resolving step by step, under which another player may activate mana abilities to pay for one of its steps
     * (Rhystic Cave).
     */
    private static boolean heldForAnswer(GameData gameData, StackEntry trigger) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        return trigger.isAwaitingProducedManaColor()
                && !(parked != null && parked.isManaAbility() && isOfManaAbility(trigger, parked));
    }

    private static boolean anyHeldForProducedMana(GameData gameData) {
        return gameData.pendingManaAbilityTriggers.stream().anyMatch(trigger -> heldForAnswer(gameData, trigger));
    }

    private static void recordProducedMana(GameData gameData, Set<ManaColor> produced) {
        gameData.pendingManaAbilityTriggers.stream()
                .filter(trigger -> heldForAnswer(gameData, trigger))
                .forEach(trigger -> trigger.addProducedManaColors(produced));
    }

    private void finishHeldTriggers(GameData gameData) {
        finishHeldTriggers(gameData, trigger -> heldForAnswer(gameData, trigger));
    }

    private void finishHeldTriggers(GameData gameData, Predicate<StackEntry> held) {
        gameData.pendingManaAbilityTriggers.stream()
                .filter(trigger -> trigger.isAwaitingProducedManaColor() && held.test(trigger))
                .toList()
                .forEach(trigger -> tapTriggers.finishHeld(gameData, trigger));
    }

    /**
     * Whether the source's mana ability says the source becomes the color of the mana it produced
     * (Foraging Wickermaw). The mana choice context carries the source permanent id for unrelated
     * tagging as well, so the id alone must not recolor the source.
     */
    public static boolean sourceBecomesProducedColor(Permanent source) {
        return source.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .flatMap(ability -> ability.getEffects().stream())
                .anyMatch(effect -> effect instanceof AwardAnyColorManaEffect anyColor
                        && anyColor.sourceBecomesProducedColorUntilEndOfTurn());
    }
}
