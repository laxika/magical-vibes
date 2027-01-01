package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlightEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class GrubNotoriousAuntie extends Card {

    public GrubNotoriousAuntie() {
        addTrigger(Triggers.attacks(), new MayEffect(
                new BlightEffect(1, CreateTokenCopyOfTargetPermanentEffect.of(Subjects.thisWay(StepKind.CHOOSE))
                        .tappedAndAttacking().sacrificedAtNextEndStep()),
                "Blight 1 to create a tapped and attacking token copy of that creature?"));

        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{B}", new TransformSelfEffect()).withPrompt("Pay {B} to transform Grub?"));
    }
}
