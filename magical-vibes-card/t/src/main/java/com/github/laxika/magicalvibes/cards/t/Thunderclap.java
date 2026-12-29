package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "219")
public class Thunderclap extends Card {

    public Thunderclap() {
        addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.of(1, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), "a Mountain"))));

        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(3));
    }
}
