package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutTimeCountersAndGainSuspendEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "103")
@CardRegistration(set = "MSC", collectorNumber = "431")
public class DoomsTimePlatform extends Card {

    public DoomsTimePlatform() {
        addTrigger(Triggers.youAttack(),
                ExileCardsEffect.cards(Subjects.targetCard(new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                PutTimeCountersAndGainSuspendEffect.onCardsExiledThisWay(2));
    }
}
