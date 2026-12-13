package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "242")
public class AjaniUnrelenting extends Card {

    public AjaniUnrelenting() {
        // Whenever you activate a loyalty ability, create a 2/2 colorless Wizard Soldier creature token named Cadet.
        addTrigger(Triggers.youActivateAbility().withKind(AbilityTrigger.AbilityKind.LOYALTY),
                new CreateTokenEffect("Cadet", 2, 2, null,
                        List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()));

        // +1: Creatures you control get +1/+0 and gain haste until end of turn.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(BoostEffect.creaturesYouControl(1, 0),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl())),
                "+1: Creatures you control get +1/+0 and gain haste until end of turn."
        ));

        // −2: Discard your hand, then draw a card for each creature you control.
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(new DiscardHandEffect(),
                        new DrawCardEffect(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER))),
                "−2: Discard your hand, then draw a card for each creature you control."
        ));

        // −3: Ajani deals 4 damage to each creature except for tokens you control.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(DealDamageEffect.toEachCreature(4,
                        new PermanentNotPredicate(new PermanentAllOfPredicate(List.of(
                                new PermanentIsTokenPredicate(),
                                new PermanentControlledBySourceControllerPredicate()))))),
                "−3: Ajani deals 4 damage to each creature except for tokens you control."
        ));
    }
}
