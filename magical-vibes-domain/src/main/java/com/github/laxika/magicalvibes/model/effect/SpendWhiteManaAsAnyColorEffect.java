package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect: the controller may spend white mana as though it were mana of any color, and may
 * spend other mana only as though it were colorless mana (Celestial Dawn). Both halves are one
 * permission — the restriction on non-white mana is what makes the card a drawback as well as a
 * fixer, so they are modelled together.
 *
 * <p>The engine gives it to each of the controller's payments as
 * {@code ManaSpendPermissions#whiteAsAnyColorOtherColorless} (CR 609.4b). Sibling of
 * {@link SpendWhiteManaAsRedEffect}.
 */
public record SpendWhiteManaAsAnyColorEffect() implements CardEffect {
}
