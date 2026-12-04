package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NCC", collectorNumber = "88")
@CardRegistration(set = "NCC", collectorNumber = "96")
public class SwindlersScheme extends Card {

    public SwindlersScheme() {
        addTrigger(Triggers.opponentCastsSpell().castFrom(Zone.HAND),
                new MayEffect(SequenceEffect.of(
                        new RevealTopCardOfLibraryEffect(Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.toACard(StepKind.REVEAL,
                                new CardSharesCardTypeWithTriggeringSpellPredicate()),
                                SequenceEffect.of(
                                        CounterSpellEffect.triggeringSpell(),
                                        CastCardEffect.of(Subjects.revealedThisWay()).withoutPayingItsManaCost()
                                                .castBy(Subjects.triggeringPlayer())))),
                        "Reveal the top card of your library?"));
    }
}
