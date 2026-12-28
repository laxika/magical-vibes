package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "70")
@CardRegistration(set = "NCC", collectorNumber = "170")
public class CrypticPursuit extends Card {

    public CrypticPursuit() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
        addTrigger(Triggers.youCastSpell()
                        .withFilter(instantOrSorcery)
                        .castFrom(Zone.HAND),
                PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
        addTrigger(Triggers.creatureDies(new PermanentIsFaceDownPredicate(), ObjectRelation.YOU_CONTROL),
                SequenceEffect.of(
                        ExileCardsEffect.cards(Subjects.triggeringCards(instantOrSorcery)),
                        AllowPlayCardsFromExileEffect.untilEndOfYourNextTurn(
                                Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast()));
    }
}
