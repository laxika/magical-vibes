package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EOC", collectorNumber = "16")
@CardRegistration(set = "EOC", collectorNumber = "36")
public class ScouringSwarm extends Card {

    public ScouringSwarm() {
        Condition sevenLandCards = Conditions.cardsInGraveyardAtLeast(
                7, new CardTypePredicate(CardType.LAND));
        PermanentIsLandPredicate sacrificedLand = new PermanentIsLandPredicate();

        addTrigger(Triggers.sacrificed(sacrificedLand, ObjectRelation.YOU_CONTROL),
                new ConditionalEffect(sevenLandCards, CreateTokenCopyOfTargetPermanentEffect.sourceCopy().tapped()),
                new ConditionalEffect(new NotCondition(sevenLandCards),
                        CreateTokenEffect.creature("Insect", 1, 1, CardColor.BLACK, CardSubtype.INSECT)
                                .withKeywords(Keyword.FLYING).tapped()));
    }
}
