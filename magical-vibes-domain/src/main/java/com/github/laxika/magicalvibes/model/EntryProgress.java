package com.github.laxika.magicalvibes.model;

/**
 * How far what a stack entry pauses for has come: what was chosen or done so far while players are asked the rest
 * ({@link StackEntry#progress}). It belongs to the entry, so it is copied and gone with it.
 */
public sealed interface EntryProgress permits TriggerChoices, PlayersAsked {
}
