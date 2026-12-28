package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;

@CardRegistration(set = "FIN", collectorNumber = "63")
@CardRegistration(set = "FIN", collectorNumber = "331")
public class MemoriesReturning extends Card {

    public MemoriesReturning() {
        CardSubject left = Subjects.theRest(StepKind.REVEAL);
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        // The choices after the first of the opponent's add up, so a card put on the bottom isn't one of those left.
        CardSubject justChosen = Subjects.except(chosen, Subjects.cardsThisWay(StepKind.PUT_INTO_LIBRARY));
        ChooseCardEffect one = ChooseCardEffect.announced(left, "one of them");
        ChooseCardEffect forYourHand = one.pickingInWholeList("Put one of these cards into your hand.",
                "Put one of these cards into your hand.");
        ChooseCardEffect forTheBottom = one.pickingInWholeList("Put one of these cards on the bottom of the library.",
                "Put one of these cards on the bottom of the library.");
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(5)));
        addSpellEffect(forYourHand);
        addSpellEffect(new PutCardsIntoHandEffect(chosen));
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(forTheBottom.by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(chosen));
        addSpellEffect(forYourHand.joiningEarlierChoice());
        addSpellEffect(new PutCardsIntoHandEffect(justChosen));
        addSpellEffect(forTheBottom.by(Subjects.except(Subjects.itsChooser(), Subjects.you()))
                .joiningEarlierChoice());
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(justChosen));
        addSpellEffect(new PutCardsIntoHandEffect(left));
        addCastingOption(new FlashbackCast("{7}{U}{U}"));
    }
}
