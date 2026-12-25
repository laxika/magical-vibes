package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "MOM", collectorNumber = "41")
public class SurgeOfSalvation extends Card {

    public SurgeOfSalvation() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new GrantControllerKeywordEffect(Keyword.HEXPROOF)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.permanentsYouControl()));
        addSpellEffect(PreventDamageEffect.to(Subjects.creaturesYouControl())
                .from(new PermanentColorInPredicate(Set.of(CardColor.BLACK, CardColor.RED))));
    }
}
