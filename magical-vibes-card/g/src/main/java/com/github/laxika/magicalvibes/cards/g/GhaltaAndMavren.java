package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "225")
@CardRegistration(set = "MOM", collectorNumber = "307")
@CardRegistration(set = "MOM", collectorNumber = "386")
public class GhaltaAndMavren extends Card {

    private static final String DINOSAUR_MODE =
            "Create a tapped and attacking X/X green Dinosaur creature token with trample.";
    private static final String VAMPIRE_MODE =
            "Create X 1/1 white Vampire creature tokens with lifelink.";

    public GhaltaAndMavren() {
        PermanentAllOfPredicate otherAttackingCreatures = new PermanentAllOfPredicate(List.of(
                new PermanentIsAttackingPredicate(),
                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())));
        GreatestPowerAmongControlled greatestOtherAttackingPower =
                new GreatestPowerAmongControlled(otherAttackingCreatures);
        PermanentCount otherAttackers = new PermanentCount(
                new PermanentIsAttackingPredicate(), CountScope.CONTROLLER, true);

        CreateTokenEffect dinosaur =
                CreateTokenEffect.creature("Dinosaur", greatestOtherAttackingPower, CardColor.GREEN,
                        CardSubtype.DINOSAUR)
                        .withKeywords(Keyword.TRAMPLE).tappedAndAttacking();
        CreateTokenEffect vampire = CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                .withAmount(otherAttackers).withKeywords(Keyword.LIFELINK);

        addTrigger(Triggers.youAttack(), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(DINOSAUR_MODE, dinosaur),
                new ChooseOneEffect.ChooseOneOption(VAMPIRE_MODE, vampire)))));
    }
}
