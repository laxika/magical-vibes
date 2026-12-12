package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "66")
public class SilenceTheEcho extends Card {

    public SilenceTheEcho() {
        PermanentPredicate creatureOrPlaneswalker = new PermanentAnyOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsPlaneswalkerPredicate()));

        // As an additional cost to cast this spell, sacrifice a creature or planeswalker or pay {3}.
        addCastingCost(AnyOfCost.of(
                SacrificePermanentCost.of(1, creatureOrPlaneswalker, "a creature or planeswalker"),
                new PayManaCost("{3}")));

        // Destroy target creature or planeswalker.
        target(new PermanentPredicateTargetFilter(creatureOrPlaneswalker,
                "Target must be a creature or planeswalker"))
                .addSpellEffect(new DestroyTargetPermanentEffect());
    }
}
