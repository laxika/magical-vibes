package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TargetGroupMarkerEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BRC", collectorNumber = "11")
@CardRegistration(set = "BRC", collectorNumber = "58")
public class WreckHunter extends Card {

    public WreckHunter() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                // "Choose target player. You create": the target only names whose graveyard is counted.
                new TargetGroupMarkerEffect(),
                CreateTokenEffect.ofPowerstoneToken(
                        new CardsInGraveyard(
                                new CardAllOfPredicate(List.of(
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD))),
                                CountScope.TARGET_PLAYER)));
    }
}
