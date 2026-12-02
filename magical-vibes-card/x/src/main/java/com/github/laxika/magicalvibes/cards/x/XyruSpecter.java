package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MB1", collectorNumber = "51")
public class XyruSpecter extends Card {

    public XyruSpecter() {
        addTrigger(Triggers.dealsDamageToOpponent(),
                TargetPlayerChoosesOneEffect.forTargetedPlayer(List.of(
                        new ChooseOneEffect.ChooseOneOption("Discard a card",
                                new DiscardEffect(1, Subjects.targetPlayer())),
                        new ChooseOneEffect.ChooseOneOption("Challenge", SequenceEffect.of(
                                ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.BLACK)),
                                        2, "two black cards to show from your hand"),
                                RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                                new ConditionalEffect(HappenedThisWay.atLeast(StepKind.REVEAL, 2),
                                        new DiscardEffect(2, Subjects.targetPlayer())))))));
    }
}
