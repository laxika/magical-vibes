package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import static com.github.laxika.magicalvibes.model.CardType.CREATURE;

@CardRegistration(set = "WOE", collectorNumber = "107")
@CardRegistration(set = "WOE", collectorNumber = "342")
public class SpecterOfMortality extends Card {

    public SpecterOfMortality() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(new CardTypePredicate(CREATURE)),
                        Integer.MAX_VALUE, "creature cards from your graveyard to exile"),
                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.exiled(), QueueReflexiveAbilityEffect.withEventValue(
                        BoostEffect.allCreatures(new Scaled(new EventValue(), -1),
                                new Scaled(new EventValue(), -1),
                                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())),
                        new AmountThisWay(StepKind.EXILE))));
    }
}
