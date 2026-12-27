package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "C20", collectorNumber = "2")
public class HaldanAvidArcanist extends Card {

    private static final String PARTNER_NAME = "Pako, Arcane Retriever";

    public HaldanAvidArcanist() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate(PARTNER_NAME))
                        .searchedBy(Subjects.targetPlayer()),
                "Have target player put Pako, Arcane Retriever into their hand from their library?",
                null,
                MayChoicePlayer.TARGET_PLAYER));
        // "Play lands and cast noncreature spells": a creature land is only ever played (CR 305.9).
        addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.forFetchCounters(
                        true, new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.LAND),
                                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))))
                .withManaAsThoughAnyColor());
    }
}
