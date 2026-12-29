package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONS", collectorNumber = "125")
@CardRegistration(set = "H09", collectorNumber = "28")
public class AphettoDredging extends Card {

    public AphettoDredging() {
        addSpellEffect(new PutCardsIntoHandEffect(
                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)
                        .choosing(new Together.OfACreatureTypeOfYourChoice())));
    }
}
