package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetedGraveyardCardsEffect;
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
     * The stack entry of {@code ability} of the resolved {@code source}, activated by {@code controllerId} as
     * {@code request} asks with the X {@code xValue}, resolving {@code effects}. An ability of a spell targets that
     * spell (the spell is the object its effects change). An ability of a card in a graveyard, in exile or in the
     * command zone, or of an emblem (named by the card that made it), has its targets as announced: a group of
     * permanents or players, the cards in graveyards it targets, a spell, or one permanent or player; a card in a graveyard or in exile is kept in that stay, for its effects to
     * find it (CR 400.7). An ability of a card in a hand has its targets as announced too, except a cycling ability
     * whose targets belong to its "when you cycle" trigger.
     */
    static StackEntry create(GameData gameData, ActivationSources.ResolvedSource source, UUID controllerId,
                             ActivatedAbility ability, List<CardEffect> effects, ActivationRequest request,
                             int xValue) {
        Card card = source.card();
        StackEntry entry = switch (source.source()) {
            case ActivationSource.InGraveyard ignored ->
                    graveyardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.InExile ignored -> {
                StackEntry exileEntry = cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
                exileEntry.setSourceExileEntryVersion(
                        gameData.exileEntryVersionsOf(List.of(card.getId())).get(card.getId()));
                yield exileEntry;
            }
            case ActivationSource.InCommandZone ignored ->
                    cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.OfEmblem ignored ->
                    cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.OnStack ignored -> {
                StackEntry abilityEntry = entry(card, controllerId, card.getName() + "'s ability", effects,
                        card.getId(), Zone.STACK);
                abilityEntry.setActivePlayerId(gameData.activePlayerId);
                abilityEntry.setSourceStackCardId(card.getId());
                abilityEntry.setTargetFilter(ability.getTargetFilter());
                yield abilityEntry;
            }
            case ActivationSource.InHand ignored -> handEntry(gameData, card, controllerId, ability, effects, request,
                    xValue);
            case ActivationSource.InLibrary ignored -> entry(card, controllerId,
                    card.getName() + "'s library ninjutsu ability", effects, null, null);
            default -> throw new IllegalStateException(
                    "Abilities activated from " + source.zone() + " take their own route");
        };
        entry.setSourceZone(source.zone());
        return entry;
    }

    private static StackEntry graveyardEntry(GameData gameData, Card card, UUID controllerId,
                                             ActivatedAbility ability, List<CardEffect> effects,
                                             ActivationRequest request, int xValue) {
        StackEntry entry = cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
        entry.setTriggeringCardId(card.getId());
        entry.setTriggeringCardGraveyardEntryVersion(gameData.graveyardEntryVersion(card.getId()));
        entry.setSourceGraveyardEntryVersion(gameData.graveyardEntryVersion(card.getId()));
        if (ability.getEffects().stream().anyMatch(ExileSelfFromGraveyardCost.class::isInstance)
                && gameData.findExiledCard(card.getId()) != null) {
            // "Shuffle it into its owner's library" finds the card its cost exiled, in that stay (CR 400.7j).
            entry.setSourceExileEntryVersion(gameData.exileEntryVersionsOf(List.of(card.getId())).get(card.getId()));
        }
        return entry;
    }

    /**
     * The entry of {@code ability} of {@code card}, a card that isn't a permanent, with the targets {@code request}
     * announces: a group of permanents or players, the cards in graveyards it targets, a spell, or one permanent or
     * player.
     */
    private static StackEntry cardEntry(GameData gameData, Card card, UUID controllerId, ActivatedAbility ability,
                                        List<CardEffect> effects, ActivationRequest request, int xValue) {
        String description = card.getName() + "'s ability";
        List<CardEffect> entryEffects = new ArrayList<>(effects);
        boolean targetGroup = announcesTargetGroup(ability);
        List<UUID> graveyardTargetIds = targetGroup || request.targetZone() != Zone.GRAVEYARD
                ? List.of() : request.targetIds();
        StackEntry entry;
        if (targetGroup) {
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects,
                    xValue, request.targetId(), null, Map.of(), null, List.of(), new ArrayList<>(request.targetIds()));
        } else if (!graveyardTargetIds.isEmpty()) {
            // Graveyard-card targets fizzle one by one, as the graveyard handlers find them (CR 608.2b).
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects,
                    xValue, request.targetId(), null, Map.of(), Zone.GRAVEYARD, new ArrayList<>(graveyardTargetIds),
                    List.of());
            for (UUID targetId : graveyardTargetIds) {
                entry.getMixedZoneTargetGraveyardVersions().put(targetId, gameData.graveyardEntryVersion(targetId));
            }
        } else if (ability.targetsSpellOnStack(null)) {
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects,
                    xValue, request.targetId(), null, Map.of(), Zone.STACK, List.of(), List.of());
        } else {
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects,
                    xValue, request.targetId(), Map.of());
        }
        entry.setTargetFilter(ability.getTargetFilter());
        if (targetGroup) {
            configureTargets(entry, ability, request.targetIds());
        }
        return entry;
    }

    private static StackEntry handEntry(GameData gameData, Card card, UUID controllerId, ActivatedAbility ability,
                                        List<CardEffect> effects, ActivationRequest request, int xValue) {
        if (ability.isNinjutsuAbility()) {
            return entry(card, controllerId, card.getName() + "'s ninjutsu ability", effects, null, null);
        }
        String description = card.getName() + "'s ability";
        StackEntry entry;
        if (request.targetZone() == Zone.GRAVEYARD) {
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description,
                    new ArrayList<>(effects), xValue, null, null, Map.of(), Zone.GRAVEYARD,
                    new ArrayList<>(request.targetIds()), List.of());
        } else {
            // A cycling ability's announced targets are its "when you cycle" trigger's (LibraryEvent.Cycled).
            boolean ownTargets = !ability.isCyclingTriggerTargets();
            List<UUID> targetIds = ownTargets && !request.targetIds().isEmpty() ? request.targetIds() : null;
            entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description,
                    new ArrayList<>(effects), xValue, ownTargets ? request.targetId() : null, null, Map.of(),
                    ability.isNeedsSpellTarget() ? Zone.STACK : null, List.of(),
                    targetIds != null ? new ArrayList<>(targetIds) : List.of());
            if (ownTargets) {
                configureTargets(entry, ability, targetIds);
            }
        }
        entry.setCyclingAbility(ability.isCyclingAbility());
        if (ability.isSourceStaysInHand()) {
            entry.setSourceHandEntryVersion(gameData.handEntryVersions.getOrDefault(card.getId(), 0L));
        }
        return entry;
    }

    /**
     * Whether {@code ability}, activated from a graveyard, announces a group of permanents or players as its targets
     * (Soul of Shandalar) rather than cards in graveyards or a single target: its targets are then the request's
     * {@link ActivationRequest#targetIds()}, as a permanent's would be.
     */
    static boolean announcesTargetGroup(ActivatedAbility ability) {
        return !targetsGraveyardCards(ability)
                && (ability.isMultiTarget() || ability.isXScaledTargets() || ability.getMaxTargets() > 1);
    }

    private static boolean targetsGraveyardCards(ActivatedAbility ability) {
        return EffectResolution.targetGraveyardCards(ability.getEffects()) != null
                || ability.getEffects().stream().anyMatch(effect ->
                effect instanceof TargetedGraveyardCardsEffect targetCards && !targetCards.targetPlayer()
                        || effect instanceof ReturnTargetCardsFromGraveyardToHandEffect
                        || effect instanceof ExileCardsFromGraveyardEffect
                        || effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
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
