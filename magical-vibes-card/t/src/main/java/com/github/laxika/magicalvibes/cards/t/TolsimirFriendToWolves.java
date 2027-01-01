package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "224")
public class TolsimirFriendToWolves extends Card {

    public TolsimirFriendToWolves() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Voja, Friend to Elves", 3, 3, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.WOLF)
                        .legendary());

        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.enters(
                                new PermanentHasSubtypePredicate(CardSubtype.WOLF),
                                ObjectRelation.YOU_CONTROL),
                        SequenceEffect.of(new GainLifeEffect(3), FightEffect.fightsTarget(Subjects.triggeringOrSource())));
    }
}
