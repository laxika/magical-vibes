package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.effect.AdditionalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "67")
public class MirrorRoomFracturedRealm extends Card {

    public MirrorRoomFracturedRealm() {
        setRoomDoorManaCosts(List.of("{2}{U}", "{5}{U}{U}"));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Mirror Room", List.of())
                        .withManaCost("{2}{U}"),
                new ChooseOneEffect.ChooseOneOption("Fractured Realm", List.of())
                        .withManaCost("{5}{U}{U}")
        )));

        target(TargetFilters.creatureYouControl()).addTrigger(Triggers.doorUnlocked(0),
                CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                        .except(CopyExceptions.withSubtypes(CardSubtype.REFLECTION)));

        addStaticEffect(new AdditionalTriggeredAbilityEffect(
                        new PermanentTruePredicate(), new SourceRoomDoorUnlocked(1), true, false));
    }
}
