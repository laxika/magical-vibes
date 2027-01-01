package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "245")
@CardRegistration(set = "CMM", collectorNumber = "546")
@CardRegistration(set = "TDC", collectorNumber = "225")
@CardRegistration(set = "OTC", collectorNumber = "176")
@CardRegistration(set = "C18", collectorNumber = "24")
public class NestingDragon extends Card {

    public NestingDragon() {
        // Landfall — Whenever a land you control enters, create a 0/2 red Dragon Egg creature
        // token with defender. When that token dies, create a 2/2 red Dragon creature token with
        // flying and firebreathing.
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.creature("Dragon Egg", 0, 2, CardColor.RED, CardSubtype.DRAGON, CardSubtype.EGG)
                        .withKeywords(Keyword.DEFENDER)
                        .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), dragonToken()))));
    }

    private static CreateTokenEffect dragonToken() {
        return CreateTokenEffect.creature("Dragon", 2, 2, CardColor.RED, CardSubtype.DRAGON)
                .withKeywords(Keyword.FLYING)
                .withActivatedAbilities(List.of(new ActivatedAbility(false, "{R}", List.of(BoostEffect.self(1, 0)),
                        "{R}: This token gets +1/+0 until end of turn.")));
    }
}
