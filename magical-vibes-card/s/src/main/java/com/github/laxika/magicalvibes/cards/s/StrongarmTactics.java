package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "ONS", collectorNumber = "173")
public class StrongarmTactics extends Card {

    public StrongarmTactics() {
        addSpellEffect(new DiscardEffect(1, Subjects.eachPlayer()));
        addSpellEffect(new LoseLifeEffect(4, Subjects.except(Subjects.eachPlayer(),
                Subjects.playersThisWay(StepKind.DISCARD, new CardTypePredicate(CardType.CREATURE)))));
    }
}
