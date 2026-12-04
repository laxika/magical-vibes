package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "WWK", collectorNumber = "56")
public class DeadReckoning extends Card {

    public DeadReckoning() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        // You may put target creature card from your graveyard on top of your library.
        target(new GraveyardCardPredicateTargetFilter(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .addSpellEffect(new MayEffect(PutCardsIntoLibraryEffect.onTop(
                                Subjects.targetCard(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                        "Put the targeted creature card on top of your library?"));
        // If you do, Dead Reckoning deals damage equal to that card's power (as it was in the graveyard) to target
        // creature.
        target(TargetFilters.creature())
                .addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.PUT_INTO_LIBRARY),
                        DealDamageEffect.toTargetCreature(AmountThisWay.putIntoLibraryPower())));
    }
}
