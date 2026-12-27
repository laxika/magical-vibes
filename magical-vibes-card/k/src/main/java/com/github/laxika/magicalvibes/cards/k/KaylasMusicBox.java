package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "BRC", collectorNumber = "15")
@CardRegistration(set = "BRC", collectorNumber = "62")
public class KaylasMusicBox extends Card {

    public KaylasMusicBox() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}",
                List.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                        ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.LOOK))
                                .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK)),
                "{W}, {T}: Look at the top card of your library, then exile it face down."
        ));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(AllowPlayCardsFromExileEffect.thisTurn(Subjects.exiledWithSource(Subjects.you()))
                        .alsoCardsExiledLaterThisTurn()),
                "{T}: Until end of turn, you may play cards you own exiled with Kayla's Music Box."
        ));
    }
}
