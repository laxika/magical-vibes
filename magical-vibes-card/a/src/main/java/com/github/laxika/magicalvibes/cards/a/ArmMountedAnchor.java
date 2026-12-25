package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCC", collectorNumber = "67")
@CardRegistration(set = "LCC", collectorNumber = "99")
public class ArmMountedAnchor extends Card {

    public ArmMountedAnchor() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.attachedCreature()));
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(), new DrawCardEffect(2),
                UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(new CardSubtypePredicate(CardSubtype.PIRATE), "Pirate"),
                new DiscardEffect(2, Subjects.you())));
        addActivatedAbility(new EquipActivatedAbility("{2}", new ReduceActivationCostEffect(
                new FixedIfCondition(Conditions.cardsInHandAtMost(1), 2, 0))));
    }
}
