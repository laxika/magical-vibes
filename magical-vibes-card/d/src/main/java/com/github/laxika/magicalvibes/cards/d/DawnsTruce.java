package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "BLB", collectorNumber = "9")
public class DawnsTruce extends Card {

    public DawnsTruce() {
        addStaticEffect(new GiftEffect());
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                new DrawCardEffect(1, Subjects.giftOpponent())));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new GrantControllerKeywordEffect(Keyword.HEXPROOF)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.permanentsYouControl()));
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.permanentsYouControl())));
    }
}
