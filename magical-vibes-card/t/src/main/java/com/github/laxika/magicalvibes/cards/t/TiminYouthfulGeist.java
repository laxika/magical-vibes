package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "VOC", collectorNumber = "16")
@CardRegistration(set = "VOC", collectorNumber = "54")
public class TiminYouthfulGeist extends Card {

    private static final String PARTNER_NAME = "Rhoda, Geist Avenger";

    public TiminYouthfulGeist() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player"))
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                        new SearchLibraryEffect(new CardNamedPredicate(PARTNER_NAME))
                        .searchedBy(Subjects.targetPlayer()),
                        "Have target player put " + PARTNER_NAME + " into their hand from their library?",
                        null,
                        MayChoicePlayer.TARGET_PLAYER));

        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.ANY),
                        new TapPermanentsEffect(Subjects.target()));
    }
}
