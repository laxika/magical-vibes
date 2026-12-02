package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneForTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "310")
@CardRegistration(set = "ME3", collectorNumber = "214")
@CardRegistration(set = "LTC", collectorNumber = "519")
public class Urborg extends Card {

    public Urborg() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLACK));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(ChooseOneForTargetPermanentEffect.creature(List.of(
                        new ChooseOneEffect.ChooseOneOption("It loses first strike",
                                new RemoveKeywordEffect(Keyword.FIRST_STRIKE, Subjects.target())),
                        new ChooseOneEffect.ChooseOneOption("It loses swampwalk",
                                new RemoveKeywordEffect(Keyword.SWAMPWALK, Subjects.target()))))),
                "{T}: Target creature loses first strike or swampwalk until end of turn."
        ));
    }
}
