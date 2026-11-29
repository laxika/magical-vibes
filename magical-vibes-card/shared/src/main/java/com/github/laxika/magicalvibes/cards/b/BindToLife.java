package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

/** Bind to Life, the prepare spell of Vastlands Scavenger // Bind to Life (SOS 166). */
public class BindToLife extends Card {

    public BindToLife() {
        addSpellEffect(new MillEffect(7, Subjects.you()));
        addSpellEffect(ChooseCardEffect.oneOf(
                Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)),
                "a creature card milled this way"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .underControlOf(Subjects.you()));
    }
}
