package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AssignNoCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TOR", collectorNumber = "54")
@CardRegistration(set = "PHUK", collectorNumber = "40")
@CardRegistration(set = "PHUK", collectorNumber = "41")
@CardRegistration(set = "PHUK", collectorNumber = "53")
public class CarrionRats extends Card {

    public CarrionRats() {
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE,
                EachPlayerMayEffect.of(
                        Subjects.matching(Subjects.eachPlayer(),
                                new PlayerHasCardsInZoneAtLeastPredicate(Zone.GRAVEYARD, 1)),
                        "Exile a card from your graveyard? If you do, this creature assigns no combat damage this turn.",
                        players -> SequenceEffect.of(
                                ChooseCardEffect.exactly(Subjects.cardsInGraveyards(players, null), 1,
                                        "a card to exile").eachChooses(players),
                                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                                new AssignNoCombatDamageEffect())));
    }
}
