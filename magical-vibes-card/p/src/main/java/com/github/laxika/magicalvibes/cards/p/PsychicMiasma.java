package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;

@CardRegistration(set = "SOM", collectorNumber = "76")
public class PsychicMiasma extends Card {

    public PsychicMiasma() {
        addSpellEffect(new DiscardEffect(1, Subjects.targetPlayer()));
        addSpellEffect(new ConditionalEffect(
                HappenedThisWay.toACard(StepKind.DISCARD, new CardTypePredicate(CardType.LAND)),
                ReturnToHandEffect.selfSpell()));
    }
}
