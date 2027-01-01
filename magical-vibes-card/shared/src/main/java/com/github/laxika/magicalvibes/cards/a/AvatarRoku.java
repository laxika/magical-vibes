package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class AvatarRoku extends Card {

    public AvatarRoku() {
        addTrigger(Triggers.attacks(), new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 4));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{8}",
                List.of(CreateTokenEffect.creature("Dragon", 4, 4, CardColor.RED, CardSubtype.DRAGON)
                        .withKeywords(Keyword.FLYING, Keyword.FIREBENDING)
                        .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(),
                                new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 4))))),
                "{8}: Create a 4/4 red Dragon creature token with flying and firebending 4."
        ));
    }
}
