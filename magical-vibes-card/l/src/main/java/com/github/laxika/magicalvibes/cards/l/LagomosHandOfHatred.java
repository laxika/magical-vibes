package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DMU", collectorNumber = "205")
public class LagomosHandOfHatred extends Card {

    public LagomosHandOfHatred() {
        // At the beginning of combat on your turn, create a 2/1 red Elemental creature token with
        // trample and haste. Sacrifice it at the beginning of the next end step.
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                CreateTokenEffect.creature("Elemental", 2, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                        .withKeywords(Keyword.TRAMPLE, Keyword.HASTE),
                new SacrificeCreatedPermanentsAtEndStepEffect());

        // {T}: Search your library for a card, put it into your hand, then shuffle. Activate only
        // if five or more creatures died this turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SearchLibraryEffect()),
                "{T}: Search your library for a card, put it into your hand, then shuffle. Activate only if five or more creatures died this turn."
        ).withActivationCondition(
                Conditions.creaturesDiedThisTurnAtLeast(5),
                "Activate only if five or more creatures died this turn."
        ));
    }
}
