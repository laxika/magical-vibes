package com.github.laxika.magicalvibes.model.trigger;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Something happens in combat: creatures attack (CR 508.1), block (CR 509.1) or become blocked (CR 509.1h), or
 * an attacking creature isn't blocked. Build it through {@link Triggers}.
 *
 * @param event    what happens
 * @param relation how the creature that attacks, blocks or becomes blocked relates to the ability's source:
 *                 {@link ObjectRelation#THIS} for "this creature", {@link ObjectRelation#YOU_CONTROL} for "a creature
 *                 you control", {@link ObjectRelation#ANY} for "a creature",
 *                 {@link ObjectRelation#EQUIPPED} or {@link ObjectRelation#ENCHANTED} for the creature the source is
 *                 attached to, {@link ObjectRelation#OPPONENT_CONTROLS} for "a creature an opponent controls"
 * @param filter   what the creature must be, or {@code null} for any creature: "whenever a Dragon you control attacks"
 *                 is {@code Triggers.creatureYouControlAttacks().withFilter(new PermanentHasSubtypePredicate(DRAGON))}.
 *                 For "this creature blocks" and "this creature becomes blocked" it is the creature on the other side
 *                 of the block, "blocks a creature with flying", "becomes blocked by a white creature" (CR 509.3f;
 *                 with {@code TriggerOptions.EACH_BLOCKER} once for each blocker it matches, and on an Aura or
 *                 Equipment without it once if one or more blockers match: Hedron Blade's "becomes blocked by one or
 *                 more colorless creatures"); for every other event it is the creature that attacks,
 *                 blocks or becomes blocked. The collectors read it from the ability, so {@link #watchKey()} drops it
 */
public record CombatTrigger(CombatEvent event, ObjectRelation relation, PermanentPredicate filter) implements Trigger {

    public CombatTrigger {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(relation, "relation");
    }

    /** A trigger on any creature that relates to the source as {@code relation} says. */
    public CombatTrigger(CombatEvent event, ObjectRelation relation) {
        this(event, relation, null);
    }

    /**
     * This trigger narrowed to a creature that matches {@code filter}, as {@link #filter} says: "whenever a Dragon you
     * control attacks", "whenever this creature becomes blocked by a white creature".
     */
    public CombatTrigger withFilter(PermanentPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (this.filter != null) {
            throw new IllegalStateException("This combat trigger already has a filter: " + this);
        }
        return new CombatTrigger(event, relation, filter);
    }

    /**
     * The trigger without the filter the combat collectors read from the ability, so a lookup by the unfiltered
     * trigger finds the ability.
     */
    @Override
    public Trigger watchKey() {
        return filter == null ? this : new CombatTrigger(event, relation);
    }

    @Override
    public boolean triggersOnAbilityTriggering() {
        return event == CombatEvent.ATTACKING_CREATURE_ABILITY_TRIGGERS;
    }

    /**
     * What happens in combat that a {@link CombatTrigger} triggers on. The values without "one or more" trigger once
     * for each creature; those with it once for each declaration, however many creatures it
     * involves.
     */
    public enum CombatEvent {
        /**
         * A creature is declared as an attacker: "whenever this creature attacks". On an Aura or Equipment, the
         * {@link ObjectRelation#THIS} form is "whenever enchanted (equipped) creature attacks", or the ability the
         * Aura or Equipment grants that creature.
         */
        ATTACKS,
        /** A creature attacks you or a planeswalker you control. */
        ATTACKS_YOU_OR_YOUR_PLANESWALKER,
        /** A creature attacks you. */
        ATTACKS_YOU,
        /**
         * A creature attacks while you're the defending player: it attacks you, a planeswalker you control or a battle
         * you protect.
         */
        ATTACKS_WHILE_YOU_DEFEND,
        /** One or more creatures attack: "whenever you attack", "whenever a player attacks". */
        ONE_OR_MORE_ATTACK,
        /** One or more creatures attack a player: "whenever you attack a player", once for each player attacked. */
        ONE_OR_MORE_ATTACK_A_PLAYER,
        /** One or more creatures attack a player or planeswalker, once for each one attacked. */
        ONE_OR_MORE_ATTACK_A_PLAYER_OR_PLANESWALKER,
        /**
         * One or more creatures attack one of your opponents, once for each opponent attacked: "whenever a player attacks
         * one of your opponents". The relation is the attacking player's: {@link ObjectRelation#ANY} for "a player",
         * {@link ObjectRelation#OPPONENT_CONTROLS} for "an opponent attacks another one of your opponents".
         */
        ONE_OR_MORE_ATTACK_YOUR_OPPONENT,
        /** One or more creatures attack you. */
        ONE_OR_MORE_ATTACK_YOU,
        /** An opponent attacks a planeswalker you control with one or more creatures, once for each planeswalker. */
        ONE_OR_MORE_ATTACK_YOUR_PLANESWALKER,
        /** An attacking creature causes a triggered ability of its own to trigger (Firebender Ascension). */
        ATTACKING_CREATURE_ABILITY_TRIGGERS,
        /**
         * This creature enlists a creature: its controller pays the cost of its enlist ability by tapping that creature
         * as it attacks (CR 702.154c). The filter is the enlisted creature's ("enlists a nontoken creature"), which is
         * the stack entry's triggering permanent.
         */
        ENLISTS,
        /** A creature attacks and isn't blocked. */
        ATTACKS_UNBLOCKED,
        /** One or more creatures attack you and aren't blocked. */
        ONE_OR_MORE_ATTACK_YOU_UNBLOCKED,
        /** A creature blocks. On an Aura or Equipment, the {@link ObjectRelation#THIS} form is the attached creature. */
        BLOCKS,
        /** This creature blocks two or more creatures. */
        BLOCKS_TWO_OR_MORE,
        /** One or more creatures block. */
        ONE_OR_MORE_BLOCK,
        /**
         * A creature becomes blocked. On an Aura or Equipment, the {@link ObjectRelation#THIS} form is the attached
         * creature.
         */
        BECOMES_BLOCKED,
        /** One or more creatures become blocked. */
        ONE_OR_MORE_BECOME_BLOCKED
    }
}
