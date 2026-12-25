package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DKA", collectorNumber = "58")
@CardRegistration(set = "INR", collectorNumber = "103")
public class DeadlyAllure extends Card {

    public DeadlyAllure() {
        addSpellEffect(new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.target()));
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedIfAbleEffect(), Subjects.target()));
        addCastingOption(new FlashbackCast("{G}"));
    }
}
