package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "USG", collectorNumber = "138")
public class IllGottenGains extends Card {

    public IllGottenGains() {
        addSpellEffect(ExileSpellEffect.immediately());
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), 3,
                "cards to return to your hand").eachChooses(Subjects.eachPlayer()));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
