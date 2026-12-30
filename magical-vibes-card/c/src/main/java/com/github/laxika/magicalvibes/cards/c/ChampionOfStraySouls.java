package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "BNG", collectorNumber = "63")
@CardRegistration(set = "C15", collectorNumber = "119")
@CardRegistration(set = "C19", collectorNumber = "109")
@CardRegistration(set = "CMA", collectorNumber = "51")
public class ChampionOfStraySouls extends Card {

    public ChampionOfStraySouls() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}{B}{B}",
                List.of(
                        SacrificePermanentCost.x(new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
                        ))),
                        new PutCardsOntoBattlefieldEffect(
                                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue()).exactly())
                ),
                "{3}{B}{B}, {T}, Sacrifice X other creatures: Return X target creature cards from your graveyard to the battlefield."
        ));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{5}{B}{B}",
                List.of(PutCardsIntoLibraryEffect.onTop(Subjects.sourceCard())),
                "{5}{B}{B}: Put this card from your graveyard on top of your library."
        ));
    }
}
