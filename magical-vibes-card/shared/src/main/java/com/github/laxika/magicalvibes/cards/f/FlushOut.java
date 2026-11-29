package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;

public class FlushOut extends Card {

    public FlushOut() {
        addSpellEffect(new DiscardEffect(1, Subjects.you()));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.discarded(), new DrawCardEffect(2)));
        addSpellEffect(new ShuffleIntoLibraryEffect());
    }
}
