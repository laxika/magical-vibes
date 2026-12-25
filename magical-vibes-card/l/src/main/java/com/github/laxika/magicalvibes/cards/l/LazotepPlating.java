package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "WAR", collectorNumber = "59")
@CardRegistration(set = "SCD", collectorNumber = "57")
public class LazotepPlating extends Card {

    public LazotepPlating() {
        addSpellEffect(new AmassGoblinsEffect(1, CardSubtype.ZOMBIE));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new GrantControllerKeywordEffect(Keyword.HEXPROOF)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.permanentsYouControl()));
    }
}
