package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerAndPermanentsHexproofFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerSpellsCantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "M20", collectorNumber = "198")
@CardRegistration(set = "SLD", collectorNumber = "1024")
@CardRegistration(set = "SLD", collectorNumber = "2348")
@CardRegistration(set = "SOA", collectorNumber = "60")
@CardRegistration(set = "MB2", collectorNumber = "75")
public class VeilOfSummer extends Card {

    public VeilOfSummer() {
        Set<CardColor> colors = Set.of(CardColor.BLUE, CardColor.BLACK);
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.castSpellThisTurn(new CardAnyOfPredicate(List.of(
                        new CardColorPredicate(CardColor.BLUE),
                        new CardColorPredicate(CardColor.BLACK)
                )))),
                new DrawCardEffect()));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new ControllerSpellsCantBeCounteredEffect()));
        addSpellEffect(new GrantControllerAndPermanentsHexproofFromColorsEffect(colors));
    }
}
