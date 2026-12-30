package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "40K", collectorNumber = "135")
public class NeyamShaiMurad extends Card {

    public NeyamShaiMurad() {
        var permanentCard = new CardIsPermanentPredicate();
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new MayEffect(SequenceEffect.of(
                new PutCardsIntoHandEffect(Subjects.targetCard(permanentCard, GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)),
                new ConditionalEffect(HappenedThisWay.returned(), SequenceEffect.of(
                        ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(permanentCard),
                                        "a permanent card for the attacking player to put onto the battlefield")
                                .by(Subjects.playersThisWay(StepKind.RETURN)),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))))),
                "Have that player return the targeted card to their hand?"));
    }
}
