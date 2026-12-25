package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerExtraTurnEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

@CardRegistration(set = "JUD", collectorNumber = "130")
@CardRegistration(set = "MB2", collectorNumber = "73")
public class Seedtime extends Card {

    public Seedtime() {
        setCastCondition(new ControllerTurn());
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.castSpellThisTurn(new CardColorPredicate(CardColor.BLUE))),
                new ControllerExtraTurnEffect(1)));
    }
}
