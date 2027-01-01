package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "193")
public class TheUnbeatableSquirrelGirl extends Card {

    public TheUnbeatableSquirrelGirl() {
        CreateTokenEffect squirrel =
                CreateTokenEffect.creature("Squirrel", 1, 1, CardColor.GREEN, CardSubtype.SQUIRREL);
        addTrigger(Triggers.enters(ObjectRelation.THIS), squirrel);
        addTrigger(Triggers.attacks(), squirrel);

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}{G}{G}",
                List.of(CreateTokenEffect.creature("Squirrel", 1, 1, CardColor.GREEN, CardSubtype.SQUIRREL)
                        .withAmount(new PermanentCount(
                                new PermanentHasSubtypePredicate(CardSubtype.SQUIRREL), CountScope.CONTROLLER))),
                "{1}{G}{G}{G}: Create X 1/1 green Squirrel creature tokens, where X is the number of Squirrels you control."
        ));
    }
}
