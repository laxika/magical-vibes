package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "USG", collectorNumber = "166")
@CardRegistration(set = "EMA", collectorNumber = "113")
@CardRegistration(set = "SPG", collectorNumber = "23")
@CardRegistration(set = "C14", collectorNumber = "169")
@CardRegistration(set = "C15", collectorNumber = "139")
@CardRegistration(set = "CMM", collectorNumber = "195")
@CardRegistration(set = "MOC", collectorNumber = "270")
@CardRegistration(set = "NCC", collectorNumber = "261")
@CardRegistration(set = "SLD", collectorNumber = "2486")
@CardRegistration(set = "TDC", collectorNumber = "198")
@CardRegistration(set = "AFC", collectorNumber = "112")
@CardRegistration(set = "SCD", collectorNumber = "118")
@CardRegistration(set = "CMA", collectorNumber = "72")
public class Victimize extends Card {

    public Victimize() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        target(new GraveyardCardPredicateTargetFilter(creatureCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 2, 2);
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.sacrificed(),
                new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(
                        creatureCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).exactly()).enteringTapped()));
    }
}
