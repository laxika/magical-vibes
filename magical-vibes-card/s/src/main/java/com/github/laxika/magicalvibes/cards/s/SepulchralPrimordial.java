package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GTC", collectorNumber = "75")
@CardRegistration(set = "FIC", collectorNumber = "284")
@CardRegistration(set = "SCD", collectorNumber = "106")
@CardRegistration(set = "ZNC", collectorNumber = "54")
public class SepulchralPrimordial extends Card {

    public SepulchralPrimordial() {
        // Intimidate is auto-loaded from Scryfall.
        // When this creature enters, for each opponent, you may put up to one target creature card
        // from that player's graveyard onto the battlefield under your control. With a single
        // opponent this is one up-to-one choice among that opponent's creature cards, made as the
        // trigger goes on the stack (declining leaves the trigger with no target); "you may" is asked
        // on resolution.
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                        creatureCard, GraveyardSearchScope.OPPONENT_GRAVEYARD)).underControlOf(Subjects.you()),
                "Put the target creature card onto the battlefield under your control?"));
    }
}
