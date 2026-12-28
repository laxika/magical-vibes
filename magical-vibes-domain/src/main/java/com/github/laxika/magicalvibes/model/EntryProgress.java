package com.github.laxika.magicalvibes.model;

/**
 * How far what a stack entry pauses for has come: what was chosen or done so far while players are asked the rest
 * ({@link StackEntry#progress}). It belongs to the entry, so it is copied and gone with it. An effect that asks players
 * as it resolves keeps what they answered here, never in {@code GameData}: {@link PlayersAsked} serves any effect whose
 * players each answer before anything happens, {@link DivisionAsked} any that divides a total object by object,
 * {@link CardPicks} any that asks a player for cards from a list, {@link EnteringInTurn} one whose cards enter one at a
 * time.
 */
public sealed interface EntryProgress permits TriggerChoices, PlayersAsked, UnlessAnswer, DivisionAsked,
        CardPicks, EnteringInTurn {

    /** Whether this is a later state of {@code earlier}, not the choices of something else. */
    default boolean goesOnWith(EntryProgress earlier) {
        return earlier.getClass() == getClass();
    }
}
