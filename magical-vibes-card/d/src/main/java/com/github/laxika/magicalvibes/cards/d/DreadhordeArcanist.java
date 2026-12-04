package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "125")
@CardRegistration(set = "TSR", collectorNumber = "341")
public class DreadhordeArcanist extends Card {

    public DreadhordeArcanist() {
        addTrigger(Triggers.attacks(), CastCardEffect.of(Subjects.targetCard(
                        new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                new CardManaValueAtMostSourcePowerPredicate())),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());
    }
}
