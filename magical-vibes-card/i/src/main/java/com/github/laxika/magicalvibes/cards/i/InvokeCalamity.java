package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "NEO", collectorNumber = "147")
public class InvokeCalamity extends Card {

    public InvokeCalamity() {
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(2,
                        Subjects.allOf(Subjects.cardsInYourGraveyard(null), Subjects.cardsInYourHand(null)))
                .ofSpellsMatching(CardPredicateUtils.instantOrSorcery())
                .withTotalManaValueAtMost(new Fixed(6))
                .exilingInsteadOfGraveyard());
        addSpellEffect(new ExileSpellEffect());
    }
}
