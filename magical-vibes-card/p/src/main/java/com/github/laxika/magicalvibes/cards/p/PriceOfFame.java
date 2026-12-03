package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "GRN", collectorNumber = "83")
@CardRegistration(set = "MKC", collectorNumber = "135")
@CardRegistration(set = "ZNC", collectorNumber = "52")
public class PriceOfFame extends Card {

    public PriceOfFame() {
        addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                TargetPredicates.permanents(new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY)), 2));
        target(TargetFilters.creature()).addSpellEffect(new DestroyTargetPermanentEffect());
        addSpellEffect(new SurveilEffect(2));
    }
}
