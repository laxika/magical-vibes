package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeChosenCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "96")
public class MistformShrieker extends Card {

    public MistformShrieker() {
        addMorph("{3}{U}{U}");
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(ChooseSubtypeAtResolutionEffect.creatureType(),
                        new BecomeChosenCreatureTypeEffect(Subjects.source())),
                "{1}: This creature becomes the creature type of your choice until end of turn."
        ));
    }
}
