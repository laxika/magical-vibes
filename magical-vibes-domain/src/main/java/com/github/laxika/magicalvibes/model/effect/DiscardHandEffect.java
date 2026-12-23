package com.github.laxika.magicalvibes.model.effect;

/**
 * Makes one or more players discard their entire hand. The {@link PlayerSubject} names who
 * discards: {@code you()} (The Flame of Keld, "Discard your hand"), {@code eachPlayer()}
 * (Mindslicer, "each player discards their hand"), {@code targetPlayer()}, etc. Unlike {@link DiscardEffect} there is no
 * count or player choice — every card in the affected hand goes to the graveyard.
 *
 * @param player     who discards their hand; only {@code targetPlayer()} declares a player target
 * @param paidAsCost whether the discard is the optional action an "if you do" follows ("you may discard your hand. If
 *                   you do, ..."): a cost paid as the ability resolves (CR 118.12), so an "if an effect causes you to
 *                   discard" (Library of Leng) doesn't apply to it
 */
public record DiscardHandEffect(PlayerSubject player, boolean paidAsCost)
        implements CardEffect {

    /** A hand discarded because the spell or ability says so. */
    public DiscardHandEffect(PlayerSubject player) {
        this(player, false);
    }

    /** "You may discard your hand. If you do, ...": the optional discard, a cost (CR 118.12). */
    public static DiscardHandEffect asCost() {
        return new DiscardHandEffect(Subjects.you(), true);
    }

    /** Discards the controller's own hand. */
    public DiscardHandEffect() {
        this(Subjects.you());
    }

    @Override
    public TargetSpec targetSpec() {
        return player.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
