package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

@CardRegistration(set = "ATQ", collectorNumber = "30")
@CardRegistration(set = "ME4", collectorNumber = "143")
public class ArgothianTreefolk extends Card {

    public ArgothianTreefolk() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentIsArtifactPredicate()));
    }
}
