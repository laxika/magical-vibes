package com.github.laxika.magicalvibes.cards.t;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KLD", collectorNumber = "67")
@CardRegistration(set = "CMM", collectorNumber = "128")
@CardRegistration(set = "CMM", collectorNumber = "501")
@CardRegistration(set = "MPS", collectorNumber = "2")
@CardRegistration(set = "KLR", collectorNumber = "70")
@CardRegistration(set = "FIC", collectorNumber = "272")
public class TorrentialGearhulk extends Card {

    public TorrentialGearhulk() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), CastCardEffect.of(Subjects.targetCard(
                        new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                new CardTypePredicate(CardType.INSTANT))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());
    }
}
