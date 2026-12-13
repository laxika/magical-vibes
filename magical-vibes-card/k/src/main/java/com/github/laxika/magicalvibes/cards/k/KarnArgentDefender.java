package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreatureEnteringDontCauseTriggersEffect;

@CardRegistration(set = "FRA", collectorNumber = "279")
public class KarnArgentDefender extends Card {

    public KarnArgentDefender() {
        addStaticEffect(CreatureEnteringDontCauseTriggersEffect.artifactsOrCreaturesEntering());
    }
}
