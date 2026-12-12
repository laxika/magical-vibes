package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "121")
public class AeridKonstrari extends Card {

    public AeridKonstrari() {
        // When this creature enters or dies, create a Heartwood token.
        addTrigger(List.of(Triggers.enters(ObjectRelation.THIS), Triggers.dies(ObjectRelation.THIS)),
                CreateTokenEffect.ofHeartwoodToken(1));

        // {6}: Create a Heartwood token. Then this creature gets +X/+0 until end of turn,
        // where X is the number of artifacts you control.
        addActivatedAbility(new ActivatedAbility(false, "{6}",
                List.of(CreateTokenEffect.ofHeartwoodToken(1),
                        BoostEffect.self(new PermanentCount(new PermanentIsArtifactPredicate(), CountScope.CONTROLLER),
                                new Fixed(0))),
                "{6}: Create a Heartwood token. Then Aerid Konstrari gets +X/+0 until end of turn, "
                        + "where X is the number of artifacts you control."));
    }
}
