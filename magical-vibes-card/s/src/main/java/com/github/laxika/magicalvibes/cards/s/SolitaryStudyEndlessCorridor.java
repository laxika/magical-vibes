package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDSK", collectorNumber = "4")
public class SolitaryStudyEndlessCorridor extends Card {

    public SolitaryStudyEndlessCorridor() {
        setRoomDoorManaCosts(List.of("{1}{W}", "{1}{W}"));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Solitary Study", List.of())
                        .withManaCost("{1}{W}"),
                new ChooseOneEffect.ChooseOneOption("Endless Corridor", List.of())
                        .withManaCost("{1}{W}")
        )));

        addStaticEffect(new ConditionalEffect(
                new SourceRoomDoorUnlocked(0),
                new StaticBoostEffect(1, 0, Subjects.creaturesYouControl())));

        var creatureYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate()));
        GrantKeywordEffect firstStrike = new GrantKeywordEffect(
                Keyword.FIRST_STRIKE, Subjects.target(), creatureYouControl);
        addTrigger(Triggers.doorUnlocked(1),
                SequenceEffect.of(
                        ConjureCardsEffect.duplicateOf(Subjects.source(), ConjureDestination.intoHand()),
                        new QueueReflexiveAbilityEffect(firstStrike)));
    }
}
