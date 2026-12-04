package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * "Create a token, then attach this Equipment to it" read as the first permanent created earlier by the same resolution
 * (Wooden Cane, Valkyrie's Sword; "attach those Equipment to it", Helm of Kaldra): attaches every Equipment matching
 * {@code equipmentFilter} to it: the blueprint's token, not one a replacement added after it (Chatterfang's Squirrels).
 * Unlike the attach verb's created-permanent choice ({@link AttachSourceEquipmentToTargetCreatureEffect#toCreatedPermanent})
 * it never asks which of several created tokens.
 *
 * @param equipmentFilter filter for the Equipment to attach
 */
public record AttachMatchingEquipmentToCreatedPermanentEffect(PermanentPredicate equipmentFilter)
        implements CardEffect {
}
