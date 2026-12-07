package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Protection from matching battlefield permanents, excluding spells with the same characteristics: "protection from
 * legendary creatures", "protection from Ring-bearers" ({@code PermanentIsRingBearerPredicate}, judged as the
 * protection is checked, so it follows the Ring-bearer designation).
 */
public record ProtectionFromPermanentsMatchingEffect(PermanentPredicate predicate) implements CardEffect {
}
