package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSC", collectorNumber = "92")
@CardRegistration(set = "MSC", collectorNumber = "413")
public class RedGhostIntangibleGenius extends Card {

    public RedGhostIntangibleGenius() {
        // Ward {2}.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));
        addStaticEffect(new CantBeBlockedEffect());
        addTrigger(Triggers.youDrawSecondCardEachTurn(),
                CreateTokenEffect.creature("Ape", 3, 3, CardColor.RED, CardSubtype.APE, CardSubtype.VILLAIN)
                        .withKeywords(Keyword.HASTE));
    }
}
