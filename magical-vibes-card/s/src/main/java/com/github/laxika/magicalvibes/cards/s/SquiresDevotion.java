package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "RIX", collectorNumber = "25")
public class SquiresDevotion extends Card {

    public SquiresDevotion() {
        // Enchant creature
        target(TargetFilters.creature())
                // Enchanted creature gets +1/+1 and has lifelink.
                .addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()))
                .addStaticEffect(new GrantKeywordEffect(Keyword.LIFELINK, Subjects.attachedCreature()))
                // When this Aura enters, create a 1/1 white Vampire creature token with lifelink.
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                                .withKeywords(Keyword.LIFELINK));
    }
}
