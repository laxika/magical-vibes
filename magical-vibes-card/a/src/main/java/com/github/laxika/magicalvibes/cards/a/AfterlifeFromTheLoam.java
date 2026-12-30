package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "TDC", collectorNumber = "25")
@CardRegistration(set = "TDC", collectorNumber = "65")
public class AfterlifeFromTheLoam extends Card {

    public AfterlifeFromTheLoam() {
        CardTypePredicate creatureCards = new CardTypePredicate(CardType.CREATURE);

        addCastingCost(new DelveCost());
        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.anyNumberOfTargetGraveyardCards(creatureCards, GraveyardSearchScope.ALL_GRAVEYARDS))
                .underControlOf(Subjects.you())
                .enteringWith(new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.target())));
    }
}
