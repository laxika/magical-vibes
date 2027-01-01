package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "161")
@CardRegistration(set = "RVR", collectorNumber = "173")
public class ConclaveCavalier extends Card {

    public ConclaveCavalier() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Elf Knight", 2, 2, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.ELF, CardSubtype.KNIGHT)
                        .withAmount(2).withKeywords(Keyword.VIGILANCE));
    }
}
