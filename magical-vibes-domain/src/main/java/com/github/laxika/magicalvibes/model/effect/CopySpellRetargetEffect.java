package com.github.laxika.magicalvibes.model.effect;

/**
 * Marker effect carried by the "you may choose new targets for the copy" choice after a spell is copied (CR 707.10c),
 * naming the staged copy by the prompt's {@code targetCardId}. {@code MayCopyHandlerService.handleCopySpellRetargetChoice}
 * offers the copy's legal targets. The ability-copy sibling is {@link CopyAbilityRetargetEffect}.
 */
public record CopySpellRetargetEffect() implements CardEffect {
}
