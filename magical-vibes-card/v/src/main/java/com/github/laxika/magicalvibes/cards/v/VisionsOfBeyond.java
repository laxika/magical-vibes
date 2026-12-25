package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "M12", collectorNumber = "80")
@CardRegistration(set = "SLD", collectorNumber = "1670")
@CardRegistration(set = "UMA", collectorNumber = "81")
@CardRegistration(set = "TLE", collectorNumber = "21")
public class VisionsOfBeyond extends Card {

    public VisionsOfBeyond() {
        Condition twentyCards = Conditions.anyPlayer(Conditions.cardsInGraveyardAtLeast(20));
        addSpellEffect(new ConditionalEffect(twentyCards, new DrawCardEffect(3)));
        addSpellEffect(new ConditionalEffect(new NotCondition(twentyCards), new DrawCardEffect(1)));
    }
}
