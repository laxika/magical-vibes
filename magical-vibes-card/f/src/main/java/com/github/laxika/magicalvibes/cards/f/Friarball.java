package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongOtherSpellsAndLandsPlayedThisTurn;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MB2", collectorNumber = "278")
@CardRegistration(set = "MB2", collectorNumber = "514")
public class Friarball extends Card {

    public Friarball() {
        addSpellEffect(CreateTokenEffect.creature("Monk", 2, 2, CardColor.WHITE, CardSubtype.MONK));
        addTrigger(Triggers.youCastThisSpell(),
                new CopyTriggeringSpellEffect().withCopies(new DistinctManaValuesAmongOtherSpellsAndLandsPlayedThisTurn()));
    }
}
