package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "172")
public class SurvivorsBond extends Card {

    public SurvivorsBond() {
        CardPredicate humanCreature = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardSubtypePredicate(CardSubtype.HUMAN)));
        CardPredicate nonHumanCreature = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardNotPredicate(new CardSubtypePredicate(CardSubtype.HUMAN))));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Human creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                humanCreature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target non-Human creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                nonHumanCreature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Human creature card and target non-Human creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.allOf(
                                Subjects.targetGraveyardCards(humanCreature,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)
                                        .exactly(),
                                Subjects.targetGraveyardCards(nonHumanCreature,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)
                                        .exactly())))
        )));
    }
}
