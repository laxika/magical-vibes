package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.StaticCreatureBoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;

import java.util.Set;
import java.util.UUID;

/**
 * The AI's reading of a static P/T boost: the power and toughness (and keywords) it gives a creature of its subject now.
 * A {@link StaticCreatureBoostEffect} reads its fixed numbers. A {@link DynamicStaticBoostEffect} evaluates its amounts
 * against the current game, as its handler does: from the source permanent and its controller (a card not yet on the
 * battlefield reads as a source-less estimate for {@code controllerId}, so "+1/+1 for each Gate you control" counts the
 * Gates already there), or, when the amounts are read from each affected creature, from {@code affected} and its
 * controller ("+1/+0 for each time it has attacked this turn", Moraug) and as a source-less estimate when the caller
 * names no creature, which reads a per-creature count as 0. The AI's static-boost scorers read every boost through
 * this, so a dynamic anthem, Aura or Equipment is scored at what it gives now.
 */
public record StaticBoostReading(int powerBoost, int toughnessBoost, Set<Keyword> grantedKeywords,
                                 PermanentSubject subject, PermanentPredicate filter) {

    /**
     * {@code effect}'s boost to {@code affected} (or, when {@code null}, its nominal boost), or {@code null} when it
     * is not a static P/T boost. {@code source} is the boost's permanent, {@code null} for a card not yet on the
     * battlefield; {@code controllerId} its controller.
     */
    public static StaticBoostReading of(AmountEvaluationService amounts, GameData gameData, CardEffect effect,
                                        Permanent source, UUID controllerId, Permanent affected) {
        if (effect instanceof StaticCreatureBoostEffect boost) {
            return new StaticBoostReading(boost.powerBoost(), boost.toughnessBoost(),
                    boost.grantedKeywords() == null ? Set.of() : boost.grantedKeywords(), boost.subject(),
                    boost.filter());
        }
        if (effect instanceof DynamicStaticBoostEffect boost) {
            AmountContext context = boost.amountsFromTarget()
                    ? affected != null
                            ? AmountContext.forStaticEffect(affected, gameData.findControllerOf(affected))
                            : AmountContext.forEstimation(controllerId)
                    : source != null
                            ? AmountContext.forStaticEffect(source, controllerId)
                            : AmountContext.forEstimation(controllerId);
            return new StaticBoostReading(amounts.evaluate(gameData, boost.powerBoost(), context),
                    amounts.evaluate(gameData, boost.toughnessBoost(), context), Set.of(), boost.subject(),
                    boost.filter());
        }
        return null;
    }

    /** {@code effect}'s nominal boost, read without an affected creature; {@code null} when it is not a P/T boost. */
    public static StaticBoostReading of(AmountEvaluationService amounts, GameData gameData, CardEffect effect,
                                        Permanent source, UUID controllerId) {
        return of(amounts, gameData, effect, source, controllerId, null);
    }

    /**
     * The subject of {@code effect}'s static P/T boost, read without evaluating its amounts, or {@code null} when it is
     * not a static P/T boost; for a caller that only asks which creatures a boost reaches.
     */
    public static PermanentSubject boostSubject(CardEffect effect) {
        if (effect instanceof StaticCreatureBoostEffect boost) {
            return boost.subject();
        }
        return effect instanceof DynamicStaticBoostEffect boost ? boost.subject() : null;
    }

    /** The score weight the AI gives this boost on one creature: power ×3, toughness ×1.5, each keyword 3. */
    public double perCreatureValue() {
        return powerBoost * 3.0 + toughnessBoost * 1.5 + grantedKeywords.size() * 3.0;
    }
}
