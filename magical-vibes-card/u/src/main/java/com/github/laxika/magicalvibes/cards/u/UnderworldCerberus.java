package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardsCantBeTargetedEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "THS", collectorNumber = "208")
public class UnderworldCerberus extends Card {

    public UnderworldCerberus() {
        addStaticEffect(BlockerCountRestrictionEffect.atLeast(3));
        addStaticEffect(new GraveyardCardsCantBeTargetedEffect());
        addTrigger(Triggers.dies(ObjectRelation.THIS), SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.sourceCard()),
                new PutCardsIntoHandEffect(Subjects.cardsInGraveyards(
                        Subjects.eachPlayer(),
                        new CardTypePredicate(CardType.CREATURE)))));
    }
}
