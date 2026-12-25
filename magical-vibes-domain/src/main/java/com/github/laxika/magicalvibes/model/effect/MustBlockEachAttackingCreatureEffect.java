package com.github.laxika.magicalvibes.model.effect;

/**
 * "[This creature] blocks each attacking creature if able" (Blaze of Glory), floated on the creature by a resolution
 * ({@link ApplyRuleToPermanentEffect}): a requirement for each attacker it can legally block (CR 509.1c). How many
 * creatures it can block is another rule ({@link CanBlockAnyNumberOfCreaturesEffect}).
 */
public record MustBlockEachAttackingCreatureEffect() implements CardEffect {
}
