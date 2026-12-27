package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "KHC", collectorNumber = "12")
public class BountyOfSkemfar extends Card {

    public BountyOfSkemfar() {
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(6)));
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.REVEAL, new CardTypePredicate(CardType.LAND)),
                        1, "a land card")
                .pickingInSearchWindow("You may reveal a land card from among them and put it onto the battlefield."));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).enteringTapped());
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.REVEAL, new CardSubtypePredicate(CardSubtype.ELF)),
                        1, "an Elf card")
                .pickingInSearchWindow("You may reveal a card with the Elf subtype from among them "
                        + "and put it into your "
                        + "hand."));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.REVEAL)));
    }
}
