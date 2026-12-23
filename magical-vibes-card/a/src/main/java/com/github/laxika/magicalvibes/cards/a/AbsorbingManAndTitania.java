package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageFromCreaturesEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "MSC", collectorNumber = "510")
public class AbsorbingManAndTitania extends Card {

    public AbsorbingManAndTitania() {
        addStaticEffect(DoubleDamageFromCreaturesEffect.fromSourcesYouControl(
                new PermanentIsCreaturePredicate(), new CardTypePredicate(CardType.CREATURE)));
    }
}
