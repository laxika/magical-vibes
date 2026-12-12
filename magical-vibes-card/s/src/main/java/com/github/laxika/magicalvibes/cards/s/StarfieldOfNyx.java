package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.effect.AnimateNoncreatureArtifactsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ORI", collectorNumber = "33")
@CardRegistration(set = "PIO", collectorNumber = "36")
public class StarfieldOfNyx extends Card {

    public StarfieldOfNyx() {
        // "At the beginning of your upkeep, you may return target enchantment card from your
        // graveyard to the battlefield." The target is chosen as the trigger goes on the stack
        // (CR 603.3d), and is required; the "you may" is decided on resolution (CR 603.5), so the
        // return can be declined after the target was chosen. An Aura returned this way chooses
        // what it enchants as it enters.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(new CardTypePredicate(CardType.ENCHANTMENT))
                .targetGraveyard(true)
                .chooseAuraAttachment(true)
                .build(), "Return the targeted enchantment card to the battlefield?"));

        // "As long as you control five or more enchantments, each other non-Aura enchantment you control is a creature
        // in addition to its other types and has base power and base toughness each equal to its mana value." The
        // count includes Starfield itself and is judged as layer 4 applies the type change (CR 613.1d); the base P/T
        // follows the enchantments animated there (CR 613.6).
        addStaticEffect(new ConditionalEffect(new ControlsPermanentCount(5, new PermanentIsEnchantmentPredicate()),
                AnimateNoncreatureArtifactsEffect.nonAuraEnchantments(Subjects.otherPermanentsYouControl())));
    }
}
