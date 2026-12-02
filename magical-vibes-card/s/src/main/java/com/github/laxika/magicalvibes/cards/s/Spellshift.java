package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import java.util.List;
import java.util.Set;

import static com.github.laxika.magicalvibes.model.effect.Subjects.controllerOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.revealedThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetSpell;

@CardRegistration(set = "PLC", collectorNumber = "47")
public class Spellshift extends Card {

    public Spellshift() {
        // "Its controller" is the countered spell's controller as it last existed on the stack (CR 608.2h).
        PlayerSubject itsController = controllerOf(targetSpell());
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));
        target(new StackEntryPredicateTargetFilter(
                new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                "Target must be an instant or sorcery spell."));
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new RevealCardsFromTopUntilEffect(itsController, instantOrSorcery));
        addSpellEffect(CastCardEffect.of(revealedThisWay(instantOrSorcery)).withoutPayingItsManaCost()
                .castBy(itsController));
        addSpellEffect(new ShuffleLibraryEffect(itsController));
    }
}
