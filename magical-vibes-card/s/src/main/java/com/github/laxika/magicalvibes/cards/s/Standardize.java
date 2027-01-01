package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeChosenCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONS", collectorNumber = "116")
public class Standardize extends Card {

    public Standardize() {
        addSpellEffect(ChooseSubtypeAtResolutionEffect.creatureTypeOtherThan(CardSubtype.WALL));
        addSpellEffect(new BecomeChosenCreatureTypeEffect(Subjects.allCreatures()));
    }
}
