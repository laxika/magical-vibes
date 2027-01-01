package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.AttachAurasToSourceEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOC", collectorNumber = "5")
@CardRegistration(set = "WOC", collectorNumber = "41")
public class LiberatedLivestock extends Card {

    public LiberatedLivestock() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), CreateTokenEffect.creature("Cat", 1, 1, CardColor.WHITE, CardSubtype.CAT)
                        .withKeywords(Keyword.LIFELINK)
                        .withSimultaneousTokens(List.of(
                                CreateTokenEffect.creature("Bird", 1, 1, CardColor.WHITE, CardSubtype.BIRD)
                        .withKeywords(Keyword.FLYING),
                                CreateTokenEffect.creature("Ox", 2, 4, CardColor.WHITE, CardSubtype.OX))),
                AttachAurasToSourceEffect.oneAuraFromHandOrGraveyardToEach(Subjects.createdThisResolution()));
    }
}
