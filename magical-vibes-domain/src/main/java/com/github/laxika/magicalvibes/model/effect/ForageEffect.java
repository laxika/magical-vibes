package com.github.laxika.magicalvibes.model.effect;

/**
 * "Forage": exile three cards from your graveyard or sacrifice a Food (CR 701.61a), the player choosing when both are
 * possible; a player who can do neither can't forage. A {@link com.github.laxika.magicalvibes.model.StepKind#FORAGE}
 * step: it records once the chosen half is done, and nothing when the player can't forage, so "if you do" / "when you
 * do" is {@code ConditionalEffect(HappenedThisWay.foraged(), …)} after it. Foraging raises the "whenever you forage"
 * event. The cost form ("{2}, Forage:") is {@link ForageCost}.
 */
public record ForageEffect() implements CardEffect {
}
