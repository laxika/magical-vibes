package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOM", collectorNumber = "188")
@CardRegistration(set = "2X2", collectorNumber = "309")
public class NimDeathmantle extends Card {

    public NimDeathmantle() {
        // Equipped creature gets +2/+2
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        // Equipped creature has intimidate
        addStaticEffect(new GrantKeywordEffect(Keyword.INTIMIDATE, Subjects.attachedCreature()));
        // Equipped creature is a black Zombie (replaces existing colors and creature subtypes per CR 205.1a)
        addStaticEffect(new GrantColorEffect(CardColor.BLACK, Subjects.attachedCreature(), true));
        addStaticEffect(new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.attachedCreature(), true));

        // Whenever a nontoken creature is put into your graveyard from the battlefield,
        // you may pay {4}. If you do, return that card to the battlefield and attach
        // Nim Deathmantle to it.
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.ANY),
                UnlessPaysEffect.youMayPay("{4}", SequenceEffect.of(
                                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.source(),
                                        Subjects.returnedThisResolution())))
                        .withPrompt("Pay {4} to return this creature to the battlefield?"));

        // Equip {4}
        addActivatedAbility(new EquipActivatedAbility("{4}"));
    }
}
