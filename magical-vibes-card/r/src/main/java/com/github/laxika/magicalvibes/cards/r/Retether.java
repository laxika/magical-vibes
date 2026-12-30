package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;

@CardRegistration(set = "PLC", collectorNumber = "13")
@CardRegistration(set = "WOC", collectorNumber = "72")
public class Retether extends Card {

    public Retether() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardIsAuraPredicate())
                .enchantingOnly(Subjects.allCreatures()));
    }
}
