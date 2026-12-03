package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ALA", collectorNumber = "218")
@CardRegistration(set = "HOP", collectorNumber = "124")
@CardRegistration(set = "MD1", collectorNumber = "21")
@CardRegistration(set = "MMA", collectorNumber = "213")
@CardRegistration(set = "EMA", collectorNumber = "231")
@CardRegistration(set = "HA5", collectorNumber = "25")
@CardRegistration(set = "MB2", collectorNumber = "230")
@CardRegistration(set = "BRC", collectorNumber = "157")
public class RelicOfProgenitus extends Card {

    public RelicOfProgenitus() {
        // {T}: Target player exiles a card from their graveyard.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.targetPlayer(), null),
                                "a card to exile").by(Subjects.targetPlayerDeclaredElsewhere()),
                        ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "{T}: Target player exiles a card from their graveyard."
        ));

        // {1}, Exile Relic of Progenitus: Exile all graveyards. Draw a card.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new ExileSelfCost(),
                        new ExileGraveyardCardsEffect(GraveyardExileScope.ALL_PLAYERS),
                        new DrawCardEffect(1)
                ),
                "{1}, Exile Relic of Progenitus: Exile all graveyards. Draw a card."
        ));
    }
}
