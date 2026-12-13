package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SoulTether;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceIsPrepared;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Woodwork Prodigy // Soul Tether (FRA 165). */
@CardRegistration(set = "FRA", collectorNumber = "165")
public class WoodworkProdigySoulTether extends Card {

    public WoodworkProdigySoulTether() {
        setBackFaceCard(new SoulTether());

        // At the beginning of your upkeep, if this creature isn't prepared, it becomes prepared.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new SourceIsPrepared())),
                new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "SoulTether";
    }
}
