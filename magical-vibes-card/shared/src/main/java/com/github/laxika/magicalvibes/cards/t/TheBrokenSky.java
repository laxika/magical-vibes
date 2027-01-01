package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

public class TheBrokenSky extends Card {

    public TheBrokenSky() {
        addStaticEffect(new StaticBoostEffect(1, 0, Set.of(Keyword.LIFELINK),
                Subjects.creaturesYouControl(), new PermanentIsTokenPredicate()));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                CreateTokenEffect.creature("Spirit", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.SPIRIT)
                        .withKeywords(Keyword.FLYING));
    }
}
