package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "117")
@CardRegistration(set = "MSC", collectorNumber = "458")
public class VibraniumMiningMech extends Card {

    private static final CreateTokenEffect VIBRANIUM_TOKEN =
            CreateTokenEffect.artifact("Vibranium", CardSubtype.VIBRANIUM).withKeywords(Keyword.INDESTRUCTIBLE)
                    .withActivatedAbilities(List.of(new ActivatedAbility(
                    true,
                    null,
                    List.of(new AwardRestrictedManaEffect(
                            ManaColor.COLORLESS, 1, new ManaRestriction.Powerstone())),
                    "{T}: Add {C}. This mana can't be spent to cast a nonartifact spell."
            )))
                    .tapped();

    public VibraniumMiningMech() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), VIBRANIUM_TOKEN);
        addTrigger(Triggers.attacks(), VIBRANIUM_TOKEN);

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(BoostEffect.self(1, 0)),
                "{2}: This Vehicle gets +1/+0 until end of turn."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(2), AnimatePermanentsEffect.crew()),
                "Crew 2"
        ));
    }
}
