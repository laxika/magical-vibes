package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "INV", collectorNumber = "19")
public class HarshJudgment extends Card {

    public HarshJudgment() {
        addStaticEffect(new ChooseColorOnEnterEffect());
        addStaticEffect(RedirectDamageEffect.toItsController().dealtTo(Subjects.you())
                .fromSpells(new CardAllOfPredicate(List.of(
                        CardPredicateUtils.instantOrSorcery(), new CardHasSourceChosenColorPredicate()))));
    }
}
