package com.github.laxika.magicalvibes.model;

/**
 * One "this turn" store that the cleanup step clears (CR 514.2), tracked so that under Runed Terror's sequential
 * phases the part of it created while one player was active can outlive another player's cleanup step (see
 * {@link EndOfTurnStateShare}): each record made while a player was active lasts until that player's cleanup step
 * (Runed Terror ruling). The constants without a prefix are stores of a {@link Permanent}
 * ({@link Permanent#captureEndOfTurnState()}); the {@code GAME_} ones are game-wide {@link GameData} stores
 * ({@link GameData#captureGameEndOfTurnState()}).
 *
 * <p>Only turn history and per-turn bookkeeping are kept here:
 * <ul>
 *   <li>a permanent's per-turn status (blocked with no creature blocking it, saddled) and turn history (times
 *       regenerated, the permanents tapped for its abilities, such as the Merfolk tapped for Vodalian War Machine,
 *       and the creatures that crewed it);</li>
 *   <li>the delayed and global triggered abilities that end this turn ({@link Kind#LIST}, so one used in between
 *       is not restored), Stolen Uniform's "when you lose control of that Equipment this turn" ones included, which
 *       {@code GameData.endControlLossDelayedAbilitiesOfThisTurn} ends only after control is recomputed;</li>
 *   <li>the game's turn-history records: the speed, play-from-exile, cast-from-outside-hand, foretell and
 *       first-non-draw-step-draw records, the exiled-card count, and the left-the-graveyard and creature-exile
 *       records ({@link Kind#COUNTS} by player for the counts).</li>
 * </ul>
 *
 * <p>A "this turn" record read from the turn's rules events ({@code GameData.turnHistory()}) gets no constant either:
 * under sequential phases {@code GameData.endTurnHistoryOf} drops the part of the turn history recorded while the
 * player whose cleanup step it is was active.
 *
 * <p>An effect a resolution makes ("until end of turn", "this turn") never gets a constant or a field here: it is a
 * floating effect with a {@code Duration}, and the duration clock ends it, Runed Terror's per-player cleanup
 * included. Bookkeeping of one draw or one spell that cannot be pending across a cleanup step
 * ({@code GameData.drawReplacementsAppliedToCurrentDraw}, {@code drawStepFirstDrawTaken},
 * {@code spellsPaidUsingPendingAnyManaTypeThisTurn}) has no constant either.
 *
 * <p>A new turn-history or per-turn bookkeeping store of a {@link Permanent} needs a constant here, its cases in
 * {@code Permanent.endOfTurnStateValue} and {@code addEndOfTurnStateValue}, and its reset in
 * {@code TurnCleanupService.resetEndOfTurnModifiers} (through {@link Permanent#resetModifiers()} for a status). A
 * game-wide one needs a {@code GAME_} constant, its cases in {@code GameData.gameEndOfTurnStateValue} and
 * {@code addGameEndOfTurnStateValue}, and its reset in {@code TurnCleanupService.resetEndOfTurnModifiers}. A
 * {@code GAME_} store backed by a map of lists is a {@link Kind#LIST} of its {@code Map.entry(key, element)} pairs,
 * and one backed by a map of {@code int} counts is a {@link Kind#COUNTS}.
 */
public enum EndOfTurnStateField {

    BLOCKED_WITHOUT_BLOCKERS(Kind.FLAG),
    SADDLED(Kind.FLAG),
    TIMES_REGENERATED(Kind.ADDITIVE),
    TAPPED_PERMANENTS_FOR_ABILITY(Kind.LIST),
    CREATURES_THAT_CREWED(Kind.SET),
    GAME_TEMPORARY_GLOBAL_TRIGGERED_ABILITIES_THIS_TURN(Kind.LIST),
    GAME_PLAYERS_WHOSE_SPEED_INCREASED(Kind.SET),
    GAME_PLAYERS_WHO_PLAYED_CARD_FROM_EXILE(Kind.SET),
    GAME_PLAYERS_WHO_PLAYED_OR_CAST_FROM_OUTSIDE_HAND(Kind.SET),
    GAME_PLAYERS_WHO_FORETOLD(Kind.SET),
    GAME_CARDS_EXILED(Kind.ADDITIVE),
    GAME_FIRST_NON_DRAW_STEP_DRAW_REPLACEMENTS_USED(Kind.SET),
    GAME_PLAYERS_WHOSE_CARDS_LEFT_GRAVEYARD(Kind.SET),
    GAME_PLAYERS_WHOSE_CREATURE_CARDS_LEFT_GRAVEYARD(Kind.SET),
    GAME_CARDS_LEFT_GRAVEYARD_COUNTS(Kind.COUNTS),
    GAME_CREATURE_EXILE_COUNTS(Kind.COUNTS);

    /** How a field's value is split between players and recombined. */
    public enum Kind {
        /** A {@code boolean}: credited to the player active when it became true. */
        FLAG,
        /** An {@code int} sum of contributions (regeneration and exile counts): each player keeps their own delta. */
        ADDITIVE,
        /** A set: each element is credited to the player active when it was added. */
        SET,
        /** A list compared by {@code equals}: each added element is credited to the active player. */
        LIST,
        /**
         * A map of {@code int} counts by key (the cards that left each player's graveyard, the creatures exiled
         * from the battlefield by their controller): each player keeps their per-key delta, never more than what is
         * left for that key.
         */
        COUNTS
    }

    private final Kind kind;

    EndOfTurnStateField(Kind kind) {
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
