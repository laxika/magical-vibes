package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MKM", collectorNumber = "190")
public class BreakOut extends Card {

    public BreakOut() {
        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(6, Subjects.you()));
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK,
                new CardTypePredicate(CardType.CREATURE)), 1, "a creature card to reveal").revealing());
        addSpellEffect(new ConditionalEffect(HappenedThisWay.toACard(StepKind.CHOOSE, new CardMaxManaValuePredicate(2)),
                new MayEffect(SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution())),
                        "Put the revealed card onto the battlefield with haste?")));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.LOOK)));
    }
}
