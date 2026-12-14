package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DOM", collectorNumber = "59")
@CardRegistration(set = "C21", collectorNumber = "124")
public class NaruMehaMasterWizard extends Card {

    public NaruMehaMasterWizard() {
        // Flash — auto-loaded from Scryfall

        // When Naru Meha, Master Wizard enters, copy target instant or sorcery spell you control.
        // You may choose new targets for the copy.
        addTrigger(Triggers.enters(ObjectRelation.THIS), CopySpellOrAbilityEffect.target(
                new StackEntryAllOfPredicate(List.of(
                        new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                        new StackEntryControlledByPredicate()
                ))
        ));

        // Other Wizards you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(
                1, 1,
                Subjects.otherCreaturesYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.WIZARD))
        ));
    }
}
