package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;

import java.util.List;

@CardRegistration(set = "TDC", collectorNumber = "40")
@CardRegistration(set = "TDC", collectorNumber = "80")
public class WillOfTheJeskai extends Card {

    public WillOfTheJeskai() {
        addSpellEffect(ChooseOneEffect.oneOrMoreWhen(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Each player may discard their hand and draw five cards",
                        EachPlayerMayEffect.of(
                                Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                                "Discard your hand and draw five cards?",
                                players -> SequenceEffect.oneAction(new DiscardHandEffect(players),
                                        new DrawCardEffect(5, players)))),
                new ChooseOneEffect.ChooseOneOption(
                        "Each instant and sorcery card in your graveyard gains flashback until end of turn",
                        GrantAbilityToGraveyardCardsEffect.flashback(Subjects.cardsInYourGraveyard(
                                CardPredicateUtils.instantOrSorcery())))
        ), new ControlledCommanderAsCast()));
    }
}
