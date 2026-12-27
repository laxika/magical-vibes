package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "USG", collectorNumber = "190")
@CardRegistration(set = "V09", collectorNumber = "5")
@CardRegistration(set = "VMA", collectorNumber = "167")
@CardRegistration(set = "SLD", collectorNumber = "20")
@CardRegistration(set = "SLD", collectorNumber = "920")
@CardRegistration(set = "SLD", collectorNumber = "1311")
@CardRegistration(set = "MB2", collectorNumber = "192")
@CardRegistration(set = "SLD", collectorNumber = "2425")
public class GoblinLackey extends Card {

    public GoblinLackey() {
        addTrigger(Triggers.dealsDamageToPlayer(), new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHand(
                        new CardAllOfPredicate(List.of(
                                new CardIsPermanentPredicate(),
                                new CardSubtypePredicate(CardSubtype.GOBLIN))),
                        "a Goblin permanent card"),
                "Put a Goblin permanent card from your hand onto the battlefield?"));
    }
}
