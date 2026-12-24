package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;


@CardRegistration(set = "DGM", collectorNumber = "68")
@CardRegistration(set = "C19", collectorNumber = "191")
public class EmmaraTandris extends Card {

    public EmmaraTandris() {
        // "Prevent all damage that would be dealt to creature tokens you control."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.narrowed(Subjects.creaturesYouControl(),
                new PermanentIsTokenPredicate())));
    }
}
