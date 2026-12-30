package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "66")
@CardRegistration(set = "ME2", collectorNumber = "46")
public class DreamsOfTheDead extends Card {

    public DreamsOfTheDead() {
        // {1}{U}: Return target white or black creature card from your graveyard to the battlefield.
        // That creature gains "Cumulative upkeep {2}." If the creature would leave the battlefield,
        // exile it instead of putting it anywhere else.
        addActivatedAbility(new ActivatedAbility(
                false, "{1}{U}",
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardAnyOfPredicate(List.of(
                                new CardColorPredicate(CardColor.WHITE),
                                new CardColorPredicate(CardColor.BLACK)))))),
                        new GrantEffectToTargetEffect(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                                new CumulativeUpkeepEffect("{2}")), Duration.PERMANENT, false, Subjects.returned()),
                        new ExileIfItWouldLeaveEffect(Subjects.returned())),
                "{1}{U}: Return target white or black creature card from your graveyard to the battlefield. "
                        + "That creature gains \"Cumulative upkeep {2}.\" If the creature would leave the "
                        + "battlefield, exile it instead of putting it anywhere else."
        ));
    }
}
