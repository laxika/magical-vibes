package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.PlayersMeeting;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "35")
public class GreatUncleanOne extends Card {

    public GreatUncleanOne() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new LoseLifeEffect(2, Subjects.eachOpponent()),
                CreateTokenEffect.creature("Plaguebearer of Nurgle", 1, 3, CardColor.BLACK, CardSubtype.DEMON)
                        .withAmount(new PlayersMeeting(Conditions.anOpponentHasLess(new ControllerLifeTotal())))));
    }
}
