package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "AFC", collectorNumber = "48")
public class HurlThroughHell extends Card {

    public HurlThroughHell() {
        target(TargetFilters.creature()).addSpellEffect(new ExileTargetPermanentEffect());
        addSpellEffect(AllowPlayCardsFromExileEffect.untilEndOfYourNextTurn(Subjects.cardsThisWay(StepKind.EXILE))
                .mayOnlyCast()
                .withManaAsThoughAnyColor());
    }
}
