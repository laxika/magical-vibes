package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "92")
@CardRegistration(set = "5ED", collectorNumber = "115")
@CardRegistration(set = "CHR", collectorNumber = "24")
@CardRegistration(set = "LEG", collectorNumber = "70")
@CardRegistration(set = "ME3", collectorNumber = "46")
public class Recall extends Card {

    public Recall() {
        // Discard X cards, then return a card from your graveyard to your hand for each card
        // discarded this way.
        // The cards to return are chosen together, the ones just discarded among them, then returned at once.
        addSpellEffect(new DiscardEffect(new XValue(), Subjects.you()));
        addSpellEffect(new ChooseCardEffect(Subjects.cardsInYourGraveyard(null), "cards", false,
                new AmountThisWay(StepKind.DISCARD), false, List.of()));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));

        // Exile Recall.
        addSpellEffect(new ExileSpellEffect());
    }
}
