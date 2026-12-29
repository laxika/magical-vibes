package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "JOU", collectorNumber = "153")
@CardRegistration(set = "PIO", collectorNumber = "236")
@CardRegistration(set = "DSC", collectorNumber = "226")
@CardRegistration(set = "TDC", collectorNumber = "298")
@CardRegistration(set = "C20", collectorNumber = "226")
public class NyxWeaver extends Card {

    public NyxWeaver() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MillEffect(2, Subjects.you()));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}{G}",
                List.of(
                        new ExileSelfCost(),
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())
                ),
                "{1}{B}{G}, Exile this creature: Return target card from your graveyard to your hand."
        ));
    }
}
