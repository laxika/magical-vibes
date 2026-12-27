package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "74")
@CardRegistration(set = "FIC", collectorNumber = "125")
public class YunasDecision extends Card {

    public YunasDecision() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        CardTypePredicate landCard = new CardTypePredicate(CardType.LAND);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Continue the Pilgrimage — Sacrifice a creature. If you do, draw a card, then you may put a creature card and/or a land card from your hand onto the battlefield",
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(), SequenceEffect.of(
                                        new DrawCardEffect(),
                                        RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE, SequenceEffect.of(
                                                new MayEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(creatureCard), 1,
                                                        "a creature card from your hand to put onto the battlefield").pickingInHand(), "Put a creature card from your hand onto the battlefield?"),
                                                new MayEffect(ChooseCardEffect.upTo(Subjects.except(Subjects.cardsInYourHand(landCard),
                                                                        Subjects.cardsThisWay(StepKind.CHOOSE)), 1,
                                                        "a land card from your hand to put onto the battlefield").pickingInHand(), "Put a land card from your hand onto the battlefield?"))),
                                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))))),
                new ChooseOneEffect.ChooseOneOption(
                        "Find Another Way — Return one or two target permanent cards from your graveyard to your hand",
                        new ReturnTargetCardsFromGraveyardToHandEffect(
                                new CardIsPermanentPredicate(),
                                2,
                                null,
                                false,
                                false,
                                1,
                                false,
                                Set.of(),
                                false,
                                false,
                                List.of(),
                                false,
                                false,
                                null,
                                false))
        )));
    }
}
