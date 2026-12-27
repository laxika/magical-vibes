package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ALA", collectorNumber = "132")
public class GiftOfTheGargantuan extends Card {

    public GiftOfTheGargantuan() {
        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()));
        addSpellEffect(ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.LOOK),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"))
                .offeringEachOnce()
                .pickingInSearchWindow("You may reveal a creature card from among them and put it into your hand.",
                        "You may reveal a land card from among them and put it into your hand."));
        addSpellEffect(new RevealCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.theRest(StepKind.LOOK)));
    }
}
