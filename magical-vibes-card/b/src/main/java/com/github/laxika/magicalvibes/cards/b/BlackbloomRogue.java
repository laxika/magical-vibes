package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "91")
@CardRegistration(set = "PIO", collectorNumber = "85")
public class BlackbloomRogue extends Card {

    public BlackbloomRogue() {
        setBackFaceCard(new BlackbloomBog());
        setModalDoubleFaced(true);

        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8)),
                new StaticBoostEffect(3, 0, Subjects.source())));
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Blackbloom Rogue", List.of()),
                new ChooseOneEffect.ChooseOneOption("Blackbloom Bog", List.of())
        )));
    }

    @Override
    public String getBackFaceClassName() {
        return "BlackbloomBog";
    }
}
