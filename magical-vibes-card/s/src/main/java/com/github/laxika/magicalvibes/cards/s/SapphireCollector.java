package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ConjureCardNamedIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YOTJ", collectorNumber = "13")
public class SapphireCollector extends Card {

    public SapphireCollector() {
        CardNotPredicate noncreatureSpell = new CardNotPredicate(new CardTypePredicate(CardType.CREATURE));
        addTrigger(Triggers.youCastSpell().withFilter(noncreatureSpell).nthThisTurn(2),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE),
                new ConjureCardNamedIntoHandEffect("LEA", "265", false));

        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{U}",
                List.of(GrantAbilityToGraveyardCardsEffect.flashback(Subjects.targetCard(
                        instantOrSorcery, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{2}{U}: Target instant or sorcery card in your graveyard gains flashback until end of turn. "
                        + "The flashback cost is equal to its mana cost.",
                new GraveyardCardPredicateTargetFilter(instantOrSorcery, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
