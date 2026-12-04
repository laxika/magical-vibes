package com.github.laxika.magicalvibes.cards.d;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLB", collectorNumber = "44")
public class DaringWaverider extends Card {

    public DaringWaverider() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), CastCardEffect.of(Subjects.targetCard(
                        new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                new CardMaxManaValuePredicate(4))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());
    }
}
