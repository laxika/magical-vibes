package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetOfTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySingleCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "512")
public class LokiGodOfLies extends Card {

    public LokiGodOfLies() {
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryTargetsOnlySingleCreaturePredicate()),
                GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allPermanents(),
                        new PermanentIsTargetOfTriggeringSpellPredicate()), Duration.UNTIL_END_OF_TURN),
                new ConditionalEffect(new ControllerTurn(), SequenceEffect.of(
                        new UntapPermanentsEffect(Subjects.thisWay(StepKind.GAIN_CONTROL)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.thisWay(StepKind.GAIN_CONTROL)))));
    }
}
