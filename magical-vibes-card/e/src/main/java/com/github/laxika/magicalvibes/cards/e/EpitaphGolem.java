package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "262")
@CardRegistration(set = "M21", collectorNumber = "230")
@CardRegistration(set = "SOI", collectorNumber = "254")
@CardRegistration(set = "SIR", collectorNumber = "249")
public class EpitaphGolem extends Card {

    public EpitaphGolem() {
        // {2}: Put target card from your graveyard on the bottom of your library.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(PutCardsIntoLibraryEffect.onBottom(Subjects.targetCard(
                        null,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{2}: Put target card from your graveyard on the bottom of your library."
        ));
    }
}
