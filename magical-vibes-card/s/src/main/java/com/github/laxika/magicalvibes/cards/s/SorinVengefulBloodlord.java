package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "217")
@CardRegistration(set = "SLD", collectorNumber = "524")
public class SorinVengefulBloodlord extends Card {

    private static final PermanentPredicate CREATURE_OR_PLANESWALKER = new PermanentAnyOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentIsPlaneswalkerPredicate()));

    public SorinVengefulBloodlord() {
        addStaticEffect(new ConditionalEffect(
                new ControllerTurn(),
                new GrantKeywordEffect(Set.of(Keyword.LIFELINK), Subjects.permanentsYouControl(),
                        CREATURE_OR_PLANESWALKER)));
        addStaticEffect(new ConditionalEffect(
                new ControllerTurn(),
                new GrantKeywordEffect(Keyword.LIFELINK, Subjects.source())));

        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(DealDamageEffect.toTargetPlayerOrPlaneswalker(1)),
                "+2: Sorin deals 1 damage to target player or planeswalker."));

        addActivatedAbility(ActivatedAbility.variableLoyaltyAbility(
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardManaValueEqualsXPredicate())))
                        .enteringWith(new GrantSubtypeEffect(CardSubtype.VAMPIRE, Subjects.target()))),
                "-X: Return target creature card with mana value X from your graveyard to the battlefield. "
                        + "That creature is a Vampire in addition to its other types.",
                null
        ));
    }
}
