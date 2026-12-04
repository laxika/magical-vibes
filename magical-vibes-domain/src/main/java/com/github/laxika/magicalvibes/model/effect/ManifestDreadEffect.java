package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.UUID;

/**
 * A player manifests dread: looks at the top two cards of their library, manifests one and puts the other into their
 * graveyard (CR 701.62a).
 *
 * <p>{@link #player()} names who manifests dread: {@link Subjects#you()} ({@link #forController()}), or another player
 * subject ({@link #by(PlayerSubject)}: "its controller manifests dread" after a destroy step is
 * {@code by(Subjects.controllerOf(Subjects.target()))}, read as the permanent last existed, CR 608.2h). Several players
 * each manifest dread in turn, in the order the subject names them. Without a player subject, the controller of the
 * spell the same entry targets manifests ({@link #forTargetSpellController()}), or else the owner of each card exiled
 * with the source permanent, one after another.
 *
 * @param player                          who manifests dread, or {@code null} for the other modes
 * @param useTargetSpellControllerLibrary whether the controller of the spell the same resolving entry targets manifests
 * @param libraryOwnerId                  an explicit player who manifests, or {@code null}; set by the handler when
 *                                        several players each manifest dread in turn
 */
public record ManifestDreadEffect(PlayerSubject player, boolean useTargetSpellControllerLibrary, UUID libraryOwnerId)
        implements CardEffect {

    /** The owner of each card exiled with the source permanent manifests dread. */
    public ManifestDreadEffect() {
        this(null, false, null);
    }

    /** You manifest dread. */
    public static ManifestDreadEffect forController() {
        return by(Subjects.you());
    }

    /** Each player {@code players} names manifests dread, one after another. */
    public static ManifestDreadEffect by(PlayerSubject players) {
        return new ManifestDreadEffect(Objects.requireNonNull(players, "players"), false, null);
    }

    /** The controller of the spell the same entry targets manifests dread. */
    public static ManifestDreadEffect forTargetSpellController() {
        return new ManifestDreadEffect(null, true, null);
    }
}
