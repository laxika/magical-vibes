package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FDN", collectorNumber = "176")
@CardRegistration(set = "FDN", collectorNumber = "359")
@CardRegistration(set = "FDN", collectorNumber = "419")
@CardRegistration(set = "WAR", collectorNumber = "97")
@CardRegistration(set = "SLD", collectorNumber = "510")
@CardRegistration(set = "RVR", collectorNumber = "80")
public class LilianaDreadhordeGeneral extends Card {

    public LilianaDreadhordeGeneral() {
        addTrigger(Triggers.creatureDies(ObjectRelation.YOU_CONTROL), new DrawCardEffect(1));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new CreateTokenEffect("Zombie", 2, 2, CardColor.BLACK,
                        List.of(CardSubtype.ZOMBIE), Set.of(), Set.of())),
                "+1: Create a 2/2 black Zombie creature token."
        ));

        addActivatedAbility(new ActivatedAbility(
                -4,
                List.of(new SacrificePermanentsEffect(
                        2,
                        new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate())),
                        Subjects.eachPlayer())),
                "−4: Each player sacrifices two creatures of their choice."
        ));

        addActivatedAbility(new ActivatedAbility(
                -9,
                List.of(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachOpponent(),
                                Subjects.controlledBy(Subjects.eachOpponent()), "a permanent of each permanent type",
                                ChoosePermanentsEffect.Each.ofCardTypes(List.of(CardType.ARTIFACT, CardType.BATTLE,
                                        CardType.CREATURE, CardType.ENCHANTMENT, CardType.LAND,
                                        CardType.PLANESWALKER))),
                        new SacrificeSelfEffect(Subjects.except(Subjects.controlledBy(Subjects.eachOpponent()),
                                Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachOpponent())),
                "−9: Each opponent chooses a permanent they control of each permanent type and sacrifices the rest."
        ));
    }
}
