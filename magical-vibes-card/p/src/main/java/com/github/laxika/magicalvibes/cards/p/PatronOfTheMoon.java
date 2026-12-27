package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "45")
public class PatronOfTheMoon extends Card {

    public PatronOfTheMoon() {
        addCastingOption(AlternateHandCast.offering(List.of(
                new ManaCastingCost("{5}{U}{U}"),
                new SacrificePermanentsCost(1, new PermanentHasSubtypePredicate(CardSubtype.MOONFOLK))
        )));
        // {1}: Put up to two land cards from your hand onto the battlefield tapped.
        // "Up to two" is modelled as two independently declinable puts.
        CardTypePredicate land = new CardTypePredicate(CardType.LAND);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE, SequenceEffect.of(
                                new MayEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(land), 1,
                                        "a land card from your hand to put onto the battlefield").pickingInHand(), "Put a land card from your hand onto the battlefield tapped?"),
                                new MayEffect(ChooseCardEffect.upTo(Subjects.except(Subjects.cardsInYourHand(land),
                                                        Subjects.cardsThisWay(StepKind.CHOOSE)), 1,
                                        "a second land card from your hand to put onto the battlefield").pickingInHand(), "Put a second land card from your hand onto the battlefield tapped?"))),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).enteringTapped()),
                "{1}: Put up to two land cards from your hand onto the battlefield tapped."
        ));
    }
}
