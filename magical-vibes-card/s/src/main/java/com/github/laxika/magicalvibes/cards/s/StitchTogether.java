package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "JUD", collectorNumber = "72")
@CardRegistration(set = "CMD", collectorNumber = "102")
@CardRegistration(set = "FIC", collectorNumber = "286")
@CardRegistration(set = "C18", collectorNumber = "119")
@CardRegistration(set = "CM2", collectorNumber = "78")
public class StitchTogether extends Card {

    public StitchTogether() {
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);

        addSpellEffect(new ConditionalEffect(threshold,
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creature)));
        addSpellEffect(new ConditionalEffect(new NotCondition(threshold),
                PutCardsIntoHandEffect.targetFromYourGraveyard(creature)));
    }
}
