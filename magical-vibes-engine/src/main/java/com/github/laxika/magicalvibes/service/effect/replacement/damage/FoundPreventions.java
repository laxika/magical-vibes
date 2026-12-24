package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import java.util.List;
import java.util.function.Supplier;

/**
 * The preventions that apply to the damage of one {@link DamageCandidateSource.DamageContext}, looked up when a rule
 * first asks. Several rules offer them, each a different kind, and nothing changes while they are collected.
 */
final class FoundPreventions {

    private List<DamagePreventions.Applicable> found;

    List<DamagePreventions.Applicable> get(Supplier<List<DamagePreventions.Applicable>> lookUp) {
        if (found == null) {
            found = lookUp.get();
        }
        return found;
    }
}
