package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "TOR", collectorNumber = "98")
public class FlamingGambit extends Card {

    public FlamingGambit() {
        XValue damage = new XValue();
        DealDamageEffect playerDamage =
                DealDamageEffect.toTargetPlayerOrPlaneswalker(damage);

        PlayerSubject thatPlayer = Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(),
                Subjects.controllerOf(Subjects.target()));

        addCastingOption(new FlashbackCast("{X}{R}{R}"));
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.targetPlayer(new ControlsPermanent(new PermanentIsCreaturePredicate())),
                playerDamage,
                new MayEffect(
                        SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1,
                                        Subjects.controlledBy(thatPlayer, new PermanentIsCreaturePredicate()),
                                        "a creature you control for Flaming Gambit to deal its damage to").chosenBy(thatPlayer),
                                DealDamageEffect.to(Subjects.thisWay(StepKind.CHOOSE), damage)),
                        "Have Flaming Gambit deal its damage to a creature instead?",
                        playerDamage,
                        MayChoicePlayer.TARGET_PLAYER_OR_PERMANENT_CONTROLLER)));
    }
}
