package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FDN", collectorNumber = "7")
@CardRegistration(set = "FDN", collectorNumber = "296")
@CardRegistration(set = "FDN", collectorNumber = "365")
@CardRegistration(set = "FDN", collectorNumber = "444")
public class CrystalBarricade extends Card {

    public CrystalBarricade() {
        // "You have hexproof."
        addStaticEffect(new GrantControllerKeywordEffect(Keyword.HEXPROOF));

        // "Prevent all noncombat damage that would be dealt to other creatures you control."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.otherCreaturesYouControl()).noncombatOnly());
    }
}
