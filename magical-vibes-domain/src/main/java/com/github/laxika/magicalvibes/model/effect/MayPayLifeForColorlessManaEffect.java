package com.github.laxika.magicalvibes.model.effect;

/**
 * A player-scoped static: "any time you could activate a mana ability, you may pay 1 life. If you do, add {C}" (Channel,
 * {@code GrantStaticEffectToPlayerEffect.untilEndOfTurn(new MayPayLifeForColorlessManaEffect())}). Floated on the
 * player, it lets them pay 1 life for one unrestricted {@code {C}} when they could activate a mana ability
 * ({@code AbilityActivationService}), also while they are asked to pay a cost at resolution
 * ({@code ResolutionCostPaymentService}). Life can't be paid at 0 life or below or while the life total can't change
 * (CR 119.4, 119.8).
 */
public record MayPayLifeForColorlessManaEffect() implements CardEffect {
}
