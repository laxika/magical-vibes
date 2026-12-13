package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.DidntActivateLoyaltyAbilityThisTurn;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MakeCreatureUnblockableEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "273")
public class KioraOfSaltAndSand extends Card {

    public KioraOfSaltAndSand() {
        // Whenever you attack, if you've activated a loyalty ability this turn,
        // untap target attacking creature. It can't be blocked this turn.
        target(TargetFilters.attackingCreature()).addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new DidntActivateLoyaltyAbilityThisTurn())),
                new UntapPermanentsEffect(Subjects.target()),
                new MakeCreatureUnblockableEffect());

        // Planeswalkers you control have "[−8]: Create an 8/8 blue Leviathan creature token with hexproof."
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -8,
                        List.of(new CreateTokenEffect("Leviathan", 8, 8, CardColor.BLUE,
                                List.of(CardSubtype.LEVIATHAN), Set.of(Keyword.HEXPROOF), Set.of())),
                        "−8: Create an 8/8 blue Leviathan creature token with hexproof."),
                Subjects.permanentsYouControl(),
                new PermanentIsPlaneswalkerPredicate()));
    }
}
