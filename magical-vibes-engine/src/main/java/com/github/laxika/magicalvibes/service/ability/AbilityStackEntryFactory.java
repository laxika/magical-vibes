package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds the stack object an activated ability becomes (CR 602.2a): an object that isn't a card, controlled by the
 * player who activated it, with the text of the ability, its effects being the ability's effects other than its costs.
 * The entry records the zone its source was activated from ({@link StackEntry#getSourceZone()}).
 */
final class AbilityStackEntryFactory {

    private AbilityStackEntryFactory() {
    }

    /** The effects {@code ability} has once its costs are paid: every effect that isn't a cost. */
    static List<CardEffect> resolutionEffects(ActivatedAbility ability) {
        return ability.getEffects().stream()
                .filter(effect -> !(effect instanceof CostEffect))
                .toList();
    }

    /**
     * The stack entry of {@code ability} of the resolved {@code source}, activated by {@code controllerId}, resolving
     * {@code effects}. An ability of a spell targets that spell (the spell is the object its effects change).
     */
    static StackEntry create(GameData gameData, ActivationSources.ResolvedSource source, UUID controllerId,
                             ActivatedAbility ability, List<CardEffect> effects) {
        Card card = source.card();
        StackEntry entry = switch (source.source()) {
            case ActivationSource.OnStack ignored -> {
                StackEntry abilityEntry = entry(card, controllerId, card.getName() + "'s ability", effects,
                        card.getId(), Zone.STACK);
                abilityEntry.setActivePlayerId(gameData.activePlayerId);
                abilityEntry.setSourceStackCardId(card.getId());
                abilityEntry.setTargetFilter(ability.getTargetFilter());
                yield abilityEntry;
            }
            case ActivationSource.InLibrary ignored -> entry(card, controllerId,
                    card.getName() + "'s library ninjutsu ability", effects, null, null);
            default -> throw new IllegalStateException(
                    "Abilities activated from " + source.zone() + " take their own route");
        };
        entry.setSourceZone(source.zone());
        return entry;
    }

    private static StackEntry entry(Card card, UUID controllerId, String description, List<CardEffect> effects,
                                    UUID targetId, Zone targetZone) {
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, effects, 0,
                targetId, null, Map.of(), targetZone, List.of(), List.of());
    }

    /**
     * Gives {@code entry} the target filters of {@code ability}: its one filter, one per target of
     * {@code targetIds} when it has several (the filter at the target's position, else its one filter), and its
     * constraint across them.
     */
    static void configureTargets(StackEntry entry, ActivatedAbility ability, List<UUID> targetIds) {
        entry.setTargetFilter(ability.getTargetFilter());
        if (targetIds != null && !ability.getMultiTargetFilters().isEmpty()) {
            List<TargetFilter> targetFilters = new ArrayList<>(targetIds.size());
            for (int i = 0; i < targetIds.size(); i++) {
                targetFilters.add(i < ability.getMultiTargetFilters().size()
                        ? ability.getMultiTargetFilters().get(i)
                        : ability.getTargetFilter());
            }
            entry.setTargetFilters(targetFilters);
        }
        entry.setMultiTargetConstraint(ability.getMultiTargetConstraint());
    }
}
