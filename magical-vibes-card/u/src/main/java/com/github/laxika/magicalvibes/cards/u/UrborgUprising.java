package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "APC", collectorNumber = "53")
@CardRegistration(set = "EMA", collectorNumber = "111")
@CardRegistration(set = "VMA", collectorNumber = "144")
@CardRegistration(set = "DMR", collectorNumber = "107")
public class UrborgUprising extends Card {

    public UrborgUprising() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)));
        addSpellEffect(new DrawCardEffect());
    }
}
