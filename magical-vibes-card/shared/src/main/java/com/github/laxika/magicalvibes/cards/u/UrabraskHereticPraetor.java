package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SNC", collectorNumber = "129")
public class UrabraskHereticPraetor extends Card {

    public UrabraskHereticPraetor() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new ExileTopCardMayPlayThisTurnEffect(false));
        addTrigger(Triggers.upkeep(ActivePlayer.OPPONENT),
                RegisterNextDrawReplacementEffect.forDrawer(Subjects.triggeringPlayer(),
                        new ExileTopCardMayPlayThisTurnEffect(false)
                                .fromLibraryOf(Subjects.triggeringPlayer())
                                .playableBy(Subjects.triggeringPlayer())));
    }
}
