package com.github.laxika.magicalvibes.model.amount;

/**
 * The total life lost this turn (from any source — direct loss and damage; damage causes loss of
 * life, CR 120.3a), summed over the players in scope, read from the turn history ({@code LifeHistory}).
 * Used by Tainted Sigil
 * ("you gain life equal to the total life lost by all players this turn" — {@link CountScope#ANY_PLAYER})
 * and Neheb, the Eternal ("add {R} for each 1 life your opponents have lost this turn" —
 * {@link CountScope#OPPONENTS}).
 */
public record LifeLostThisTurn(CountScope scope) implements DynamicAmount {
}
