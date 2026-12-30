package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "2183")
public class CaptainNghathrod extends Card {

    public CaptainNghathrod() {
        // Horrors you control have menace.
        addStaticEffect(new GrantKeywordEffect(
                Keyword.MENACE, Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.HORROR)));

        // Whenever a Horror you control deals combat damage to a player, that player mills that many cards.
        addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.HORROR)),
                new MillEffect(new EventValue(), Subjects.targetPlayer()));

        // At the beginning of your end step, choose target artifact or creature card in an opponent's graveyard
        // that was put there from their library this turn. Put it onto the battlefield under your control.
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(new CardAllOfPredicate(List.of(
                        new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.ARTIFACT),
                                new CardTypePredicate(CardType.CREATURE))),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_LIBRARY)))));
    }
}
