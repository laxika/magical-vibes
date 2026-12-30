package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasGreatestAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "119")
@CardRegistration(set = "CMD", collectorNumber = "193")
@CardRegistration(set = "CM2", collectorNumber = "153")
public class DesecratorHag extends Card {

    public DesecratorHag() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.oneOf(
                Subjects.cardsInYourGraveyard(new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                        new CardHasGreatestAmongCardsPredicate(Stat.POWER, Subjects.cardsInYourGraveyard(
                                new CardTypePredicate(CardType.CREATURE)))))),
                "a creature card with the greatest power to return to your hand")));
    }
}
