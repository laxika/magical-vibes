package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SNC", collectorNumber = "80")
public class GirderGoons extends Card {

    public GirderGoons() {
        addCastingOption(AlternateHandCast.blitz("{3}{B}"));

        // Blitz (CR 702.152a): haste while the blitz cost was paid; the end-step sacrifice is
        // created as the spell resolves.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Rogue", 2, 2, CardColor.BLACK, CardSubtype.ROGUE).tapped());
    }
}
