package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "214")
public class RiaIvorBaneOfBladehold extends Card {

    public RiaIvorBaneOfBladehold() {
        target(TargetFilters.creature()).addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                PreventDamageEffect.to(Subjects.eachPlayer()).by(Subjects.target()).combatOnly().onlyNextTime()
                        .lasting(Duration.UNTIL_END_OF_COMBAT).andThen(phyrexianMite().withAmount(new EventValue())));
    }

    private static CreateTokenEffect phyrexianMite() {
        return CreateTokenEffect.colorlessCreature("Mite", 1, 1, CardSubtype.PHYREXIAN, CardSubtype.MITE)
                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TOXIC)
                .withAbilities(List.of(StaticAbility.of(SequenceEffect.of(new CantBlockEffect(), new ToxicEffect(1)))));
    }
}
