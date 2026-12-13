package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.CardsInLibraryAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.WinGameEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "213")
public class FblthpImpossiblyLost extends Card {

    public FblthpImpossiblyLost() {
        // "When one or more of your opponents are dealt combat damage during your turn": once for the combat damage
        // step however many opponents were dealt it; "during your turn" is part of the trigger event.
        // The win is checked while the ability resolves, before the state-based action for drawing from an empty
        // library would be performed.
        addTrigger(Triggers.creatureDealsCombatDamageToOpponent(),
                TriggerOptions.ONE_OR_MORE.withEventCondition(new ControllerTurn()),
                new DrawCardEffect(2),
                new ConditionalEffect(new NotCondition(new CardsInLibraryAtLeast(1)), new WinGameEffect()),
                ShuffleTargetPermanentIntoLibraryEffect.of(Subjects.source()));
    }
}
