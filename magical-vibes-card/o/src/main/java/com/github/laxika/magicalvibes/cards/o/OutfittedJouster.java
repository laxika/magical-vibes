package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.SourceHasAtLeastAttachedEquipment;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YWOE", collectorNumber = "22")
public class OutfittedJouster extends Card {

    public OutfittedJouster() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ConjureCardsEffect.eachOf(List.of(
                        new DraftFromSpellbookEffect.SpellbookCard("ELD", "202"),
                        new DraftFromSpellbookEffect.SpellbookCard("M15", "213")), ConjureDestination.ontoBattlefield()),
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.createdThisResolution(), Subjects.source())));

        addStaticEffect(new ConditionalEffect(
                new SourceHasAtLeastAttachedEquipment(1),
                PreventDamageEffect.to(Subjects.source()).andThen(new QueueReflexiveAbilityEffect(
                        new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                                new PermanentAttachedToSourcePermanentPredicate())), Subjects.you())))));
    }
}
