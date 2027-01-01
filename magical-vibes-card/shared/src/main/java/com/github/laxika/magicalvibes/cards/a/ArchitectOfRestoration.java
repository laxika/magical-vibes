package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


public class ArchitectOfRestoration extends Card {

    public ArchitectOfRestoration() {
        addTrigger(Triggers.attacks(), spiritToken());
        addTrigger(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, spiritToken());
    }

    private static CreateTokenEffect spiritToken() {
        return CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT);
    }
}
