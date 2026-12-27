package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "M20", collectorNumber = "113")
@CardRegistration(set = "SLD", collectorNumber = "1520")
@CardRegistration(set = "SLD", collectorNumber = "1997")
public class SchemingSymmetry extends Card {

    public SchemingSymmetry() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player."), 2, 2)
                .addSpellEffect(new SearchLibraryEffect(null, LibrarySearchDestination.TOP_OF_LIBRARY)
                        .searchedBy(Subjects.targetPlayer()));
    }
}
