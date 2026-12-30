package com.github.laxika.magicalvibes.model;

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

    /** Which combat damage step of its combat phase it is. */
    public enum Phase {
        /** Only creatures with firstest strike deal damage, and only to creatures. */
        FIRSTEST_STRIKE,
        /** Creatures with first strike or double strike deal damage (CR 510.4). */
        FIRST_STRIKE,
        /** The remaining creatures and those with double strike deal damage. */
        REGULAR
    }

    public final Phase phase;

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
    public final List<DamageDealtEvent.Hit> dealt = new ArrayList<>();

    /** The permanents Dralnu's replacement sacrifices permanents for once the step's damage is dealt, by id. */
    public final Map<UUID, Permanent> pendingDralnuReplacementTargets = new LinkedHashMap<>();
    /** The damage each of {@link #pendingDralnuReplacementTargets} would have been dealt. */
    public final Map<UUID, Integer> pendingDralnuReplacementDamage = new LinkedHashMap<>();

    public CombatDamageState(Phase phase) {
        this.phase = phase;
    }
}
