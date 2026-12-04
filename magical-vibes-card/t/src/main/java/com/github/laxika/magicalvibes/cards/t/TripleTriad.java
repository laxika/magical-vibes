package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "166")
@CardRegistration(set = "FIN", collectorNumber = "340")
public class TripleTriad extends Card {

    public TripleTriad() {
        // At the beginning of your upkeep, each player exiles the top card of their library. Until end of turn, you may
        // play the card you own exiled this way and each other card exiled this way with lesser mana value than it
        // without paying their mana costs.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                ExileTopCardOfOwnLibraryEffect.of(Subjects.eachPlayer()),
                AllowPlayCardsFromExileEffect.thisTurn(
                        Subjects.ownedBy(Subjects.cardsThisWay(StepKind.EXILE), Subjects.you()))
                        .withoutPayingManaCost(),
                AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE,
                                new CardManaValueAtMostAmountPredicate(
                                        new Sum(AmountThisWay.manaValueExiledByYou(), new Fixed(-1)))))
                        .withoutPayingManaCost()));
    }
}
