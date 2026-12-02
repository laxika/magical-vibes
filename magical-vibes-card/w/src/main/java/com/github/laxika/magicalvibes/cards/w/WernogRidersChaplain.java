package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "347")
@CardRegistration(set = "SLX", collectorNumber = "8")
public class WernogRidersChaplain extends Card {

    public WernogRidersChaplain() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), opponentsMayInvestigate());
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), opponentsMayInvestigate());
    }

    /**
     * Every opponent decides in APNAP order, then those who said yes investigate together (CR 101.4), the others lose
     * 1 life, and you investigate once plus once for each opponent who investigated.
     */
    private static CardEffect opponentsMayInvestigate() {
        return SequenceEffect.of(
                EachPlayerMayEffect.of(Subjects.eachOpponent(), "Investigate? If you don't, you lose 1 life.",
                        players -> CreateTokenEffect.ofClueToken(1).forController(players)),
                new LoseLifeEffect(1, Subjects.except(Subjects.eachOpponent(), Subjects.acceptedPlayers())),
                CreateTokenEffect.ofClueToken(new Sum(new Fixed(1), new PlayerCount(Subjects.acceptedPlayers()))));
    }
}
