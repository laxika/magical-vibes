package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "14")
@CardRegistration(set = "SOC", collectorNumber = "64")
public class ForumFilibuster extends Card {

    public ForumFilibuster() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), CreateTokenThenEffect.aboutThatToken(
                CreateTokenEffect.creature("Inkling", 2, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.INKLING)
                        .withKeywords(Keyword.FLYING),
                new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                        new CardAnyOfPredicate(List.of(
                                new CardIsAuraPredicate(),
                                new CardSubtypePredicate(CardSubtype.EQUIPMENT))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .underControlOf(Subjects.you())
                        .attachedTo(Subjects.triggering())));
    }
}
