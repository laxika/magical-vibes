package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ARN", collectorNumber = "5")
public class Jihad extends Card {

    private static final PermanentAllOfPredicate NONTOKEN_PERMANENT_OF_CHOSEN_COLOR =
            new PermanentAllOfPredicate(List.of(
                    new PermanentHasSourceChosenColorPredicate(),
                    new PermanentNotPredicate(new PermanentIsTokenPredicate())));

    public Jihad() {
        // As this enchantment enters, choose a color and an opponent.
        addStaticEffect(ChoosePlayerOnEnterEffect.opponent());
        addStaticEffect(new ChooseColorOnEnterEffect());

        // White creatures get +2/+1 while the chosen player controls a matching nontoken permanent.
        // In the two-player engine, the chosen player is the single opponent.
        addStaticEffect(new ConditionalEffect(
                new PlayerMeets(CountScope.CHOSEN_PLAYER, false, new ControlsPermanent(NONTOKEN_PERMANENT_OF_CHOSEN_COLOR)),
                new StaticBoostEffect(2, 1, Subjects.allCreatures(),
                        new PermanentColorInPredicate(Set.of(CardColor.WHITE)))));

        // When the chosen player controls no matching nontoken permanent, sacrifice Jihad.
        // The count is layer-aware, so a color granted by another static effect (Painter's Servant)
        // counts toward the chosen player's matching permanents.
        addTrigger(Triggers.battlefieldHasAtMost(0, new PermanentAllOfPredicate(List.of(
                        NONTOKEN_PERMANENT_OF_CHOSEN_COLOR,
                        new PermanentControlledBySourceChosenPlayerPredicate()))),
                new SacrificeSelfEffect());
    }
}
