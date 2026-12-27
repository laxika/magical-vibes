package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MRD", collectorNumber = "134")
@CardRegistration(set = "MMA", collectorNumber = "170")
@CardRegistration(set = "SLD", collectorNumber = "2250")
@CardRegistration(set = "HA7", collectorNumber = "15")
@CardRegistration(set = "CMM", collectorNumber = "327")
@CardRegistration(set = "CMM", collectorNumber = "574")
@CardRegistration(set = "CMM", collectorNumber = "652")
public class ToothAndNail extends Card {

    public ToothAndNail() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        addCastingCost(EscalateCost.entwine("{2}"));
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Search your library for up to two creature cards, reveal them, and put them into your hand",
                        new SearchLibraryEffect(new Fixed(2), creature, LibrarySearchDestination.HAND)),
                new ChooseOneEffect.ChooseOneOption(
                        "Put up to two creature cards from your hand onto the battlefield",
                        List.of(RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE, SequenceEffect.of(
                                        new MayEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(creature), 1,
                                                "a creature card from your hand to put onto the battlefield").pickingInHand(), "Put a creature card from your hand onto the battlefield?"),
                                        new MayEffect(ChooseCardEffect.upTo(Subjects.except(Subjects.cardsInYourHand(creature),
                                                                Subjects.cardsThisWay(StepKind.CHOOSE)), 1,
                                                "a second creature card from your hand to put onto the battlefield").pickingInHand(), "Put a second creature card from your hand onto the battlefield?"))),
                                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))
                )
        )));
    }
}
