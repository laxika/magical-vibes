package com.github.laxika.magicalvibes.model.rules;

import java.util.List;
import java.util.Objects;

/**
 * A combat damage step's damage was dealt (CR 510.2): the event the combat-damage abilities and the damage abilities
 * that see combat damage trigger on (CR 603.2). The step's damage is one event, matched as it is dealt, before the
 * state-based actions; most of the abilities it triggers are held ({@code GameData.triggersHeldForCombatDamage})
 * and go on the stack in a second stage, after those actions.
 *
 * @param stage             which part of the step's abilities this is
 * @param damage            what each source dealt each recipient in the step, one event for each pair, players first
 */
public record CombatDamageStepEvent(Stage stage, List<DamageDealtEvent> damage) implements RulesEvent {

    /** The two stages of a combat damage step's abilities. */
    public enum Stage {
        /** As the damage is dealt, before the state-based actions: the step's abilities trigger. */
        DEALT,
        /** After the state-based actions the damage caused: the held abilities go on the stack. */
        AFTER_STATE_BASED_ACTIONS
    }

    public CombatDamageStepEvent {
        Objects.requireNonNull(stage, "stage");
        damage = List.copyOf(damage);
    }

    /** This event itself: it is matched as it is emitted. */
    @Override
    public CombatDamageStepEvent deepCopy() {
        return this;
    }
}
