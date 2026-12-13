package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.ControllerDrewAtLeastCardsThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "217")
public class LyraTolarianArchangel extends Card {

    public LyraTolarianArchangel() {
        // At the beginning of each end step, if you've drawn three or more cards this turn,
        // create a 3/3 blue Angel creature token with flying.
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new ControllerDrewAtLeastCardsThisTurn(3)),
                new CreateTokenEffect(1, "Angel", 3, 3, CardColor.BLUE,
                        List.of(CardSubtype.ANGEL), Set.of(Keyword.FLYING), Set.of()));

        // {3}{U}{U}: Until end of turn, whenever Lyra deals combat damage to a player, draw two cards.
        addActivatedAbility(new ActivatedAbility(false, "{3}{U}{U}",
                List.of(new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(
                        Triggers.dealsCombatDamageToPlayer(),
                        new DrawCardEffect(2)))),
                "{3}{U}{U}: Until end of turn, whenever Lyra deals combat damage to a player, draw two cards."));
    }
}
