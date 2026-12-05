package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "ECL", collectorNumber = "4")
@CardRegistration(set = "ECL", collectorNumber = "284")
public class AjaniOutlandChaperone extends Card {

    public AjaniOutlandChaperone() {
        // +1: Create a 1/1 green and white Kithkin creature token.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new CreateTokenEffect(
                        "Kithkin", 1, 1,
                        CardColor.WHITE,
                        Set.of(CardColor.GREEN, CardColor.WHITE),
                        List.of(CardSubtype.KITHKIN)
                )),
                "+1: Create a 1/1 green and white Kithkin creature token."
        ));

        // −2: Ajani deals 4 damage to target tapped creature.
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(DealDamageEffect.toTargetCreature(4)),
                "\u22122: Ajani deals 4 damage to target tapped creature.",
                new PermanentPredicateTargetFilter(
                        new PermanentIsTappedPredicate(),
                        "Target must be a tapped creature"
                )
        ));

        // −8: Look at the top X cards of your library, where X is your life total. You may put
        // any number of nonland permanent cards with mana value 3 or less from among them onto
        // the battlefield. Then shuffle.
        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(LookAtTopCardsOfTargetLibraryEffect.lookingAt(new ControllerLifeTotal(), Subjects.you()),
                        ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK, new CardAllOfPredicate(List.of(
                                        new CardIsPermanentPredicate(),
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                                        new CardMaxManaValuePredicate(3)))), Integer.MAX_VALUE,
                                "nonland permanent cards with mana value 3 or less to put onto the battlefield"),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new ShuffleLibraryEffect(Subjects.you())),
                "\u22128: Look at the top X cards of your library, where X is your life total. You may put any number of nonland permanent cards with mana value 3 or less from among them onto the battlefield. Then shuffle."
        ));
    }
}
