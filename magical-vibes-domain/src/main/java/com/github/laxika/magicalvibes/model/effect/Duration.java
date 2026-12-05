package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.UUID;

/**
 * How long an effect lasts. An effect a resolving spell or ability makes lasts as long as the spell or ability states,
 * and to the end of the game if it states nothing (CR 611.2a): it ends at an event ({@link #end}), or it lasts "for as
 * long as" something holds ({@link #asLongAs}, CR 611.2b) and ends for good once that stops holding. An effect of a
 * static ability lasts as long as the ability does ({@link #STATIC}).
 *
 * <p>Most effects begin as the spell or ability resolves; one that applies only "during your next turn" or "after this
 * turn" begins later ({@link #start}), and until then it does nothing.
 *
 * <p>The named constants are the durations cards write; every duration is one of them, or one of them measured from
 * another object or player than its effect's source and controller ({@link #anchor}): "for as long as that creature
 * remains tapped" ({@link #tracking}), "for as long as they control it" ({@link #measuredFrom}).
 *
 * @param start    when the effect begins to apply; {@link Start#NOW} for one that applies as it is created
 * @param end      the event that ends the effect; {@link End#NEVER} for one that lasts to the end of the game or for
 *                 as long as {@link #asLongAs} holds
 * @param asLongAs what a "for as long as" duration holds while, or {@code null} for a duration that ends at an event
 * @param combatPhase for {@link Start#COMBAT_PHASE_OF_THIS_TURN}, which of this turn's combat phases it applies
 *                    during, counted from 1; 0 for every other start
 * @param anchor      what it is measured from instead of its effect's source and controller, or {@code null} for those
 */
public record Duration(Start start, End end, AsLongAs asLongAs, int combatPhase, Anchor anchor) {

    /**
     * What a duration is measured from when that isn't its effect's source and its effect's controller. As a card
     * writes it, it names subjects ({@link #tracked}, {@link #player}); as the effect resolves, the verb locks them to
     * the object and player they name then ({@link #trackedId}, {@link #playerId}), so the duration keeps following
     * those (CR 611.2b: "for as long as that creature remains tapped" follows that creature, wherever the effect's
     * source goes). The duration clock reads only a locked anchor.
     *
     * @param tracked   the permanent a "for as long as" duration follows in place of its source: the one it stays on
     *                  the battlefield, tapped or attached to the affected permanent while ("for as long as that Aura
     *                  is attached to it", Eriette); {@code null} for the source
     * @param player    the player whose control, turns and casts the duration reads in place of its effect's
     *                  controller ("for as long as they control it", Vislor Turlough); {@code null} for the controller
     * @param trackedId the permanent {@link #tracked} named as the effect resolved; set only on a locked anchor
     * @param playerId  the player {@link #player} named as the effect resolved; set only on a locked anchor
     */
    public record Anchor(PermanentSubject tracked, PlayerSubject player, UUID trackedId, UUID playerId) {

        public Anchor {
            if ((tracked != null || player != null) == (trackedId != null || playerId != null)) {
                throw new IllegalArgumentException("An anchor names subjects or is locked to what they named");
            }
        }

        /** Whether it is locked to the object and player its subjects named as the effect resolved. */
        public boolean isLocked() {
            return trackedId != null || playerId != null;
        }
    }

    /** When an effect begins to apply. */
    public enum Start {
        /** As the spell or ability that creates it resolves. */
        NOW,
        /** As the next turn begins: "after the current turn has ended" (warp, CR 702.185a). */
        AFTER_THIS_TURN,
        /** As its controller's next turn begins: "during your next turn". */
        YOUR_NEXT_TURN,
        /**
         * As the next turn of the player it affects begins: "during target player's next turn" (Taunt), or of the
         * controller of the permanent it affects: "during its controller's next turn".
         */
        AFFECTED_PLAYERS_NEXT_TURN,
        /**
         * As the next combat phase of the controller of the permanent it affects begins: "attacks during its
         * controller's next combat phase if able"; on a player, that player's next combat phase.
         */
        AFFECTED_CONTROLLERS_NEXT_COMBAT,
        /**
         * As the {@link #combatPhase}-th combat phase of this turn begins: "during that combat" of an added combat
         * phase (CR 500.8). If the turn ends before that combat begins, the effect never applies.
         */
        COMBAT_PHASE_OF_THIS_TURN
    }

    /** The event that ends an effect. */
    public enum End {
        /** Nothing ends it: it lasts to the end of the game (CR 611.2a) or for as long as its condition holds. */
        NEVER,
        /** The cleanup step: "until end of turn" and "this turn" effects end there (CR 514.2). */
        END_OF_TURN,
        /** The beginning of the next end step. */
        NEXT_END_STEP,
        /** The beginning of the next end step of its controller's turn (this turn's, if it has not begun). */
        YOUR_NEXT_END_STEP,
        /** The end of the combat phase. */
        END_OF_COMBAT,
        /** The beginning of its controller's next turn. */
        YOUR_NEXT_TURN,
        /** The beginning of the next turn, whoever's it is. */
        NEXT_TURN,
        /** The cleanup step of its controller's next turn. */
        END_OF_YOUR_NEXT_TURN,
        /** The cleanup step of the next turn, whoever's it is: "this turn and next turn". */
        END_OF_NEXT_TURN,
        /** The next untap step of the affected permanent's controller, not the effect's controller. */
        AFFECTED_CONTROLLERS_NEXT_UNTAP_STEP,
        /** The beginning of its controller's next upkeep. */
        YOUR_NEXT_UPKEEP,
        /** The end of its controller's next upkeep. */
        END_OF_YOUR_NEXT_UPKEEP,
        /** The end of the upkeep step it was created in, whoever's upkeep that is. */
        END_OF_UPKEEP,
        /** Any player casting a creature spell. */
        CREATURE_SPELL_CAST,
        /** Its controller casting a spell its effect matches. */
        MATCHING_SPELL_CAST,
        /** The player its effect names casting a spell its effect matches. */
        TARGET_PLAYER_MATCHING_SPELL_CAST,
        /** Its source card being cast from exile. */
        SOURCE_CARD_CAST_FROM_EXILE,
        /** A player planeswalking. */
        PLANESWALK
    }

    /** What a "for as long as" duration holds while (CR 611.2b). */
    public enum AsLongAs {
        /**
         * Its source stays on the battlefield; a control effect, and an effect that says "for as long as you control"
         * it, also only while its creator controls the source (Olivia Voldaren).
         */
        SOURCE_ON_BATTLEFIELD,
        /** Its source stays on the battlefield and its creator controls it ("for as long as you control this Saga"). */
        SOURCE_CONTROLLED,
        /** Its source stays on the battlefield, whoever controls it ("for as long as this creature remains"). */
        SOURCE_REMAINS,
        /**
         * Its source hasn't left the battlefield: "until this enchantment leaves the battlefield" (Oubliette, Gaea's
         * Liege). Unlike a "for as long as" duration it doesn't end as its source phases out, which isn't leaving
         * (CR 702.26d).
         */
        SOURCE_UNTIL_LEAVES,
        /**
         * Its source stays on the battlefield under its creator's control: "until you lose control of" it (suspend's
         * haste, CR 702.62a). Unlike a "for as long as" duration it doesn't end as its source phases out, which changes
         * neither zone nor control (CR 702.26d).
         */
        SOURCE_UNTIL_CONTROL_LOST,
        /** Its source stays on the battlefield, under its creator's control, and tapped (Seasinger). */
        SOURCE_TAPPED,
        /** Its source stays tapped, whoever controls it (Vedalken Shackles). */
        SOURCE_REMAINS_TAPPED,
        /**
         * Its source, an Aura or Equipment, stays attached to the affected permanent, as a rule or a static ability
         * keeps it: reconfigure's "isn't a creature" (CR 702.151b), an Aura's "you control enchanted creature",
         * "enchanted creature is a copy of" (Metamorphic Alteration). Phasing out doesn't end it: the attachment phases
         * out and in with the permanent (CR 702.26g).
         */
        ATTACHED,
        /**
         * "For as long as this Equipment remains attached to it" from a resolution (Blade of Shared Souls, Assimilation
         * Aegis): ends as its source becomes unattached or leaves, and, as a "for as long as" duration that tracks both,
         * as the source or the affected permanent phases out (CR 702.26f).
         */
        REMAINS_ATTACHED,
        /** Its source card stays in exile (teach); it ends as the card leaves exile, cast or not. */
        SOURCE_CARD_EXILED,
        /** The affected permanent stays face down (Roalesk's "for as long as it remains face down"). */
        AFFECTED_FACE_DOWN,
        /** The static ability that generates it applies (CR 611.3). */
        STATIC_ABILITY;

        /** Whether it holds only while its source permanent is on the battlefield: it ends as the source leaves. */
        public boolean needsSourceOnBattlefield() {
            return this != SOURCE_CARD_EXILED && this != STATIC_ABILITY && this != AFFECTED_FACE_DOWN;
        }

        /**
         * Whether it is a "for as long as" duration that tracks its source permanent, so it ends as that source phases
         * out: it can no longer see it (CR 702.26f).
         */
        public boolean endsAsSourcePhasesOut() {
            return this == SOURCE_ON_BATTLEFIELD || this == SOURCE_CONTROLLED || this == SOURCE_REMAINS
                    || this == SOURCE_TAPPED || this == SOURCE_REMAINS_TAPPED || this == REMAINS_ATTACHED;
        }

        /** Whether it lasts only while its source stays attached to the affected permanent. */
        public boolean needsAttachment() {
            return this == ATTACHED || this == REMAINS_ATTACHED;
        }

        /** Whether it holds only while its source stays tapped: it ends as the source untaps. */
        public boolean needsSourceTapped() {
            return this == SOURCE_TAPPED || this == SOURCE_REMAINS_TAPPED;
        }
    }

    /** No stated duration: it lasts to the end of the game (CR 611.2a), "becomes a creature permanently". */
    public static final Duration PERMANENT = new Duration(End.NEVER, null);
    /** "Until end of turn" (CR 514.2). */
    public static final Duration UNTIL_END_OF_TURN = new Duration(End.END_OF_TURN, null);
    /** Until the beginning of the next end step. */
    public static final Duration UNTIL_NEXT_END_STEP = new Duration(End.NEXT_END_STEP, null);
    /** "Until your next end step": the next end step of its controller's turn, this turn's if it has not begun. */
    public static final Duration UNTIL_YOUR_NEXT_END_STEP = new Duration(End.YOUR_NEXT_END_STEP, null);
    /** "Until end of combat" (Jade Statue). */
    public static final Duration UNTIL_END_OF_COMBAT = new Duration(End.END_OF_COMBAT, null);
    /** "Until your next turn". */
    public static final Duration UNTIL_YOUR_NEXT_TURN = new Duration(End.YOUR_NEXT_TURN, null);
    /** "Until the end of your next turn". */
    public static final Duration UNTIL_END_OF_YOUR_NEXT_TURN = new Duration(End.END_OF_YOUR_NEXT_TURN, null);
    /**
     * "This turn and next turn" (Peace Talks): through the cleanup step of the next turn, whoever's it is (CR 514.2).
     */
    public static final Duration THIS_TURN_AND_NEXT_TURN = new Duration(End.END_OF_NEXT_TURN, null);
    /** "Until its controller's next untap step" (Orcish Farmer), keyed to the affected permanent's controller. */
    public static final Duration UNTIL_CONTROLLERS_NEXT_UNTAP_STEP =
            new Duration(End.AFFECTED_CONTROLLERS_NEXT_UNTAP_STEP, null);
    /** "Until your next upkeep" (Cycle of Life). */
    public static final Duration UNTIL_CONTROLLERS_NEXT_UPKEEP = new Duration(End.YOUR_NEXT_UPKEEP, null);
    /** Through the end of its controller's next upkeep. */
    public static final Duration UNTIL_END_OF_CONTROLLERS_NEXT_UPKEEP =
            new Duration(End.END_OF_YOUR_NEXT_UPKEEP, null);
    /** Until the end of the current upkeep step (Forecast: a card revealed during it). */
    public static final Duration UNTIL_END_OF_UPKEEP = new Duration(End.END_OF_UPKEEP, null);
    /** Until any player casts a creature spell. */
    public static final Duration UNTIL_CREATURE_SPELL_CAST = new Duration(End.CREATURE_SPELL_CAST, null);
    /** Until its controller casts a spell its effect matches. */
    public static final Duration UNTIL_MATCHING_SPELL_CAST = new Duration(End.MATCHING_SPELL_CAST, null);
    /** Until the player its effect names casts a spell its effect matches. */
    public static final Duration UNTIL_TARGET_PLAYER_MATCHING_SPELL_CAST =
            new Duration(End.TARGET_PLAYER_MATCHING_SPELL_CAST, null);
    /** Until its source card is cast from exile. */
    public static final Duration UNTIL_SOURCE_CARD_CAST_FROM_EXILE =
            new Duration(End.SOURCE_CARD_CAST_FROM_EXILE, null);
    /** Until a player planeswalks. */
    public static final Duration UNTIL_PLANESWALK = new Duration(End.PLANESWALK, null);
    /** For as long as its source is on the battlefield (Awakener Druid); see {@link AsLongAs#SOURCE_ON_BATTLEFIELD}. */
    public static final Duration WHILE_SOURCE_ON_BATTLEFIELD = new Duration(End.NEVER, AsLongAs.SOURCE_ON_BATTLEFIELD);
    /** "For as long as you control this Saga". */
    public static final Duration WHILE_SOURCE_CONTROLLED = new Duration(End.NEVER, AsLongAs.SOURCE_CONTROLLED);
    /** "For as long as this creature remains on the battlefield" (Infernal Denizen). */
    public static final Duration WHILE_SOURCE_REMAINS = new Duration(End.NEVER, AsLongAs.SOURCE_REMAINS);
    /** "Until [this permanent] leaves the battlefield": see {@link AsLongAs#SOURCE_UNTIL_LEAVES}. */
    public static final Duration UNTIL_SOURCE_LEAVES = new Duration(End.NEVER, AsLongAs.SOURCE_UNTIL_LEAVES);
    /** "Until you lose control of" it: see {@link AsLongAs#SOURCE_UNTIL_CONTROL_LOST}. */
    public static final Duration UNTIL_CONTROL_LOST = new Duration(End.NEVER, AsLongAs.SOURCE_UNTIL_CONTROL_LOST);
    /** For as long as you control its source and it remains tapped (Seasinger). */
    public static final Duration WHILE_SOURCE_TAPPED = new Duration(End.NEVER, AsLongAs.SOURCE_TAPPED);
    /** For as long as its source remains tapped (Vedalken Shackles). */
    public static final Duration WHILE_SOURCE_REMAINS_TAPPED =
            new Duration(End.NEVER, AsLongAs.SOURCE_REMAINS_TAPPED);
    /** For as long as its source card remains exiled (teach). */
    public static final Duration WHILE_SOURCE_CARD_EXILED = new Duration(End.NEVER, AsLongAs.SOURCE_CARD_EXILED);
    /** For as long as the affected permanent remains face down; it ends as the permanent is turned face up. */
    public static final Duration WHILE_FACE_DOWN = new Duration(End.NEVER, AsLongAs.AFFECTED_FACE_DOWN);
    /** For as long as its source, an Aura or Equipment, stays attached to the affected permanent. */
    public static final Duration WHILE_ATTACHED = new Duration(End.NEVER, AsLongAs.ATTACHED);
    /** "For as long as this Equipment remains attached to it": see {@link AsLongAs#REMAINS_ATTACHED}. */
    public static final Duration WHILE_REMAINS_ATTACHED = new Duration(End.NEVER, AsLongAs.REMAINS_ATTACHED);
    /** The effect of a static ability (CR 611.3): Auras, Equipment, Stations. */
    public static final Duration STATIC = new Duration(End.NEVER, AsLongAs.STATIC_ABILITY);

    /** "During your next turn": it applies from its controller's next turn's beginning to that turn's end. */
    public static final Duration DURING_YOUR_NEXT_TURN = new Duration(Start.YOUR_NEXT_TURN, End.END_OF_TURN, null);
    /** "During target player's next turn": it applies through the next turn of the player it affects (Taunt). */
    public static final Duration DURING_AFFECTED_PLAYERS_NEXT_TURN =
            new Duration(Start.AFFECTED_PLAYERS_NEXT_TURN, End.END_OF_TURN, null);
    /**
     * "You control target player during that player's next turn": it applies through the whole next turn of the player
     * it affects, cleanup steps included, and ends as the turn after it begins (CR 724.1).
     */
    public static final Duration THROUGH_AFFECTED_PLAYERS_NEXT_TURN =
            new Duration(Start.AFFECTED_PLAYERS_NEXT_TURN, End.NEXT_TURN, null);
    /**
     * "During its controller's next combat phase" (or, on a player, "during that player's next combat phase"): it
     * applies from that combat's beginning to its end.
     */
    public static final Duration DURING_AFFECTED_CONTROLLERS_NEXT_COMBAT =
            new Duration(Start.AFFECTED_CONTROLLERS_NEXT_COMBAT, End.END_OF_COMBAT, null);
    /** "After the current turn has ended": it applies from the next turn on (warp, CR 702.185a). */
    public static final Duration AFTER_THIS_TURN = new Duration(Start.AFTER_THIS_TURN, End.NEVER, null);

    /** A duration that begins as its effect is created. */
    public Duration(End end, AsLongAs asLongAs) {
        this(Start.NOW, end, asLongAs);
    }

    /** A duration that begins at {@code start}, which is not {@link Start#COMBAT_PHASE_OF_THIS_TURN}. */
    public Duration(Start start, End end, AsLongAs asLongAs) {
        this(start, end, asLongAs, 0);
    }

    /** A duration measured from its effect's source and controller. */
    public Duration(Start start, End end, AsLongAs asLongAs, int combatPhase) {
        this(start, end, asLongAs, combatPhase, null);
    }

    public Duration {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (asLongAs != null && end != End.NEVER) {
            throw new IllegalArgumentException("A \"for as long as\" duration ends at no event: " + end);
        }
        if ((start == Start.COMBAT_PHASE_OF_THIS_TURN) != (combatPhase > 0)) {
            throw new IllegalArgumentException("Only a duration that begins at a combat phase names one: " + start
                    + " " + combatPhase);
        }
        if (anchor != null && (anchor.tracked() != null || anchor.trackedId() != null)
                && (asLongAs == null || !asLongAs.needsSourceOnBattlefield())) {
            throw new IllegalArgumentException("Only a duration that follows a permanent tracks another one: "
                    + asLongAs);
        }
    }

    /**
     * This duration following the permanent {@code tracked} names in place of its source: "for as long as that
     * creature remains tapped" is {@code WHILE_SOURCE_REMAINS_TAPPED.tracking(target())} (Zygon Infiltrator), "for as
     * long as that Aura is attached to it" is {@code WHILE_REMAINS_ATTACHED.tracking(triggering())} (Eriette, the
     * Beguiler). The verb locks it to the permanent it names as the effect resolves; if it names none, the duration
     * never starts and the effect does nothing (CR 611.2b).
     */
    public Duration tracking(PermanentSubject tracked) {
        Objects.requireNonNull(tracked, "tracked");
        return withAnchor(new Anchor(tracked, anchor == null ? null : anchor.player(), null, null));
    }

    /**
     * This duration measured from the player {@code player} names in place of its effect's controller: its "you
     * control" and its "your" turn, step or cast are that player's. "It's goaded for as long as they control it" is
     * {@code WHILE_SOURCE_CONTROLLED.measuredFrom(controllerOf(source()))} (Vislor Turlough), while the goading player
     * stays the effect's controller. The verb locks it to the player it names as the effect resolves.
     */
    public Duration measuredFrom(PlayerSubject player) {
        Objects.requireNonNull(player, "player");
        return withAnchor(new Anchor(anchor == null ? null : anchor.tracked(), player, null, null));
    }

    /**
     * This duration locked to the permanent {@code trackedId} and the player {@code playerId} its anchor's subjects
     * named as the effect resolved ({@code null} for one it doesn't name).
     */
    public Duration locked(UUID trackedId, UUID playerId) {
        return withAnchor(new Anchor(null, null, trackedId, playerId));
    }

    /** This duration measured from its effect's source and controller: the named duration it was made from. */
    public Duration unanchored() {
        return anchor == null ? this : withAnchor(null);
    }

    private Duration withAnchor(Anchor anchor) {
        return new Duration(start, end, asLongAs, combatPhase, anchor);
    }

    /**
     * "During that combat": it applies from the beginning of this turn's {@code combatPhase}-th combat phase to that
     * combat's end (an added combat phase, CR 500.8).
     */
    public static Duration duringCombatPhase(int combatPhase) {
        return new Duration(Start.COMBAT_PHASE_OF_THIS_TURN, End.END_OF_COMBAT, null, combatPhase);
    }

    /** This duration for the combat phase {@code shift} combat phases later: combat phases were added before it. */
    public Duration laterCombatPhase(int shift) {
        return duringCombatPhase(combatPhase + shift);
    }

    /**
     * Whether it is tied to its source permanent: a "for as long as" duration that holds only while the source stays
     * on the battlefield, so the source must still be there for the effect to begin at all.
     */
    public boolean isSourceLinked() {
        return asLongAs != null && asLongAs.needsSourceOnBattlefield();
    }

    /** Whether an effect with this duration applies as soon as it is created. */
    public boolean startsNow() {
        return start == Start.NOW;
    }
}
