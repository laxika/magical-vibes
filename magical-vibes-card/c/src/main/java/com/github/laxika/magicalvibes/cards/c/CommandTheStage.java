package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtNoncombatDamageLastTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "77")
public class CommandTheStage extends Card {

    public CommandTheStage() {
        // Create a 2/2 colorless Wizard Soldier creature token named Cadet,
        // then put a +1/+1 counter on each other Wizard token you control.
        addSpellEffect(new CreateTokenEffect(1, "Cadet", 2, 2, null,
                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()));
        addSpellEffect(new PutCountersEffect(Subjects.except(
                Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                        new PermanentIsTokenPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.WIZARD)))),
                Subjects.createdThisResolution()), CounterType.PLUS_ONE_PLUS_ONE, 1));

        // At the beginning of each upkeep, if an opponent was dealt noncombat damage last turn,
        // return this card from your graveyard to your hand.
        addTrigger(new TriggerCondition(Triggers.upkeep(ActivePlayer.ANY), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT.withInterveningIf(new OpponentDealtNoncombatDamageLastTurn()),
                ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .filter(new CardIsSelfPredicate())
                        .returnAll(true)
                        .build());
    }
}
