package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "CMD", collectorNumber = "111")
@CardRegistration(set = "CMM", collectorNumber = "206")
@CardRegistration(set = "CMM", collectorNumber = "529")
@CardRegistration(set = "CMA", collectorNumber = "77")
public class AvatarOfSlaughter extends Card {

    public AvatarOfSlaughter() {
        addStaticEffect(new GrantKeywordEffect(
                Keyword.DOUBLE_STRIKE, Subjects.allCreatures()));
        addStaticEffect(new MustAttackEffect(Subjects.allCreatures()));
    }
}
