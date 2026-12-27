package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MID", collectorNumber = "250")
@CardRegistration(set = "DBL", collectorNumber = "250")
public class WakeToSlaughter extends Card {

    public WakeToSlaughter() {
        var creatureCard = new CardTypePredicate(CardType.CREATURE);
        CardSubject targets = Subjects.targetGraveyardCards(creatureCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2);
        target(new GraveyardCardPredicateTargetFilter(creatureCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 2);
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(ChooseCardEffect.oneOf(targets, "a creature card to return to its owner's hand; the other returns "
                + "to the battlefield with haste").by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.except(targets, Subjects.cardsThisWay(StepKind.CHOOSE)))
                .enteringWith(new GrantKeywordEffect(Keyword.HASTE, Subjects.target(), Duration.PERMANENT)));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                new ExileTargetPermanentEffect(Subjects.returnedThisResolution())));
        addCastingOption(new FlashbackCast("{4}{B}{R}"));
    }
}
