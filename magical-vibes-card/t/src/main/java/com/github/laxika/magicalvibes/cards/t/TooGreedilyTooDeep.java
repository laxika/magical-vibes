package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "LTC", collectorNumber = "72")
@CardRegistration(set = "LTC", collectorNumber = "152")
@CardRegistration(set = "LTC", collectorNumber = "482")
public class TooGreedilyTooDeep extends Card {

    public TooGreedilyTooDeep() {
        // Put target creature card from a graveyard onto the battlefield under your control.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE)));

        // That creature deals damage equal to its power to each other creature.
        addSpellEffect(DealDamageEffect.toEachOther(Subjects.returnedThisResolution(), Subjects.allCreatures(),
                new SourcePower()));
    }
}
