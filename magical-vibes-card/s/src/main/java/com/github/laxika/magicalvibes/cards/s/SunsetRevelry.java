package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;


@CardRegistration(set = "MID", collectorNumber = "38")
@CardRegistration(set = "DBL", collectorNumber = "38")
@CardRegistration(set = "LTC", collectorNumber = "177")
public class SunsetRevelry extends Card {

    public SunsetRevelry() {
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(new ControllerLifeTotal()), new GainLifeEffect(4)));
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl()),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN).withAmount(2)));
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(new CardsInHand(CountScope.CONTROLLER)), new DrawCardEffect(1)));
    }
}
