package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DGM", collectorNumber = "63")
@CardRegistration(set = "GK1", collectorNumber = "58")
@CardRegistration(set = "DSC", collectorNumber = "215")
@CardRegistration(set = "M3C", collectorNumber = "258")
@CardRegistration(set = "C20", collectorNumber = "207")
public class DeadbridgeChant extends Card {

    public DeadbridgeChant() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MillEffect(10, Subjects.you()));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card in your graveyard"),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE, new CardTypePredicate(CardType.CREATURE))),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE,
                                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))));
    }
}
