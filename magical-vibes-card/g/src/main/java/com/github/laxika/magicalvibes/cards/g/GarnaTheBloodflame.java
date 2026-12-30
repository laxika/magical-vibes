package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "194")
@CardRegistration(set = "UMA", collectorNumber = "200")
@CardRegistration(set = "DMC", collectorNumber = "151")
@CardRegistration(set = "C20", collectorNumber = "213")
public class GarnaTheBloodflame extends Card {

    public GarnaTheBloodflame() {
        // When Garna enters, return to your hand all creature cards in your graveyard
        // that were put there from anywhere this turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.allFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn()))));

        // Other creatures you control have haste.
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl()));
    }
}
