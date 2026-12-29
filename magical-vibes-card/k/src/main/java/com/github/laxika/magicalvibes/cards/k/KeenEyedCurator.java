package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ExiledCardTypeThreshold;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "BLB", collectorNumber = "181")
public class KeenEyedCurator extends Card {

    public KeenEyedCurator() {
        ExiledCardTypeThreshold threshold = new ExiledCardTypeThreshold(4);
        addStaticEffect(new ConditionalEffect(threshold, BoostEffect.self(4, 4)));
        addStaticEffect(new ConditionalEffect(threshold,
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(ExileCardsEffect.cardsWithSource(Subjects.targetCard(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS))),
                "{1}: Exile target card from a graveyard."
        ));
    }
}
