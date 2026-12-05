package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "YTDM", collectorNumber = "27")
public class TerritorialStrike extends Card {

    public TerritorialStrike() {
        addCastingCost(BeholdCost.optional(CardSubtype.DRAGON));
        var nonlandPermanent = TargetFilters.nonlandPermanent();
        target(nonlandPermanent)
                .addSpellEffect(new DestroyTargetPermanentEffect(nonlandPermanent.predicate()))
                .addSpellEffect(new ConditionalEffect(new BeholdCostPaid(),
                        PerpetuallyBoostCardEffect.toCards(Subjects.beheld(), 2, 2)));
    }
}
