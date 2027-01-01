package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "122")
@CardRegistration(set = "DDP", collectorNumber = "55")
@CardRegistration(set = "SOC", collectorNumber = "223")
@CardRegistration(set = "C17", collectorNumber = "120")
public class PawnOfUlamog extends Card {

    private static final CreateTokenEffect SPAWN_TOKEN =
            CreateTokenEffect.colorlessCreature("Eldrazi Spawn", 0, 1, CardSubtype.ELDRAZI, CardSubtype.SPAWN)
                    .withActivatedAbilities(List.of(new ActivatedAbility(
                    false,
                    null,
                    List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS)),
                    "Sacrifice this token: Add {C}."
            )));

    public PawnOfUlamog() {
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                new MayEffect(SPAWN_TOKEN, "Create an Eldrazi Spawn token?"));
    }
}
