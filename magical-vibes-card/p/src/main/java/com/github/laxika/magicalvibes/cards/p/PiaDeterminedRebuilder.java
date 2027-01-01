package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "250")
public class PiaDeterminedRebuilder extends Card {

    public PiaDeterminedRebuilder() {
        // When Pia enters, create a 1/1 colorless Thopter artifact creature token with flying.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withTypes(CardType.ARTIFACT)
                        .withKeywords(Keyword.FLYING));

        // {5}{R}: Target creature gets +X/+0 until end of turn, where X is the number of artifacts you control.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{R}",
                List.of(BoostEffect.target(
                        new PermanentCount(new PermanentIsArtifactPredicate(), CountScope.CONTROLLER),
                        new Fixed(0))),
                "{5}{R}: Target creature gets +X/+0 until end of turn, where X is the number of artifacts you control.",
                TargetFilters.creature()));
    }
}
