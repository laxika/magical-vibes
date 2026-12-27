package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.effect.DamageModification;

import java.util.List;
import java.util.function.Supplier;

/**
 * The effects of one kind that apply to the damage of one {@link DamageCandidateSource.DamageContext}, looked up when a
 * rule first asks. Several rules offer them, and nothing changes while they are collected.
 */
final class FoundModifications<E extends DamageModification> {

    private List<DamageModifications.Applicable<E>> found;

    List<DamageModifications.Applicable<E>> get(Supplier<List<DamageModifications.Applicable<E>>> lookUp) {
        if (found == null) {
            found = lookUp.get();
        }
        return found;
    }
}
