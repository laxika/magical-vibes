package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.m.MoonlitAmbusher;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "VOW", collectorNumber = "212")
@CardRegistration(set = "DBL", collectorNumber = "479")
public class OakshadeStalker extends Card {

    public OakshadeStalker() {
        setBackFaceCard(new MoonlitAmbusher());
        addCastingOption(new FlashSurchargeCast(2));
    }

    @java.lang.Override
    public String getBackFaceClassName() {
        return "MoonlitAmbusher";
    }
}
