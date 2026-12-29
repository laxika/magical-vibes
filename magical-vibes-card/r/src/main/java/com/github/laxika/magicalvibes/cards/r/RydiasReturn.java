package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "198")
public class RydiasReturn extends Card {

    public RydiasReturn() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Creatures you control get +3/+3 until end of turn",
                        BoostEffect.creaturesYouControl(3, 3)),
                new ChooseOneEffect.ChooseOneOption(
                        "Return up to two target permanent cards from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardIsPermanentPredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)))
        )));
    }
}
