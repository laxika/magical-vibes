package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import java.util.List;

@CardRegistration(set = "DRK", collectorNumber = "100")
public class DarkSphere extends Card {

    public DarkSphere() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SacrificeSelfCost(), new SequenceEffect(ChooseDamageSourceEffect.any()
                        .andPrevent(PreventDamageEffect.toYou().preventing(new PreventedAmount.HalfRoundedDown()).onlyNextTime()))),
                "{T}, Sacrifice this artifact: The next time a source of your choice would deal damage to you this turn, prevent half that damage, rounded down."
        ));
    }
}
