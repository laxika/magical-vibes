package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "FUT", collectorNumber = "26")
@CardRegistration(set = "TSR", collectorNumber = "25")
public class LymphSliver extends Card {

    public LymphSliver() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(
                Subjects.narrowed(Subjects.allCreatures(), new PermanentHasSubtypePredicate(CardSubtype.SLIVER)))
                .preventing(1));
    }
}
