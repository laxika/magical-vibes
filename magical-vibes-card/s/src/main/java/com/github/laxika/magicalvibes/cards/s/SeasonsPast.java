package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryEffect;

@CardRegistration(set = "SOI", collectorNumber = "226")
@CardRegistration(set = "SIR", collectorNumber = "212")
@CardRegistration(set = "LTC", collectorNumber = "529")
public class SeasonsPast extends Card {

    public SeasonsPast() {
        addSpellEffect(PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.upTo(
                        Subjects.cardsInYourGraveyard(null), Integer.MAX_VALUE,
                        "cards with different mana values from your graveyard to return to your hand")
                .withDifferentManaValues()));
        addSpellEffect(new PutSelfOnBottomOfOwnersLibraryEffect());
    }
}
