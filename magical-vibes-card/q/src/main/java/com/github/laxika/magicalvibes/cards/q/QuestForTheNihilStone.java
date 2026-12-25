package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "64")
public class QuestForTheNihilStone extends Card {

    public QuestForTheNihilStone() {
        addTrigger(Triggers.opponentDiscardsCard(),
                new MayEffect(PutCountersEffect.onSelf(CounterType.QUEST),
                        "Put a quest counter on Quest for the Nihil Stone?"));
        addTrigger(Triggers.upkeep(ActivePlayer.OPPONENT),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AllOf(List.of(
                                Conditions.activePlayer(Conditions.noCardsInHand()),
                                new SourceCounterThreshold(2, CounterType.QUEST)))),
                new MayEffect(new LoseLifeEffect(5, Subjects.targetPlayer()), "Have that player lose 5 life?"));
    }
}
