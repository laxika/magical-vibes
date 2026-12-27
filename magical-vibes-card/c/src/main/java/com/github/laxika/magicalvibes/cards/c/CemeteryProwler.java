package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "VOW", collectorNumber = "191")
@CardRegistration(set = "DBL", collectorNumber = "458")
public class CemeteryProwler extends Card {

    public CemeteryProwler() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.chosenWithSource(ChooseCardEffect.announced(
                        Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), "one card from a graveyard to exile")));
        addTrigger(Triggers.attacks(), ExileCardsEffect.chosenWithSource(ChooseCardEffect.announced(
                        Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), "one card from a graveyard to exile")));
        addStaticEffect(new ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffect());
    }
}
