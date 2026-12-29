package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "432")
@CardRegistration(set = "SLX", collectorNumber = "17")
public class ZethiArcaneBlademaster extends Card {

    public ZethiArcaneBlademaster() {
        addCastingCost(RepeatableAdditionalManaCost.multikicker(List.of("{W/U}")));

        CardTypePredicate instant = new CardTypePredicate(CardType.INSTANT);
        targetUpTo(new RepeatedAdditionalCostCount("{W/U}"),
                new GraveyardCardPredicateTargetFilter(instant, GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 100)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        ExileCardsEffect.cardsWithSource(Subjects.anyNumberOfTargetGraveyardCards(instant,
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                        PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.KICK));

        addTrigger(Triggers.attacks(), CopyImprintedCardAndMayCastCopyEffect.of(Subjects.exiledCards(Subjects.you(),
                new CardHasCounterInExilePredicate(CounterType.KICK))).payingItsCosts());
    }
}
