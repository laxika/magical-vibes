package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.v.ViciousVerse;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceIsPrepared;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Stingerquill Voxmancer // Vicious Verse (FRA 151). */
@CardRegistration(set = "FRA", collectorNumber = "151")
public class StingerquillVoxmancerViciousVerse extends Card {

    public StingerquillVoxmancerViciousVerse() {
        setBackFaceCard(new ViciousVerse());

        // At the beginning of your upkeep, if this creature isn't prepared, it becomes prepared.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new SourceIsPrepared())),
                new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "ViciousVerse";
    }
}
