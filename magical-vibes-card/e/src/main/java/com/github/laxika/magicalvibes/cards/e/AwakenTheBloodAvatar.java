package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class AwakenTheBloodAvatar extends Card {

    public AwakenTheBloodAvatar() {
        addStaticEffect(new SacrificeCreaturesForCostReductionEffect(2));
        addSpellEffect(new SacrificePermanentsEffect(
                1, new PermanentIsCreaturePredicate(), Subjects.eachOpponent()));
        addSpellEffect(
                CreateTokenEffect.creature("Avatar", 3, 6, List.of(CardColor.BLACK, CardColor.RED), CardSubtype.AVATAR)
                        .withKeywords(Keyword.HASTE)
                        .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(),
                        DealDamageEffect.to(Subjects.eachOpponent(), 3)))));
    }
}
