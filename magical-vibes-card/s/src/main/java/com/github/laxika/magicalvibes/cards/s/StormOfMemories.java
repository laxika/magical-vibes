package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLE", collectorNumber = "126")
@CardRegistration(set = "TLE", collectorNumber = "199")
public class StormOfMemories extends Card {

    public StormOfMemories() {
        addSpellEffect(ExileCardAtRandomEffect.fromGraveyard(Subjects.you(), new CardAllOfPredicate(List.of(
                CardPredicateUtils.instantOrSorcery(), new CardMaxManaValuePredicate(3)))));
        addSpellEffect(CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());
        addTrigger(Triggers.youCastThisSpell(), CopyTriggeringSpellEffect.storm());
    }
}
