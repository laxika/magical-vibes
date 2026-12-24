package com.github.laxika.magicalvibes.model;

/**
 * One "this turn" store that the cleanup step clears (CR 514.2), tracked so that under Runed Terror's sequential
 * phases the part of it created while one player was active can outlive another player's cleanup step (see
 * {@link EndOfTurnStateShare}): each record made while a player was active lasts until that player's cleanup step
 * (Runed Terror ruling). They are game-wide {@link GameData}
 * stores ({@link GameData#captureGameEndOfTurnState()}).
 *
 * <p>Only turn history and per-turn bookkeeping are kept here:
 * <ul>
 *   <li>the delayed and global triggered abilities that end this turn ({@link Kind#LIST}, so one used in between
 *       is not restored), Stolen Uniform's "when you lose control of that Equipment this turn" ones included, which
 *       {@code GameData.endControlLossDelayedAbilitiesOfThisTurn} ends only after control is recomputed.</li>
 * </ul>
 *
 * <p>A "this turn" record read from the turn's rules events ({@code GameData.turnHistory()}) gets no constant either:
 * under sequential phases {@code GameData.endTurnHistoryOf} drops the part of the turn history recorded while the
 * player whose cleanup step it is was active.
 *
 * <p>What keeps an ability or a replacement to once each turn (the speed and first-non-draw-step-draw records) lasts
 * through every cleanup step and is cleared as the next turn begins ({@code GameData.beginTurnRecords}).
 *
 * <p>An effect a resolution makes ("until end of turn", "this turn") never gets a constant or a field here: it is a
 * floating effect with a {@code Duration}, and the duration clock ends it, Runed Terror's per-player cleanup
 * included. Bookkeeping of one draw or one spell that cannot be pending across a cleanup step
 * ({@code GameData.drawStepFirstDrawTaken}, {@code spellsPaidUsingPendingAnyManaTypeThisTurn}) has no constant either.
 *
 * <p>A new store needs a {@code GAME_} constant, its cases in {@code GameData.gameEndOfTurnStateValue} and
 * {@code addGameEndOfTurnStateValue}, and its reset in {@code TurnCleanupService.resetEndOfTurnModifiers}.
 */
public enum EndOfTurnStateField {

    GAME_TEMPORARY_GLOBAL_TRIGGERED_ABILITIES_THIS_TURN(Kind.LIST);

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
