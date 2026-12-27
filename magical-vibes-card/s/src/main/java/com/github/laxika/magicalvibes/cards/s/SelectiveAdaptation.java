package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;

import java.util.List;

@CardRegistration(set = "C20", collectorNumber = "65")
public class SelectiveAdaptation extends Card {

    private static final List<Keyword> KEYWORDS = List.of(Keyword.FLYING, Keyword.FIRST_STRIKE, Keyword.DOUBLE_STRIKE,
            Keyword.DEATHTOUCH, Keyword.HASTE, Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE, Keyword.LIFELINK,
            Keyword.MENACE, Keyword.REACH, Keyword.TRAMPLE, Keyword.VIGILANCE);

    public SelectiveAdaptation() {
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(7)));
        addSpellEffect(new ChooseCardEffect(Subjects.cardsThisWay(StepKind.REVEAL), "a card for each",
                        true, new Fixed(1), false,
                KEYWORDS.stream().map(keyword -> new ChooseCardEffect.Each(new CardKeywordPredicate(keyword),
                        "a card with " + nameOf(keyword))).toList())
                .offeringEachOnce()
                .pickingInSearchWindow(KEYWORDS.stream()
                        .map(keyword -> "Choose a card with " + nameOf(keyword) + " from among them.")
                        .toArray(String[]::new)));
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.REVEAL)));
        addSpellEffect(ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.CHOOSE), "one of the chosen cards")
                .pickingInSearchWindow("Choose one of the selected cards to put onto the battlefield; put the rest into "
                        + "your hand."));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.theRest(StepKind.REVEAL)));
    }

    private static String nameOf(Keyword keyword) {
        return keyword.name().toLowerCase().replace('_', ' ');
    }
}
