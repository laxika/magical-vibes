package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.RecordReturnedGraveyardCardValueEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnedGraveyardCardValue;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;


@CardRegistration(set = "ARB", collectorNumber = "62")
@CardRegistration(set = "MM2", collectorNumber = "188")
@CardRegistration(set = "UMA", collectorNumber = "209")
@CardRegistration(set = "CMD", collectorNumber = "233")
public class VengefulRebirth extends Card {

    public VengefulRebirth() {
        // Return target card from your graveyard to your hand.
        target(new GraveyardCardPredicateTargetFilter(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND)
                .targetGraveyard(true)
                .build())
                // The mana value of a nonland card returned this way is the event value the damage reads.
                .addSpellEffect(new RecordReturnedGraveyardCardValueEffect(ReturnedGraveyardCardValue.NONLAND_MANA_VALUE));

        // If you return a nonland card to your hand this way, Vengeful Rebirth deals damage equal to that card's mana
        // value to any target: 0, no damage, for a land.
        target(new AnyTargetPredicateTargetFilter(
                TargetPredicates.anyTarget().permanentRestriction().orElseThrow(),
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be any target"
        )).addSpellEffect(DealDamageEffect.toAnyTargetInGroup(new EventValue(), 1));

        // Exile Vengeful Rebirth.
        addSpellEffect(new ExileSpellEffect());
    }
}
