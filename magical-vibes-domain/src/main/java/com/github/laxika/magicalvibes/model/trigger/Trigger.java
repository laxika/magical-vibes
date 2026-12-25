package com.github.laxika.magicalvibes.model.trigger;

import com.github.laxika.magicalvibes.model.AbilityZones;

/**
 * What a triggered ability triggers on: a game event and the filters it must match, or a game
 * state for a state trigger (CR 603.8). Triggers are pure data, like predicates: the engine, not
 * the trigger, decides whether something that happens in the game matches it.
 */
public sealed interface Trigger permits AbilityTrigger, AttachTrigger, ChapterTrigger, CombatTrigger,
        ControlChangeTrigger, CounterTrigger, DamageDealtTrigger, DamagePreventedTrigger, DayNightTrigger, FinalChapterTrigger, LandPlayTrigger,
        LibraryTrigger, LifeTrigger, ObjectActionTrigger, PermanentChangeTrigger, PlanarTrigger,
        PlayerActionTrigger, SpellTrigger, StateTrigger, StepTrigger, TapTrigger, TargetTrigger, ZoneChangeTrigger {

    /**
     * The zones a trigger condition on this trigger functions from when the card doesn't say
     * otherwise: the battlefield (CR 113.6). A trigger that can't trigger from the battlefield
     * returns the zones it can trigger from instead (CR 113.6k).
     */
    default AbilityZones defaultZones() {
        return AbilityZones.BATTLEFIELD;
    }

    /**
     * The trigger the matchers find this one's abilities by: this trigger without the filters they judge from the
     * ability (a filter, a Room door, a state trigger's game state), and for some the trigger of the event whose
     * matcher reads it (a counter or tap trigger, "becomes crewed for the first time each turn"). A trigger without
     * such filters is its own key.
     */
    default Trigger watchKey() {
        return this;
    }

    /**
     * Whether what this triggers on is another ability triggering: such an ability goes on the stack after every other
     * one that waits (CR 603.3b).
     */
    default boolean triggersOnAbilityTriggering() {
        return false;
    }

}
