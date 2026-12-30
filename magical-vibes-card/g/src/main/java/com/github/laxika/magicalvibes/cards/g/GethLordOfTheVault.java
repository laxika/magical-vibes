package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "SOM", collectorNumber = "64")
@CardRegistration(set = "2XM", collectorNumber = "94")
@CardRegistration(set = "C19", collectorNumber = "114")
@CardRegistration(set = "BRC", collectorNumber = "107")
public class GethLordOfTheVault extends Card {

    public GethLordOfTheVault() {
        CardSubject.TargetGraveyardCards target = Subjects.targetCard(new CardAllOfPredicate(List.of(
                new CardAnyOfPredicate(List.of(new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE))),
                new CardManaValueEqualsXPredicate())), GraveyardSearchScope.OPPONENT_GRAVEYARD);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{X}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(target).underControlOf(Subjects.you()).enteringTapped(),
                        new MillEffect(new XValue(), Subjects.ownersOf(target))),
                "{X}{B}: Put target artifact or creature card with mana value X from an opponent's graveyard onto the battlefield under your control tapped. Then that player mills X cards."
        ));
    }
}
