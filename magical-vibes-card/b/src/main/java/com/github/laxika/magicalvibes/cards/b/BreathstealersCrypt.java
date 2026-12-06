package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

@CardRegistration(set = "VIS", collectorNumber = "127")
public class BreathstealersCrypt extends Card {

    public BreathstealersCrypt() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addStaticEffect(DrawReplacementEffect.instead(PlayerRelation.ANY,
                new DrawCardEffect(1, Subjects.triggeringPlayer()),
                RevealCardsFromHandEffect.cards(Subjects.triggeringPlayer(), Subjects.cardsThisWay(StepKind.DRAW)),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.REVEAL, creatureCard),
                        UnlessPaysEffect.unlessPaysLife(Subjects.triggeringPlayer(), 3,
                                new DiscardCardsEffect(Subjects.revealedThisWay(creatureCard))))));
    }
}
