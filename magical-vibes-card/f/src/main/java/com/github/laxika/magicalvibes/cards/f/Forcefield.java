package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import java.util.List;

@CardRegistration(set = "ME1", collectorNumber = "157")
@CardRegistration(set = "2ED", collectorNumber = "244")
@CardRegistration(set = "LEA", collectorNumber = "243")
@CardRegistration(set = "LEB", collectorNumber = "244")
public class Forcefield extends Card {

    public Forcefield() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(ChooseDamageSourceEffect.matching(new PermanentIsCreaturePredicate(), "creature"),
                        PreventDamageEffect.toYou().byChosenSource().from(new PermanentIsUnblockedAttackingPredicate())
                                .combatOnly().preventingAllBut(1).onlyNextTime()),
                "{1}: The next time an unblocked creature of your choice would deal combat damage to you this turn, prevent all but 1 of that damage."
        ));
    }
}
