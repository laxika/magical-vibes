package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "RTR", collectorNumber = "159")
@CardRegistration(set = "TSR", collectorNumber = "376")
@CardRegistration(set = "PIO", collectorNumber = "223")
@CardRegistration(set = "C15", collectorNumber = "216")
@CardRegistration(set = "C21", collectorNumber = "216")
@CardRegistration(set = "OTC", collectorNumber = "222")
public class EpicExperiment extends Card {

    public EpicExperiment() {
        addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), new XValue()));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                .ofSpellsMatching(CardPredicateUtils.instantOrSorcery())
                .eachWithManaValueAtMost(new XValue()));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
