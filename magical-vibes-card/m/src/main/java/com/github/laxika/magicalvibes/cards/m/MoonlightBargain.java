package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "RAV", collectorNumber = "95")
@CardRegistration(set = "C18", collectorNumber = "114")
public class MoonlightBargain extends Card {

    public MoonlightBargain() {
        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(5, Subjects.you()));
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 5, "the cards to pay for")
                .pickingInWholeList("You may pay 2 life for one of these cards. It goes into your hand, the rest into "
                                + "your graveyard.",
                        "You may pay 2 life for each of up to {max} of these cards. Those go into your hand, the rest "
                                + "into your graveyard.")
                .payingLifeForEach(2));
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.LOOK)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
