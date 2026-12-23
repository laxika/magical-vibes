package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReanimateEnchantedCreatureCardEffect;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ICE", collectorNumber = "118")
@CardRegistration(set = "ME2", collectorNumber = "83")
public class DanceOfTheDead extends Card {

    public DanceOfTheDead() {
        // "Enchant creature card in a graveyard." Reanimation Aura: targets a creature card in a
        // graveyard at cast. StackResolutionService reanimates it (tapped) under this Aura's
        // controller and attaches this Aura to it.
        addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(new CardTypePredicate(CardType.CREATURE))
                .targetGraveyard(true)
                .enterTapped(true)
                .build());
        // "When this Aura leaves the battlefield, that creature's controller sacrifices it": a delayed triggered ability
        // the same ability makes (CR 603.7a).
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ReanimateEnchantedCreatureCardEffect(true),
                RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentIsChosenPermanentPredicate(LinkedChoice.PUT_ONTO_BATTLEFIELD)),
                        SacrificeSelfEffect.ofTriggeringPermanent(true, null)));
        // "Enchanted creature gets +1/+1 and doesn't untap during its controller's untap step."
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()));
        addStaticEffect(DoesntUntapEffect.enchanted());
        // "At the beginning of the upkeep of enchanted creature's controller, that player may
        // pay {1}{B}. If the player does, untap that creature."
        addTrigger(Triggers.upkeep(ActivePlayer.ENCHANTED_PERMANENT_CONTROLLER),
                UnlessPaysEffect.mayPay(Subjects.activePlayer(), "{1}{B}", new UntapPermanentsEffect(Subjects.attachedAtTrigger()))
                        .withPrompt("Pay {1}{B} to untap the creature?"));
    }
}
