package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "26")
@CardRegistration(set = "KHM", collectorNumber = "339")
public class RuneforgeChampion extends Card {

    public RuneforgeChampion() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(
                        new CardSubtypePredicate(CardSubtype.RUNE)).andOrIn(Zone.GRAVEYARD),
                "Search your library and/or graveyard for a Rune card?"));
        addStaticEffect(new AlternativeCostForSpellsEffect(
                "{1}", new CardSubtypePredicate(CardSubtype.RUNE)));
    }
}
