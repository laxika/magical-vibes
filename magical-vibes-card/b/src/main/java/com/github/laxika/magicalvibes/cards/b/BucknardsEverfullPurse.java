package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerSeatedInDirectionPredicate;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerDirection;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "57")
public class BucknardsEverfullPurse extends Card {

    public BucknardsEverfullPurse() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new RollDiceEffect(4),
                        CreateTokenEffect.ofTreasureToken(new XValue()),
                        GainControlOfTargetEffect.of(Subjects.source(), Duration.PERMANENT).gainedBy(
                                Subjects.matching(Subjects.eachPlayer(),
                                        new PlayerSeatedInDirectionPredicate(PlayerDirection.RIGHT)))),
                "{1}, {T}: Roll a d4 and create a number of Treasure tokens equal to the result. "
                        + "The player to your right gains control of this artifact."));
    }
}
