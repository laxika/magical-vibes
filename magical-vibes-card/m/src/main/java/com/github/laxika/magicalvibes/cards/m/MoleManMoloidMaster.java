package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "177")
public class MoleManMoloidMaster extends Card {

    public MoleManMoloidMaster() {
        addStaticEffect(new PlayLandsFromGraveyardEffect());

        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.creature("Moloid", 1, 1, CardColor.GREEN, CardSubtype.MINION)
                        .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(),
                        new MayEffect(new MillEffect(1, Subjects.you()), "Mill a card?")))));
    }
}
