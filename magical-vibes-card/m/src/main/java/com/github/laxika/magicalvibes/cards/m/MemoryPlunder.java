package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "SHM", collectorNumber = "169")
@CardRegistration(set = "C17", collectorNumber = "178")
public class MemoryPlunder extends Card {

    public MemoryPlunder() {
        // You may cast target instant or sorcery card from an opponent's graveyard
        // without paying its mana cost.
        addSpellEffect(CastCardEffect.of(Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(),
                        GraveyardSearchScope.OPPONENT_GRAVEYARD))
                .withoutPayingItsManaCost());
    }
}
