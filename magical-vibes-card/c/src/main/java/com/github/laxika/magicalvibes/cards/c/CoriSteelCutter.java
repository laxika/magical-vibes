package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDM", collectorNumber = "103")
public class CoriSteelCutter extends Card {

    public CoriSteelCutter() {
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()));
        addStaticEffect(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.attachedCreature()));
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.attachedCreature()));

        CreateTokenEffect monkToken = CreateTokenEffect.creature("Monk", 1, 1, CardColor.WHITE, CardSubtype.MONK)
                .withKeywords(Keyword.PROWESS);

        addTrigger(Triggers.youCastSpell().nthThisTurn(2),
                monkToken,
                new MayEffect(
                        AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source()),
                        "Attach Cori-Steel Cutter to the Monk token?"));
        addActivatedAbility(new EquipActivatedAbility("{1}{R}"));
    }
}
