package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CountAsCreaturesEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

/** Shared rules for permanents that contribute more than one creature to creature counts. */
public final class CreatureCountSupport {

    private CreatureCountSupport() {
    }

    /** Returns whether a permanent filter includes the creature-count characteristic. */
    public static boolean countsCreatures(PermanentPredicate predicate) {
        if (predicate instanceof PermanentIsCreaturePredicate) {
            return true;
        }
        if (predicate instanceof PermanentAllOfPredicate allOf) {
            return allOf.predicates().stream().anyMatch(CreatureCountSupport::countsCreatures);
        }
        if (predicate instanceof PermanentAnyOfPredicate anyOf) {
            return anyOf.predicates().stream().anyMatch(CreatureCountSupport::countsCreatures);
        }
        return false;
    }

    /** Returns the number contributed by one permanent: one, unless a static ability it has says more. */
    public static int creatureCount(GameData gameData, Permanent permanent, GameQueryService gameQueryService) {
        return gameQueryService.staticAbilitiesInForce().of(gameData, permanent, CountAsCreaturesEffect.class).stream()
                .mapToInt(CountAsCreaturesEffect::count).reduce(1, Math::max);
    }
}
