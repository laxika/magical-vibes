package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "EMN", collectorNumber = "38")
public class RepelTheAbominable extends Card {

    public RepelTheAbominable() {
        addSpellEffect(PreventDamageEffect.dealtBy(
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.HUMAN))));
    }
}
