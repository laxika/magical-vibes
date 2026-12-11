package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "AFC", collectorNumber = "46")
@CardRegistration(set = "OTC", collectorNumber = "225")
public class ExtractBrain extends Card {

    public ExtractBrain() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayer(), null),
                        new XValue(), "cards from your hand for your opponent to look at")
                        .by(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.targetPlayerDeclaredElsewhere(),
                        Subjects.cardsThisWay(StepKind.CHOOSE)).seenOnlyBy(Subjects.you()))
                .addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
