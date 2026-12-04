package com.github.laxika.magicalvibes.model.effect;

/**
 * Exiles the source permanent and returns it tapped and attacking at the beginning of the next declare attackers step
 * of the player it returns for: under its controller's control on their next turn ("return it to the battlefield
 * under your control tapped and attacking at the beginning of the declare attackers step on your next turn", Meandering
 * Towershell), or {@link #warpStrike() under its owner's control} at that player's next declare attackers step, which
 * can be this turn's, where it can't be blocked that combat (Noctis, Heir Apparent's Warp-Strike).
 *
 * @param returnCantBeBlocked whether the returned creature can't be blocked that combat
 * @param underOwnersControl  whether it returns under its owner's control at its owner's next declare attackers step,
 *                            not under the ability controller's at theirs
 */
public record ExileSelfReturnAtNextTurnDeclareAttackersEffect(boolean returnCantBeBlocked, boolean underOwnersControl)
        implements CardEffect {

    public ExileSelfReturnAtNextTurnDeclareAttackersEffect() {
        this(false, false);
    }

    /** Noctis's Warp-Strike: back under its owner's control at that player's next declare attackers step, unblockable. */
    public static ExileSelfReturnAtNextTurnDeclareAttackersEffect warpStrike() {
        return new ExileSelfReturnAtNextTurnDeclareAttackersEffect(true, true);
    }
}
