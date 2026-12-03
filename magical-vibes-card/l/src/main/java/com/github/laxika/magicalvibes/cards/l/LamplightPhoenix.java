package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceCardFromExileToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "137")
@CardRegistration(set = "MKM", collectorNumber = "406")
public class LamplightPhoenix extends Card {

    public LamplightPhoenix() {
        // "Exile it and collect evidence 4" is one choice (CR 118.12): offered only while this card is still the one
        // in the graveyard and its other cards can make the evidence, which it can't be (its ruling). The evidence is
        // collected first, then the card exiled; nothing can act between the two.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                new ConditionalEffect(new SourceCardInGraveyard(), new MayEffect(
                        new CollectEvidenceEffect(4).otherThanThisCard(),
                        "Exile Lamplight Phoenix and collect evidence 4?")),
                new ConditionalEffect(HappenedThisWay.collectedEvidence(), SequenceEffect.of(
                        ExileGraveyardCardsEffect.cards(Subjects.sourceCard()),
                        new ReturnSourceCardFromExileToBattlefieldEffect(true))));
    }
}
