package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DredgeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RAV", collectorNumber = "172")
@CardRegistration(set = "DDJ", collectorNumber = "69")
@CardRegistration(set = "MMA", collectorNumber = "153")
@CardRegistration(set = "SLD", collectorNumber = "8")
@CardRegistration(set = "UMA", collectorNumber = "172")
@CardRegistration(set = "RVR", collectorNumber = "148")
@CardRegistration(set = "SLZ", collectorNumber = "80")
@CardRegistration(set = "SLZ", collectorNumber = "201")
@CardRegistration(set = "SLZ", collectorNumber = "322")
@CardRegistration(set = "TDC", collectorNumber = "96")
public class LifeFromTheLoam extends Card {

    public LifeFromTheLoam() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.LAND), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)));
        addStaticEffect(new DredgeEffect(3));
    }
}
