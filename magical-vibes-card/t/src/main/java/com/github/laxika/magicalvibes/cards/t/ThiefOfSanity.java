package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GRN", collectorNumber = "205")
@CardRegistration(set = "OTC", collectorNumber = "243")
public class ThiefOfSanity extends Card {

    public ThiefOfSanity() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(3, Subjects.triggeringPlayer()),
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Exile one card face down. Put the rest into that player's graveyard."),
                ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK),
                AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast()
                        .withAnyManaType(),
                new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.LOOK)));
    }
}
