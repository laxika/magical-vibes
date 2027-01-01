package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DevourEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ARB", collectorNumber = "53")
public class DragonBroodmother extends Card {

    public DragonBroodmother() {
        // At the beginning of each upkeep, create a 1/1 red and green Dragon creature token
        // with flying and devour 2 (a Devour 2 as-enters replacement on the token).
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                CreateTokenEffect.creature("Dragon", 1, 1, List.of(CardColor.RED, CardColor.GREEN), CardSubtype.DRAGON)
                        .withKeywords(Keyword.FLYING).withAbilities(List.of(StaticAbility.of(new DevourEffect(2)))));
    }
}
