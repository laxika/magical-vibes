package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "5ED", collectorNumber = "406")
@CardRegistration(set = "ICE", collectorNumber = "343")
@CardRegistration(set = "ME1", collectorNumber = "170")
@CardRegistration(set = "ANA", collectorNumber = "38")
@CardRegistration(set = "MB2", collectorNumber = "237")
public class UrzasBauble extends Card {

    public UrzasBauble() {
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(new SacrificeSelfCost(),
                        RevealCardsFromHandEffect.atRandom(Subjects.targetPlayer(), 1).seenOnlyBy(Subjects.you()),
                        RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1))),
                "{T}, Sacrifice Urza's Bauble: Look at a card at random in target player's hand. "
                        + "You draw a card at the beginning of the next turn's upkeep."));
    }
}
