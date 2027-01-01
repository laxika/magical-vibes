package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "157")
@CardRegistration(set = "DDU", collectorNumber = "47")
@CardRegistration(set = "PIO", collectorNumber = "151")
@CardRegistration(set = "MOC", collectorNumber = "288")
@CardRegistration(set = "DRC", collectorNumber = "105")
public class PiaAndKiranNalaar extends Card {

    public PiaAndKiranNalaar() {
        // When this creature enters, create two 1/1 colorless Thopter artifact creature tokens with flying.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withAmount(2)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING));

        // {2}{R}, Sacrifice an artifact: Pia and Kiran Nalaar deals 2 damage to any target.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{R}",
                List.of(new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "an artifact", false),
                        DealDamageEffect.toAnyTarget(2)),
                "{2}{R}, Sacrifice an artifact: Pia and Kiran Nalaar deals 2 damage to any target."
        ));
    }
}
