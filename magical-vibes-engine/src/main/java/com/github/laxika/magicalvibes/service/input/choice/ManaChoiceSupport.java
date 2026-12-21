package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TapTriggers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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
     * Completes {@code parkedActivation}, a mana ability parked until its mana's colour was chosen, once that mana is
     * in {@code playerId}'s pool: the land-tap watchers see the land tapped for the colours it produced (CR 106.12a),
     * the ability counts as resolved, and the triggers this raises go with the activation, so reverting it removes
     * them. Does nothing when nothing of {@code playerId}'s is parked.
     */
    public void completeParkedManaActivation(GameData gameData, PendingManaActivation parkedActivation,
                                             UUID playerId, int manaProduced) {
        if (parkedActivation == null || !parkedActivation.playerId().equals(playerId)) {
            return;
        }
        List<StackEntry> answerTriggers = new ArrayList<>();
        Permanent source = gameQueryService.findPermanentById(gameData, parkedActivation.permanentId());
        if (source == null) {
            // The source left the battlefield as its mana ability resolved (Gemstone Mine's final
            // use): it was still tapped for mana, so land-tap watchers see it as it last existed.
            Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(parkedActivation.permanentId()))
                    .findFirst().orElse(null);
            if (departed != null && departed.getCard().hasType(CardType.LAND)) {
                int stackBeforeTriggers = gameData.stack.size();
                gameData.rulesEvents.occur(new TapEvent.LandTappedForMana(playerId, departed.getId(),
                        newlyProducedColors(gameData, parkedActivation, playerId)));
                if (gameData.stack.size() > stackBeforeTriggers) {
                    List<StackEntry> triggers = new ArrayList<>(
                            gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()));
                    gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()).clear();
                    gameData.pendingManaAbilityTriggers.addAll(triggers);
                    answerTriggers.addAll(triggers);
                }
            }
        }
        if (source != null) {
            int stackBeforeTriggers = gameData.stack.size();
            if (gameQueryService.isLand(gameData, source)) {
                Set<ManaColor> produced = newlyProducedColors(gameData, parkedActivation, playerId);
                gameData.rulesEvents.occur(parkedActivation.withoutTap()
                        ? new TapEvent.LandManaAbilityAddedMana(playerId, source.getId(), produced)
                        : new TapEvent.LandTappedForMana(playerId, source.getId(), produced));
            }
            gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(new SpellEvent.ManaAbilityResolved(source, playerId, manaProduced)));
            if (gameData.stack.size() > stackBeforeTriggers) {
                List<StackEntry> triggers = new ArrayList<>(
                        gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()));
                gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()).clear();
                gameData.pendingManaAbilityTriggers.addAll(triggers);
                answerTriggers.addAll(triggers);
            }
        }
        // Triggers the chosen colour fires belong to the activation too: reverting it removes them,
        // and a standalone activation that has any stops being revertable.
        AbilityActivationService.completeParkedManaActivation(gameData,
                parkedActivation.withMoreDeferredTriggers(answerTriggers));
    }

    private Set<ManaColor> newlyProducedColors(GameData gameData, PendingManaActivation parkedActivation,
                                               UUID playerId) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        Set<ManaColor> producedColors = EnumSet.noneOf(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            if (parkedActivation.allManaBefore() != null
                    && pool.getAllManaTotals().getOrDefault(color, 0)
                    > parkedActivation.allManaBefore().getOrDefault(color, 0)) {
                producedColors.add(color);
            }
        }
        return producedColors;
    }

    /**
     * Resolves the held triggered mana abilities that waited for the type of mana a land produced, now that it is
     * {@code manaColor} (CR 106.12a, 605.4a).
     */
    public void resolveProducedManaTriggers(GameData gameData, ManaColor manaColor) {
        List<StackEntry> triggers = gameData.pendingManaAbilityTriggers.stream()
                .filter(StackEntry::isAwaitingProducedManaColor)
                .toList();
        gameData.pendingManaAbilityTriggers.removeAll(triggers);
        for (StackEntry trigger : triggers) {
            if (tapTriggers.putResolvedProducedManaTrigger(
                    gameData, trigger, manaColor)) {
                continue;
            }
            trigger.setProducedManaColors(Set.of(manaColor));
            // A triggered mana ability resolves at once (CR 605.4a), as it would had the mana been known as it triggered.
            tapTriggers.resolveAtOnce(gameData, trigger);
        }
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
