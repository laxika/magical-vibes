package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ROE", collectorNumber = "169")
@CardRegistration(set = "2XM", collectorNumber = "149")
@CardRegistration(set = "C14", collectorNumber = "183")
@CardRegistration(set = "CM2", collectorNumber = "124")
public class TuktukTheExplorer extends Card {

    public TuktukTheExplorer() {
        // When Tuktuk the Explorer dies, create Tuktuk the Returned, a legendary 5/5
        // colorless Goblin Golem artifact creature token.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Tuktuk the Returned", 5, 5, CardSubtype.GOBLIN, CardSubtype.GOLEM)
                        .withTypes(CardType.ARTIFACT).legendary());
    }
}
