package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseBasicLandTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;

@CardRegistration(set = "MIR", collectorNumber = "92")
public class Shimmer extends Card {

    public Shimmer() {
        addStaticEffect(new ChooseBasicLandTypeOnEnterEffect(CardSubtype.rulesLandTypes()));
        addStaticEffect(new GrantKeywordEffect(
                Keyword.PHASING, Subjects.allLands(), new PermanentHasSourceChosenSubtypePredicate()));
    }
}
