package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "AKH", collectorNumber = "156")
public class BenefactionOfRhonas extends Card {

    public BenefactionOfRhonas() {
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(5)));
        addSpellEffect(ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.REVEAL),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.ENCHANTMENT), "an enchantment card"))
                .offeringEachOnce()
                .pickingInSearchWindow("You may reveal a creature card from among them and put it into your hand.",
                        "You may reveal an enchantment card from among them and put it into your hand."));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.REVEAL)));
    }
}
