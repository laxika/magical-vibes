package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "186")
public class Crash extends Card {

    public Crash() {
        // You may sacrifice a Mountain rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.of(1, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), "a Mountain"))));

        // Destroy target artifact.
        target(TargetFilters.artifact()).addSpellEffect(new DestroyTargetPermanentEffect());
    }
}
