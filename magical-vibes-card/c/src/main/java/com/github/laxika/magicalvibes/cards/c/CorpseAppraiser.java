package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SNC", collectorNumber = "178")
public class CorpseAppraiser extends Card {

    public CorpseAppraiser() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(creatureCard,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                new ConditionalEffect(HappenedThisWay.exiled(),
                        LookAtTopCardsEffect.chooseNToHandRestToGraveyard(3, 1))));
    }
}
