package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ImprintFromTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayImprintedCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "274")
@CardRegistration(set = "SLD", collectorNumber = "439")
@CardRegistration(set = "C15", collectorNumber = "309")
@CardRegistration(set = "C16", collectorNumber = "327")
@CardRegistration(set = "DSC", collectorNumber = "300")
@CardRegistration(set = "AFC", collectorNumber = "263")
@CardRegistration(set = "C20", collectorNumber = "316")
@CardRegistration(set = "FDC", collectorNumber = "314")
public class SpinerockKnoll extends Card {

    public SpinerockKnoll() {
        // Hideaway 4 — when this enters, look at the top four cards, exile one face down, rest on bottom.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ImprintFromTopCardsEffect(4, true));
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
        // {R}, {T}: You may play the exiled card without paying its mana cost if an opponent was dealt 7 or more damage this turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}",
                List.of(new ConditionalEffect(Conditions.anOpponent(Conditions.damageDealtToYouThisTurnAtLeast(7)),
                        new PlayImprintedCardWithoutPayingManaCostEffect())),
                "{R}, {T}: You may play the exiled card without paying its mana cost if an opponent was dealt 7 or more damage this turn."
        ));
        // {T}: Add {R}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.RED));
    }
}
