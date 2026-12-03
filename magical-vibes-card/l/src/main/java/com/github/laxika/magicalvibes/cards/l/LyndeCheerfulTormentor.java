package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MIC", collectorNumber = "38")
@CardRegistration(set = "MIC", collectorNumber = "76")
public class LyndeCheerfulTormentor extends Card {

    public LyndeCheerfulTormentor() {
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(
                                Triggers.NONTOKEN,
                                new PermanentHasSubtypePredicate(CardSubtype.CURSE))),
                        ObjectRelation.YOU_OWN),
                RegisterDelayedStepTriggerEffect.aboutCardAtNext(Triggers.endStep(ActivePlayer.ANY),
                        Subjects.triggeringCards(),
                        new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards())
                                .underControlOf(Subjects.you())
                                .attachedTo(Subjects.you())));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(
                        SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1,
                                                Subjects.attachedToPlayers(Subjects.you(),
                                                        new PermanentHasSubtypePredicate(CardSubtype.CURSE)),
                                                "a Curse attached to you")
                                        .keptApart(),
                                ChoosePlayerEffect.opponent(),
                                AttachSourceEquipmentToTargetCreatureEffect.toPlayer(
                                        Subjects.thisWay(StepKind.CHOOSE_APART),
                                        Subjects.playersThisWay(StepKind.CHOOSE)),
                                new ConditionalEffect(new HappenedThisWay(StepKind.ATTACH), new DrawCardEffect(2))),
                        "Attach a Curse attached to you to an opponent and draw two cards?"));
    }
}
