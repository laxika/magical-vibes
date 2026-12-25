package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "88")
@CardRegistration(set = "ONS", collectorNumber = "135")
@CardRegistration(set = "HOP", collectorNumber = "23")
@CardRegistration(set = "GNT", collectorNumber = "28")
@CardRegistration(set = "PIO", collectorNumber = "87")
@CardRegistration(set = "SCD", collectorNumber = "73")
public class CruelRevival extends Card {

    public CruelRevival() {
        // Destroy target non-Zombie creature. It can't be regenerated.
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE))
                )),
                "Target must be a non-Zombie creature"
        ), 1, 1)
                .addSpellEffect(new DestroyTargetPermanentEffect(true));

        // Return up to one target Zombie card from your graveyard to your hand.
        target(new GraveyardCardPredicateTargetFilter(
                new CardSubtypePredicate(CardSubtype.ZOMBIE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1)
                .addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND)
                .filter(new CardSubtypePredicate(CardSubtype.ZOMBIE))
                .targetGraveyard(true)
                .upTo(true)
                .build());
    }
}
