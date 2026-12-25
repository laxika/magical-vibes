package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.NoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceManaDrainWithColorlessEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "JOU", collectorNumber = "152")
@CardRegistration(set = "SLD", collectorNumber = "73")
@CardRegistration(set = "PIO", collectorNumber = "312")
public class KruphixGodOfHorizons extends Card {

    public KruphixGodOfHorizons() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.devotionAtLeast(7, ManaColor.GREEN, ManaColor.BLUE)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addStaticEffect(new NoMaximumHandSizeEffect());
        addStaticEffect(new ReplaceManaDrainWithColorlessEffect());
    }
}
