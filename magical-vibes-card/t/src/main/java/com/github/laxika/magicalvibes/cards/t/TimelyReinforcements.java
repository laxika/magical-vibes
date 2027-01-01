package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;


@CardRegistration(set = "M12", collectorNumber = "40")
@CardRegistration(set = "HA3", collectorNumber = "5")
public class TimelyReinforcements extends Card {

    public TimelyReinforcements() {
        // If you have less life than an opponent, you gain 6 life.
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(new ControllerLifeTotal()), new GainLifeEffect(6)));
        // If you control fewer creatures than an opponent, create three 1/1 white Soldier creature tokens.
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl()),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(3)));
    }
}
