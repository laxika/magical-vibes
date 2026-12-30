package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "134")
@CardRegistration(set = "IMA", collectorNumber = "120")
@CardRegistration(set = "C13", collectorNumber = "103")
@CardRegistration(set = "C15", collectorNumber = "145")
@CardRegistration(set = "C21", collectorNumber = "162")
@CardRegistration(set = "C20", collectorNumber = "147")
public class CharmbreakerDevils extends Card {

    public CharmbreakerDevils() {
        // At the beginning of your upkeep, return an instant or sorcery card at random
        // from your graveyard to your hand.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCardsIntoHandEffect.chosenFromYourGraveyard(
                ChooseCardEffect.atRandom(
                        Subjects.cardsInYourGraveyard(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY)))),
                        "instant or sorcery cards in your graveyard")));

        // Whenever you cast an instant or sorcery spell, Charmbreaker Devils gets +4/+0
        // until end of turn.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY)
                        ))),
                BoostEffect.self(4, 0));
    }
}
