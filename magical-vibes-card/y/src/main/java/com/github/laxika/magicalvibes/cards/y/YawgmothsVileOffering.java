package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "114")
@CardRegistration(set = "MOC", collectorNumber = "271")
public class YawgmothsVileOffering extends Card {

    public YawgmothsVileOffering() {
        // Put up to one target creature or planeswalker card from a graveyard
        // onto the battlefield under your control.
        CardPredicate creatureOrPlaneswalkerCard = new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardTypePredicate(CardType.PLANESWALKER)
                ));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                creatureOrPlaneswalkerCard,
                GraveyardSearchScope.ALL_GRAVEYARDS))
                        .underControlOf(Subjects.you()));

        // Destroy up to one target creature or planeswalker.
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate()
                )),
                "Target must be a creature or planeswalker"
        ), 0, 1)
                .addSpellEffect(new DestroyTargetPermanentEffect());

        // Exile Yawgmoth's Vile Offering.
        addSpellEffect(new ExileSpellEffect());
    }
}
