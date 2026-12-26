package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "CHR", collectorNumber = "8")
@CardRegistration(set = "5ED", collectorNumber = "40")
@CardRegistration(set = "LEG", collectorNumber = "23")
@CardRegistration(set = "ME3", collectorNumber = "15")
public class IvoryGuardians extends Card {

    public IvoryGuardians() {
        // Protection from red.
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.RED)));

        // Creatures named Ivory Guardians get +1/+1 as long as an opponent controls a nontoken red permanent.
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(new ControlsPermanent(new PermanentAllOfPredicate(List.of(
                        new PermanentColorInPredicate(Set.of(CardColor.RED)),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()))))),
                new StaticBoostEffect(1, 1, Subjects.allCreatures(),
                        new PermanentNamedPredicate("Ivory Guardians"))));
    }
}
