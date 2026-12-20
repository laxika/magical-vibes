package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExertSelfCost;

import java.util.List;

@CardRegistration(set = "HOU", collectorNumber = "91")
@CardRegistration(set = "AKR", collectorNumber = "153")
public class FerventPaincaster extends Card {

    public FerventPaincaster() {
        // {T}: This creature deals 1 damage to target player or planeswalker.
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toTargetPlayerOrPlaneswalker(1)),
                "{T}: Fervent Paincaster deals 1 damage to target player or planeswalker."));

        // {T}, Exert this creature: It deals 1 damage to target creature.
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toTargetCreature(1), new ExertSelfCost()),
                "{T}, Exert Fervent Paincaster: It deals 1 damage to target creature."));
    }
}
