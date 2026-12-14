package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LTC", collectorNumber = "53")
@CardRegistration(set = "LTC", collectorNumber = "136")
@CardRegistration(set = "LTC", collectorNumber = "457")
public class ErestorOfTheCouncil extends Card {

    public ErestorOfTheCouncil() {
        addTrigger(Triggers.playersFinishVoting(),
                CreateTokenEffect.ofTreasureToken(1)
                        .forController(Subjects.votedForAChoiceYouVotedFor(Subjects.eachOpponent())),
                new ScryEffect(new PlayerCount(Subjects.votedForAChoiceYouDidNotVoteFor(Subjects.eachOpponent()))),
                new DrawCardEffect());
    }
}
