package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "145")
public class MysidianElder extends Card {

    public MysidianElder() {
        // When this creature enters, create a 0/1 black Wizard creature token with
        // "Whenever you cast a noncreature spell, this token deals 1 damage to each opponent."
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Wizard", 0, 1, CardColor.BLACK, CardSubtype.WIZARD)
                        .withAbilities(List.of(
                        new TriggeredAbility(Triggers.youCastSpell()
                                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                                DealDamageEffect.to(Subjects.eachOpponent(), 1)))));
    }
}
