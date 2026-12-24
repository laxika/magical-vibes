package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The damage of one combat damage step, from its assignment until it has been dealt with its results. It lives in the
 * domain model because the step can wait: for a player's choice, or on the stack when a card puts the completed
 * damage assignment there.
 */
@InCopies(InCopies.Treatment.COPIED)
public class CombatDamageState {

    /**
     * Redirect shields (floating effects whose payload is a {@link SourcePermanentAndControllerNextDamageRedirectShield})
     * in force at the start of this simultaneous damage event.
     */
    public List<FloatingContinuousEffect> sharedRedirectShields = List.of();
    /**
     * The one-shot {@link SourceKeyedRedirectShield}s a damage step's combat damage already used: all of a step's combat
     * damage is dealt at once (CR 510.2), so each keeps redirecting the rest of its source's damage in that step.
     * Cleared as each damage step begins.
     */
    public final List<FloatingContinuousEffect> usedSourceKeyedRedirects =
            new ArrayList<>();

    /** The choices of players the step waits for before it goes on. */
    public int pendingOptionalDamageChoices;
    public boolean awaitingOptionalDamageChoices;

    /**
     * The combat damage assigned in this step, collected per recipient before replacement and
     * prevention effects apply: each recipient's portions become one damage event (CR 510.2).
     */
    public final Map<UUID, List<DamagePortion>> collectedPortions = new LinkedHashMap<>();
    /** Damage events of this step still to be run through their recipients' replacement effects. */
    public final List<DamageEvent> pendingDamageEvents = new ArrayList<>();
    /** The step's damage as its replacement and prevention effects left it, not dealt yet: it is dealt all at once. */
    public final List<DamageEvent> finishedEvents = new ArrayList<>();
    /** Whether the step's damage has been dealt, the step waiting for a choice about its results since. */
    public boolean damageDealt;
    /** How many objects the stack had as the damage was dealt: more once the step's abilities triggered. */
    public int stackSizeBeforeDamage;
    /** What each source dealt each recipient, players first, once the damage has been dealt. */
    public final List<DamageDealtEvent> dealt = new ArrayList<>();

    /** The permanents Dralnu's replacement sacrifices permanents for once the step's damage is dealt, by id. */
    public final Map<UUID, Permanent> pendingDralnuReplacementTargets = new LinkedHashMap<>();
    /** The damage each of {@link #pendingDralnuReplacementTargets} would have been dealt. */
    public final Map<UUID, Integer> pendingDralnuReplacementDamage = new LinkedHashMap<>();
    /** Creatures a prevention effect shuffles into their owners' libraries once the step's damage is dealt. */
    public final Map<UUID, Permanent> permanentsToShuffleAfterDamage = new LinkedHashMap<>();
}
