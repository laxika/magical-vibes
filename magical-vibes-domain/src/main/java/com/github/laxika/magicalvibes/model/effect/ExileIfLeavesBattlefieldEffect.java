package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StaticAbility;

import java.util.List;

/**
 * The static ability "If this permanent would leave the battlefield, exile it instead of putting it anywhere else"
 * (CR 614.1a), read live from the permanent: printed (Personal Decoy) it is gone while the permanent has lost its
 * abilities; granted ("it gains '…'", Geth, Thane of Contracts, The Eighth Doctor) it is applied in layer 6 in
 * timestamp order, so a "loses all abilities" effect older than the grant leaves it and a newer one removes it
 * (CR 613.1f, 613.7).
 *
 * <p>A replacement created by a resolving spell or ability ("If it would leave the battlefield, exile it instead",
 * Whip of Erebos, unearth) is not an ability of the permanent and is not this effect: it is
 * {@code Permanent.exileIfLeavesBattlefield}, which losing abilities doesn't touch.
 */
public record ExileIfLeavesBattlefieldEffect() implements ReplacementEffect {

    /** The ability "it gains" ({@code GameData.grantAbilityToPermanent}). */
    public static StaticAbility ability() {
        return new StaticAbility(List.of(new ExileIfLeavesBattlefieldEffect()));
    }

    /** The ability as a grant on a returned permanent ({@code ReturnCardFromGraveyardEffect.battlefieldEffectGrants}). */
    public static GrantEffectEffect grantedToReturned() {
        return new GrantEffectEffect(new ExileIfLeavesBattlefieldEffect(), Subjects.target());
    }
}
