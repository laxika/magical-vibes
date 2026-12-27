package com.github.laxika.magicalvibes.model.effect;

/**
 * What happens after looking at the top cards of target player's library — the action axis of
 * {@link LookAtTopCardsOfTargetLibraryEffect}.
 */
public enum TargetLibraryAction {
    /** The look alone; the cards stay on top in their order (Dewdrop Spy, Orcish Spy). */
    LOOK_ONLY,
    /** The controller may have the target player shuffle their library (Visions). */
    MAY_SHUFFLE
}
