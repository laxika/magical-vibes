package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLE", collectorNumber = "105")
@CardRegistration(set = "TLE", collectorNumber = "187")
public class FireNationOccupation extends Card {

    private static final CreateTokenEffect SOLDIER_TOKEN =
            CreateTokenEffect.creature("Soldier", 2, 2, CardColor.RED, CardSubtype.SOLDIER)
                    .withKeywords(Keyword.FIREBENDING)
                    .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(), new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 1))));

    public FireNationOccupation() {
        // When this enchantment enters, create a 2/2 red Soldier creature token with firebending 1.
        addTrigger(Triggers.enters(ObjectRelation.THIS), SOLDIER_TOKEN);

        // Whenever you cast a spell during an opponent's turn, create a 2/2 red Soldier creature
        // token with firebending 1.
        addTrigger(Triggers.youCastSpell().duringOpponentsTurn(), SOLDIER_TOKEN);
    }
}
