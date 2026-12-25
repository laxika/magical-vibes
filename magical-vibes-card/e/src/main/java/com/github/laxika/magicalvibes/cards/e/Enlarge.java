package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M14", collectorNumber = "170")
@CardRegistration(set = "IMA", collectorNumber = "162")
@CardRegistration(set = "2XM", collectorNumber = "166")
public class Enlarge extends Card {

    public Enlarge() {
        addSpellEffect(BoostEffect.target(7, 7));
        addSpellEffect(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target()));
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedIfAbleEffect(), Subjects.target()));
    }
}
