package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "FRF", collectorNumber = "59")
public class WriteIntoBeing extends Card {

    public WriteIntoBeing() {
        CardSubject lookedAt = Subjects.cardsThisWay(StepKind.LOOK);
        String prompt = "Choose one of these cards to manifest. Put the other on the top or bottom of your library.";
        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()));
        addSpellEffect(ChooseCardEffect.oneOf(lookedAt, "one of those cards").pickingInWholeList(prompt, prompt));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).manifested());
        // There is no other card when only one was looked at or neither could be manifested.
        addSpellEffect(new ConditionalEffect(
                new AllOf(List.of(new HappenedThisWay(StepKind.LOOK, 2), new HappenedThisWay(StepKind.MANIFEST))),
                new MayEffect(PutCardsIntoLibraryEffect.onBottom(lookedAt),
                        "Put the other card on the bottom of your library? Otherwise it stays on top.")));
    }
}
