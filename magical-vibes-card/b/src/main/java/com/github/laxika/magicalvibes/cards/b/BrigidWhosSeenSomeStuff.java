package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.SharePrintedKeywordsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "MB2", collectorNumber = "274")
@CardRegistration(set = "MB2", collectorNumber = "510")
public class BrigidWhosSeenSomeStuff extends Card {

    public BrigidWhosSeenSomeStuff() {
        addStaticEffect(new SharePrintedKeywordsEffect(
                Subjects.creaturesYouControl(), new PermanentHasSubtypePredicate(CardSubtype.KITHKIN)));
    }
}
