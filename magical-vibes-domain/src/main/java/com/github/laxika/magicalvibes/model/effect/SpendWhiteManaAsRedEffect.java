package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect: the controller may spend white mana as though it were red mana (Sunglasses of Urza).
 * A permission only — white mana keeps its actual color but may additionally pay red mana costs.
 * The engine gives it to each of the controller's payments as {@code ManaSpendPermissions#whiteAsRed} (CR 609.4b).
 */
public record SpendWhiteManaAsRedEffect() implements CardEffect {
}
