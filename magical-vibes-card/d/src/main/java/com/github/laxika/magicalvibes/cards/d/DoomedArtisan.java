package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C19", collectorNumber = "3")
public class DoomedArtisan extends Card {

    public DoomedArtisan() {
        PermanentHasSubtypePredicate sculpture = new PermanentHasSubtypePredicate(CardSubtype.SCULPTURE);
        PermanentCount sculpturesYouControl = new PermanentCount(sculpture, CountScope.CONTROLLER);

        // Sculptures you control can't attack or block.
        addStaticEffect(new MatchingCreaturesCantAttackOrBlockEffect(
                new PermanentAllOfPredicate(List.of(
                        new PermanentControlledBySourceControllerPredicate(), sculpture))));

        // At the beginning of your end step, create a Sculpture whose P/T equal the number of
        // Sculptures you control.
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                CreateTokenEffect.colorlessCreature("Sculpture", 0, 0, CardSubtype.SCULPTURE)
                        .withTypes(CardType.ARTIFACT)
                        .withAbilities(List.of(StaticAbility.of(new SetPowerToughnessToAmountEffect(sculpturesYouControl, sculpturesYouControl)))));
    }
}
