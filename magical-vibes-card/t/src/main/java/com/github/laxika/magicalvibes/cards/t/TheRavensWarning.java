package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.LookAtHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "KHM", collectorNumber = "227")
public class TheRavensWarning extends Card {

    public TheRavensWarning() {
        addTrigger(Triggers.chapter(1),
                CreateTokenEffect.creature("Bird", 1, 1, CardColor.BLUE, CardSubtype.BIRD).withKeywords(Keyword.FLYING),
                new GainLifeEffect(2));

        addTrigger(Triggers.chapter(2), new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(
                Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentHasKeywordPredicate(Keyword.FLYING)), new LookAtHandEffect(), new DrawCardEffect(1))));

        addTrigger(Triggers.chapter(3),
                ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), null), 1,
                        "a card you own from outside the game"),
                PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
