package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "133")
public class FireNationAttacks extends Card {

    public FireNationAttacks() {
        addSpellEffect(CreateTokenEffect.creature("Soldier", 2, 2, CardColor.RED, CardSubtype.SOLDIER).withAmount(2)
                .withKeywords(Keyword.FIREBENDING)
                .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(),
                        new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 1)))));
        addCastingOption(new FlashbackCast("{8}{R}"));
    }
}
