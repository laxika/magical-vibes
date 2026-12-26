package com.github.laxika.magicalvibes.cards.b;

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
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BLB", collectorNumber = "2")
public class BezaTheBoundingSpring extends Card {

    public BezaTheBoundingSpring() {
        // Beza's comparisons are resolution-time conditions, not intervening-if ETB gates.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.landsYouControl()),
                CreateTokenEffect.ofTreasureToken(1)),
                new ConditionalEffect(
                Conditions.anOpponentHasMore(new ControllerLifeTotal()), new GainLifeEffect(4)),
                new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl()),
                new CreateTokenEffect(2, "Fish", 1, 1, CardColor.BLUE,
                        List.of(CardSubtype.FISH), Set.of(), Set.of())),
                new ConditionalEffect(
                Conditions.anOpponentHasMore(new CardsInHand(CountScope.CONTROLLER)), new DrawCardEffect(1)));
    }
}
