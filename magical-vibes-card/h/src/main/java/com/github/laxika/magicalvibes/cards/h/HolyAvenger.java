package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFC", collectorNumber = "6")
@CardRegistration(set = "AFC", collectorNumber = "275")
public class HolyAvenger extends Card {

    public HolyAvenger() {
        addStaticEffect(new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.attachedCreature()));
        addTrigger(Triggers.equippedCreatureDealsCombatDamage(),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(
                                new CardCouldEnchantPredicate(Subjects.triggering()), "an Aura card",
                                put -> put.attachedTo(Subjects.triggering())),
                        "Put an Aura card from your hand onto the battlefield attached to the equipped creature?"));
        addActivatedAbility(new EquipActivatedAbility("{2}{W}"));
    }
}
