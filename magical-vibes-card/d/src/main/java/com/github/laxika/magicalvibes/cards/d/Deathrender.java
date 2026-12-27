package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LRW", collectorNumber = "255")
@CardRegistration(set = "SLD", collectorNumber = "1573")
public class Deathrender extends Card {

    public Deathrender() {
        // Equipped creature gets +2/+2
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));

        // Whenever equipped creature dies, you may put a creature card from your hand onto the
        // battlefield and attach this Equipment to it. The card choice is declinable ("you may").
        addTrigger(Triggers.creatureDies(ObjectRelation.EQUIPPED), 
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                new ConditionalEffect(HappenedThisWay.returned(),
                        new AttachSourceEquipmentToTargetCreatureEffect(
                                Subjects.source(), Subjects.returnedThisResolution())));

        // Equip {2}
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
