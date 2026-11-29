package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "XLN", collectorNumber = "237")
public class ElaborateFirecannon extends Card {

    public ElaborateFirecannon() {
        // Elaborate Firecannon doesn't untap during your untap step.
        addStaticEffect(DoesntUntapEffect.self());

        // {4}, {T}: Elaborate Firecannon deals 2 damage to any target.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(DealDamageEffect.toAnyTarget(2)),
                "{4}, {T}: Elaborate Firecannon deals 2 damage to any target."
        ));

        // At the beginning of your upkeep, you may discard a card. If you do, untap Elaborate Firecannon.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), UnlessPaysEffect.youMayPay(
                new DiscardCardTypeCost(null, null), new UntapPermanentsEffect(Subjects.source())));
    }
}
