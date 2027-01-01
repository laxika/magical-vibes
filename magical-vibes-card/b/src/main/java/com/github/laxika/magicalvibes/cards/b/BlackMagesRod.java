package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.LivingWeaponEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FIN", collectorNumber = "90")
public class BlackMagesRod extends Card {

    public BlackMagesRod() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new LivingWeaponEffect(CreateTokenEffect.colorlessCreature("Hero", 1, 1, CardSubtype.HERO)));

        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));
        addStaticEffect(new GrantTriggeredAbilityEffect(
                        new TriggeredAbility(Triggers.youCastSpell()
                                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                                DealDamageEffect.to(Subjects.eachOpponent(), 1)),
                        Subjects.attachedCreature()));
        addStaticEffect(new GrantSubtypeEffect(CardSubtype.WIZARD, Subjects.attachedCreature()));

        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
