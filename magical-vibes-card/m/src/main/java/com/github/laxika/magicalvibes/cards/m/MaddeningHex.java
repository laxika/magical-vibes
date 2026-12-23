package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.stream.IntStream;

@CardRegistration(set = "SPG", collectorNumber = "70")
@CardRegistration(set = "AFC", collectorNumber = "32")
@CardRegistration(set = "MB2", collectorNumber = "195")
public class MaddeningHex extends Card {

    public MaddeningHex() {
        RollDiceEffect roll = new RollDiceEffect(6, IntStream.rangeClosed(1, 6)
                .<CardEffect>mapToObj(result -> SequenceEffect.of(
                        DealDamageEffect.to(Subjects.triggeringPlayer(), result),
                        new ChoosePlayerAtRandomEffect(
                                Subjects.except(Subjects.eachOpponent(), Subjects.enchantedPlayer()))
                                .thatCanHost(Subjects.source()),
                        AttachSourceEquipmentToTargetCreatureEffect.toPlayer(Subjects.source(),
                                Subjects.playersThisWay(StepKind.CHOOSE))))
                .toList());

        addTrigger(Triggers.playerCastsSpell()
                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))
                        .withStackEntryFilter(new StackEntryControlledByEnchantedPlayerPredicate()),
                roll);
    }
}
