package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceDownEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceUpCopyEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "90")
@CardRegistration(set = "A25", collectorNumber = "77")
@CardRegistration(set = "TSR", collectorNumber = "97")
@CardRegistration(set = "C19", collectorNumber = "101")
public class VesuvanShapeshifter extends Card {

    public VesuvanShapeshifter() {
        TurnFaceDownEffect turnFaceDown = TurnFaceDownEffect.self();
        MayEffect turnFaceDownMay = new MayEffect(turnFaceDown, "Turn this creature face down?");
        TurnFaceUpCopyEffect turnFaceUpCopy = new TurnFaceUpCopyEffect(
                new PermanentIsCreaturePredicate(),
                List.of(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), turnFaceDownMay)));

        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withAbilities(StaticAbility.of(turnFaceUpCopy),
                        new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), turnFaceDownMay))));
        addStaticEffect(turnFaceUpCopy);
        addMorph("{1}{U}");
    }
}
