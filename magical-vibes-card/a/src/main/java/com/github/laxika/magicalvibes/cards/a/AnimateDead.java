package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReanimateEnchantedCreatureCardEffect;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "5ED", collectorNumber = "140")
@CardRegistration(set = "4ED", collectorNumber = "118")
@CardRegistration(set = "SUM", collectorNumber = "93")
@CardRegistration(set = "ME1", collectorNumber = "57")
@CardRegistration(set = "3ED", collectorNumber = "93")
@CardRegistration(set = "PD3", collectorNumber = "16")
@CardRegistration(set = "EMA", collectorNumber = "78")
@CardRegistration(set = "VMA", collectorNumber = "104")
@CardRegistration(set = "SOC", collectorNumber = "207")
@CardRegistration(set = "SLD", collectorNumber = "2189")
@CardRegistration(set = "SLZ", collectorNumber = "34")
@CardRegistration(set = "SLZ", collectorNumber = "155")
@CardRegistration(set = "SLZ", collectorNumber = "276")
@CardRegistration(set = "2ED", collectorNumber = "93")
@CardRegistration(set = "MKC", collectorNumber = "125")
@CardRegistration(set = "LEA", collectorNumber = "92")
@CardRegistration(set = "LEB", collectorNumber = "93")
public class AnimateDead extends Card {

    public AnimateDead() {
        // "Enchant creature card in a graveyard." A reanimation Aura: it targets a creature card in
        // a graveyard at cast time. The graveyard-targeting SPELL effect drives cast-time targeting
        // (and marks the stack entry as a GRAVEYARD target); StackResolutionService reanimates the
        // enchanted creature under this Aura's controller and attaches this Aura to it.
        addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                .filter(new CardTypePredicate(CardType.CREATURE))
                .targetGraveyard(true)
                .build());
        // "When this Aura leaves the battlefield, that creature's controller sacrifices it": a delayed triggered ability
        // the same ability makes (CR 603.7a).
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ReanimateEnchantedCreatureCardEffect(false),
                RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentIsChosenPermanentPredicate(LinkedChoice.PUT_ONTO_BATTLEFIELD)),
                        SacrificeSelfEffect.ofTriggeringPermanent(true, null)));
        // "Enchanted creature gets -1/-0."
        addStaticEffect(new StaticBoostEffect(-1, 0, Subjects.attachedCreature()));
    }
}
