package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PlayersMeeting;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "VOC", collectorNumber = "7")
@CardRegistration(set = "VOC", collectorNumber = "45")
public class PriestOfTheBlessedGraf extends Card {

    public PriestOfTheBlessedGraf() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new CreateTokenEffect(
                        new PlayersMeeting(Conditions.anOpponentHasMore(PermanentCount.landsYouControl())), "Spirit", 1, 1,
                        CardColor.WHITE, List.of(CardSubtype.SPIRIT), Set.of(), Set.of()));
    }
}
