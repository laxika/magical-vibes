package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PLC", collectorNumber = "131")
@CardRegistration(set = "C17", collectorNumber = "153")
public class JeditOjanenOfEfrava extends Card {

    public JeditOjanenOfEfrava() {
        CreateTokenEffect catWarriorToken =
                CreateTokenEffect.creature("Cat Warrior", 2, 2, CardColor.GREEN, CardSubtype.CAT, CardSubtype.WARRIOR)
                        .withKeywords(Keyword.FORESTWALK);
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE, catWarriorToken);
    }
}
