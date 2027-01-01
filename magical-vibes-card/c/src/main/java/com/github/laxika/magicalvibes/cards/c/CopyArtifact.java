package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;


@CardRegistration(set = "SUM", collectorNumber = "53")
@CardRegistration(set = "3ED", collectorNumber = "53")
@CardRegistration(set = "ME4", collectorNumber = "44")
@CardRegistration(set = "2ED", collectorNumber = "54")
@CardRegistration(set = "LEA", collectorNumber = "53")
@CardRegistration(set = "LEB", collectorNumber = "54")
public class CopyArtifact extends Card {

    public CopyArtifact() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsArtifactPredicate(), "artifact")
                .except(CopyExceptions.stillA(CardType.ENCHANTMENT)));
    }
}
