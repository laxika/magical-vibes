package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.UUID;

/**
 * An emblem in the command zone. {@code timestamp} is its CR 613.7 timestamp, taken when the
 * emblem was created; hand-built emblems without one use 0 (before every other effect).
 * {@code triggeredAbilities} are the emblem's triggered abilities as abilities ("whenever you cast a
 * creature or planeswalker spell, …"), which the trigger collectors read from the command zone;
 * {@code staticEffects} holds its static abilities. {@code source} is what the emblem's effects are shown as coming
 * from on the permanents they modify: the object that made it, named as it was when the emblem was made, so a
 * face-down source is named only to the players who may look at it (CR 708.5); {@code sourceCard}'s name is its
 * public rendering.
 */
public record Emblem(UUID controllerId, List<CardEffect> staticEffects, Card sourceCard,
                     List<ActivatedAbility> activatedAbilities, long timestamp,
                     List<TriggeredAbility> triggeredAbilities, GameText source) {
    public Emblem {
        staticEffects = List.copyOf(staticEffects);
        activatedAbilities = List.copyOf(activatedAbilities);
        triggeredAbilities = List.copyOf(triggeredAbilities);
        if (source == null) {
            source = GameText.plain(sourceCard != null && sourceCard.getName() != null
                    ? sourceCard.getName() : "Emblem");
        }
    }

    /** An emblem shown as coming from {@code sourceCard}'s name, which every player may read. */
    public Emblem(UUID controllerId, List<CardEffect> staticEffects, Card sourceCard,
                  List<ActivatedAbility> activatedAbilities, long timestamp,
                  List<TriggeredAbility> triggeredAbilities) {
        this(controllerId, staticEffects, sourceCard, activatedAbilities, timestamp, triggeredAbilities, null);
    }

    public Emblem(UUID controllerId, List<CardEffect> staticEffects, Card sourceCard,
                  List<ActivatedAbility> activatedAbilities, long timestamp) {
        this(controllerId, staticEffects, sourceCard, activatedAbilities, timestamp, List.of());
    }

    public Emblem(UUID controllerId, List<CardEffect> staticEffects, Card sourceCard) {
        this(controllerId, staticEffects, sourceCard, List.of(), 0L);
    }
}
