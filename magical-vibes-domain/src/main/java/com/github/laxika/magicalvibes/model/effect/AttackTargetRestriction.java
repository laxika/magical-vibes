package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.UUID;

/**
 * What a creature put onto the battlefield attacking, or a token created attacking, attacks when the effect says so
 * ("a tapped token that's attacking that player", "tapped and attacking that player or a planeswalker they control"):
 * the effect specifies it instead of the creature's controller choosing among every defending player, planeswalker a
 * defending player controls and battle a defending player protects (CR 508.4). The player is worked out once as the
 * effect is applied ({@link Side}); a creature with nothing it may attack enters but isn't attacking (CR 508.4a).
 *
 * @param player                    "that player": the defending player it attacks, or whose planeswalker it attacks;
 *                                  never a target
 * @param planeswalkersTheyControl  whether it may attack a planeswalker that player controls instead, its controller
 *                                  choosing which as it enters
 */
public record AttackTargetRestriction(PlayerSubject player, boolean planeswalkersTheyControl) {

    public AttackTargetRestriction {
        Objects.requireNonNull(player, "player");
        if (player.declaresTarget()) {
            throw new IllegalArgumentException("What it attacks is no target: " + player);
        }
    }

    /** "Attacking that player". */
    public static AttackTargetRestriction player(PlayerSubject player) {
        return new AttackTargetRestriction(player, false);
    }

    /** "Attacking that player or a planeswalker they control". */
    public static AttackTargetRestriction playerOrTheirPlaneswalkers(PlayerSubject player) {
        return new AttackTargetRestriction(player, true);
    }

    /**
     * The restriction as the effect applied it: the player it named, {@code null} when it named none (the creature then
     * attacks nothing, CR 508.4a), and whether that player's planeswalkers may be attacked instead.
     */
    public record Side(UUID playerId, boolean planeswalkersTheyControl) {
    }
}
