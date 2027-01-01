package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "38")
public class WhiteSunsTwilight extends Card {

    public WhiteSunsTwilight() {
        addSpellEffect(new GainLifeEffect(new XValue()));
        addSpellEffect(CreateTokenEffect.colorlessCreature("Mite", 1, 1, CardSubtype.PHYREXIAN, CardSubtype.MITE)
                .withAmount(new XValue()).withTypes(CardType.ARTIFACT).withKeywords(Keyword.TOXIC)
                .withAbilities(List.of(StaticAbility.of(SequenceEffect.of(new CantBlockEffect(), new ToxicEffect(1))))));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(5),
                DestroyTargetPermanentEffect.sparingPermanentsCreatedThisResolution(new PermanentIsCreaturePredicate())));
    }
}
