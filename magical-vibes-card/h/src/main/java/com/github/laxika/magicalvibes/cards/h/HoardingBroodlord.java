package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSpellCastingAbilityToSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "110")
@CardRegistration(set = "MOM", collectorNumber = "360")
public class HoardingBroodlord extends Card {

    public HoardingBroodlord() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(null, LibrarySearchDestination.KEEP_IN_LIBRARY, null, false),
                ExileCardsEffect.cardsWithSource(Subjects.foundThisWay())
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK),
                new ShuffleLibraryEffect(false),
                AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE)));
        addStaticEffect(GrantSpellCastingAbilityToSpellsEffect.fromZone(
                Keyword.CONVOKE, null, Zone.EXILE));
    }
}
