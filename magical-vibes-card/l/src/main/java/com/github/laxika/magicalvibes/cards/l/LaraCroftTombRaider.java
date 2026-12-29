package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.Raid;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1501")
public class LaraCroftTombRaider extends Card {

    public LaraCroftTombRaider() {
        CardPredicate legendaryArtifactOrLand = new CardAllOfPredicate(List.of(
                new CardSupertypePredicate(CardSupertype.LEGENDARY),
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.LAND))
        )));
        addTrigger(Triggers.attacks(),
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(legendaryArtifactOrLand,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.DISCOVERY),
                AllowPlayCardsFromExileEffect.thisTurn(Subjects.exiledCards(
                        new CardHasCounterInExilePredicate(CounterType.DISCOVERY))).withPlayLimit(1));
        addTrigger(Triggers.endOfCombat(),
                TriggerOptions.DEFAULT.withInterveningIf(new Raid()),
                CreateTokenEffect.ofTreasureToken(1));
    }
}
