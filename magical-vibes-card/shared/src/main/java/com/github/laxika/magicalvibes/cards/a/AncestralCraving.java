package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;

/** Ancestral Craving, the prepare spell of Bloodline Recollector // Ancestral Craving (FRA 49). */
public class AncestralCraving extends Card {

    public AncestralCraving() {
        // Target player draws three cards and loses 3 life.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(new DrawCardEffect(3, Subjects.targetPlayer()));
        addSpellEffect(new LoseLifeEffect(3, Subjects.targetPlayer()));
    }
}
