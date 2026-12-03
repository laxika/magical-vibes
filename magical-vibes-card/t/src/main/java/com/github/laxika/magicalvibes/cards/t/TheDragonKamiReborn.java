package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.d.DragonKamisEgg;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEO", collectorNumber = "181")
public class TheDragonKamiReborn extends Card {

    public TheDragonKamiReborn() {
        setBackFaceCard(new DragonKamisEgg());

        addTrigger(Triggers.chapter(1),
                new GainLifeEffect(2),
                LookAtTopCardsEffect.exileOneFaceDownRestOnBottom(3),
                PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.HATCHING));
        addTrigger(Triggers.chapter(2),
                new GainLifeEffect(2),
                LookAtTopCardsEffect.exileOneFaceDownRestOnBottom(3),
                PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.HATCHING));
        addTrigger(Triggers.chapter(3), new ExileSelfAndReturnTransformedEffect(true));
    }

    @Override
    public String getBackFaceClassName() {
        return "DragonKamisEgg";
    }
}
