package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "38")
@CardRegistration(set = "M3C", collectorNumber = "90")
public class UlamogsDreadsire extends Card {

    public UlamogsDreadsire() {
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessSacrifices(
                        new PermanentMinManaValuePredicate(1),
                        "permanent with mana value 1 or greater"));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(CreateTokenEffect.colorlessCreature("Eldrazi", 10, 10, CardSubtype.ELDRAZI)),
                "{T}: Create a 10/10 colorless Eldrazi creature token."
        ));
    }
}
