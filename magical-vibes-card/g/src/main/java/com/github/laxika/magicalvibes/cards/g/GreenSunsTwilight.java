package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "169")
public class GreenSunsTwilight extends Card {

    public GreenSunsTwilight() {
        DynamicAmount lookCount = new Sum(new XValue(), new Fixed(1));

        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), lookCount));
        addSpellEffect(ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.REVEAL),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"))
                .offeringEachOnce()
                .choosingAtLeastOne()
                .pickingInSearchWindow("Choose a creature card from among them.",
                        "Choose a land card from among them."));
        addSpellEffect(new ConditionalEffect(
                new NotCondition(Conditions.xAtLeast(5)),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));
        addSpellEffect(new ConditionalEffect(
                new AllConditions(List.of(Conditions.xAtLeast(5), new HappenedThisWay(StepKind.CHOOSE))),
                new ChooseOneAtResolutionEffect(new ChooseOneEffect(List.of(
                        new ChooseOneEffect.ChooseOneOption("Put the chosen cards onto the battlefield",
                                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))),
                        new ChooseOneEffect.ChooseOneOption("Put the chosen cards into your hand",
                                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))))))));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.REVEAL)));
    }
}
