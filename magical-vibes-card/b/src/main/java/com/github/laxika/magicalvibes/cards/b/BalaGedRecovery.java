package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "180")
@CardRegistration(set = "PIO", collectorNumber = "165")
public class BalaGedRecovery extends Card {

    public BalaGedRecovery() {
        setBackFaceCard(new BalaGedSanctuary());
        setModalDoubleFaced(true);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Bala Ged Recovery",
                        PutCardsIntoHandEffect.targetFromYourGraveyard(null)),
                new ChooseOneEffect.ChooseOneOption("Bala Ged Sanctuary", List.of())
        )));
    }

    @Override
    public String getBackFaceClassName() {
        return "BalaGedSanctuary";
    }
}
