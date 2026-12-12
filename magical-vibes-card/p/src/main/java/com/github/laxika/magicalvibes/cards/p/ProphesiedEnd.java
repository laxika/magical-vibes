package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.effect.Subjects;

/**
 * Prophesied End — {1}{W} Instant.
 * Destroy target creature. If it wasn't attacking, its controller draws a card.
 */
@CardRegistration(set = "FRA", collectorNumber = "17")
public class ProphesiedEnd extends Card {

    public ProphesiedEnd() {
        target(TargetFilters.creature())
                .addSpellEffect(new DestroyTargetPermanentEffect())
                .addSpellEffect(new ConditionalEffect(
                        new NotCondition(new TargetPermanentMatches(new PermanentIsAttackingPredicate())),
                        new DrawCardEffect(1, Subjects.controllerOf(Subjects.target()))));
    }
}
