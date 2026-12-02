package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.MadnessCast;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "TSP", collectorNumber = "121")
@CardRegistration(set = "TSR", collectorNumber = "128")
@CardRegistration(set = "C19", collectorNumber = "123")
public class NightshadeAssassin extends Card {

    public NightshadeAssassin() {
        addCastingOption(new MadnessCast("{1}{B}"));

        target(TargetFilters.creature())
                .addTrigger(Triggers.enters(ObjectRelation.THIS), ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.BLACK)),
                                Integer.MAX_VALUE, "black cards to reveal from your hand"),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                        BoostEffect.target(
                        new Scaled(new AmountThisWay(StepKind.REVEAL), -1),
                        new Scaled(new AmountThisWay(StepKind.REVEAL), -1)));
    }
}
