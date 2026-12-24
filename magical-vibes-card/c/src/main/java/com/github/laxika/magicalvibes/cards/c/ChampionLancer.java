package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "S99", collectorNumber = "11")
@CardRegistration(set = "ME4", collectorNumber = "8")
public class ChampionLancer extends Card {

    public ChampionLancer() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentIsCreaturePredicate()));
    }
}
