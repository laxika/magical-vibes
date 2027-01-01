package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DSC", collectorNumber = "336")
public class IAmUntouchable extends Card {

    public IAmUntouchable() {
        // You and permanents you control have hexproof.
        addStaticEffect(new GrantControllerKeywordEffect(Keyword.HEXPROOF));
        addStaticEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.otherPermanentsYouControl()));

        // When combat damage is dealt to you, create a 4/4 colorless Scarecrow artifact creature
        // token with vigilance, then abandon this scheme.
        addTrigger(Triggers.youAreDealtCombatDamage(),
                SequenceEffect.of(
                        CreateTokenEffect.colorlessCreature("Scarecrow", 4, 4, CardSubtype.SCARECROW)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.VIGILANCE),
                        new SacrificeSelfEffect()));
    }
}
