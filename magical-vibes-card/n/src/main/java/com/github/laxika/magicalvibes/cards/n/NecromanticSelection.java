package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "C14", collectorNumber = "26")
@CardRegistration(set = "TDC", collectorNumber = "189")
@CardRegistration(set = "AFC", collectorNumber = "103")
@CardRegistration(set = "C17", collectorNumber = "117")
@CardRegistration(set = "SCD", collectorNumber = "94")
@CardRegistration(set = "ZNC", collectorNumber = "48")
public class NecromanticSelection extends Card {

    public NecromanticSelection() {
        addSpellEffect(SequenceEffect.of(
                DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate()),
                PutCardsOntoBattlefieldEffect.oneOf(
                        Subjects.inAGraveyard(Subjects.cardsThisWay(
                                StepKind.DESTROY,
                                new CardTypePredicate(CardType.CREATURE))),
                        put -> put.enteringWith(
                                new GrantColorEffect(CardColor.BLACK, Subjects.target()),
                                new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.target()))),
                new ExileSpellEffect()));
    }
}
