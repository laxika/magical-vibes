package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "137")
public class IngrisStingerquill extends Card {

    public IngrisStingerquill() {
        // Whenever a creature you control attacks, that creature deals 1 damage to each opponent.
        addTrigger(Triggers.creatureYouControlAttacks(),
                DealDamageEffect.to(Subjects.eachOpponent(), 1).byTriggeringPermanent());

        // {4}: Create a 2/2 colorless Wizard Soldier creature token named Cadet.
        // Then creatures you control gain haste until end of turn.
        addActivatedAbility(new ActivatedAbility(false, "{4}",
                List.of(new CreateTokenEffect(1, "Cadet", 2, 2, null,
                                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl())),
                "{4}: Create a 2/2 colorless Wizard Soldier creature token named Cadet. Then creatures you control gain haste until end of turn."));
    }
}
