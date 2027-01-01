package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M19", collectorNumber = "217")
@CardRegistration(set = "FDN", collectorNumber = "241")
@CardRegistration(set = "2X2", collectorNumber = "226")
@CardRegistration(set = "PIP", collectorNumber = "218")
@CardRegistration(set = "PIP", collectorNumber = "746")
@CardRegistration(set = "ONC", collectorNumber = "118")
public class HeroicReinforcements extends Card {

    public HeroicReinforcements() {
        addSpellEffect(CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(2));
        addSpellEffect(BoostEffect.creaturesYouControl(1, 1));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl()));
    }
}
