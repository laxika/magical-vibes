package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "GTC", collectorNumber = "154")
@CardRegistration(set = "GK1", collectorNumber = "11")
public class DimirCharm extends Card {

    public DimirCharm() {
        // Choose one —
        // • Counter target sorcery spell.
        // • Destroy target creature with power 2 or less.
        // • Look at the top three cards of target player's library. Put one back and the rest into
        //   that player's graveyard.
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Counter target sorcery spell",
                        new CounterSpellEffect(),
                        new StackEntryPredicateTargetFilter(
                                new StackEntryTypeInPredicate(Set.of(StackEntryType.SORCERY_SPELL)),
                                "Target must be a sorcery spell.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target creature with power 2 or less",
                        new DestroyTargetPermanentEffect(),
                        new PermanentPredicateTargetFilter(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentPowerAtMostPredicate(2))),
                                "Target must be a creature with power 2 or less.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Look at the top three cards of target player's library. Put one back and the rest into that player's graveyard",
                        List.of(
                                new DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.player())),
                                LookAtTopCardsOfTargetLibraryEffect
                                        .lookingAt(3, Subjects.targetPlayerDeclaredElsewhere()),
                                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                                        .pickingInSearchWindow("Put one of these cards back on top of {owner}'s "
                                                + "library. The rest will be put into that player's graveyard."),
                                PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE))
                                        .arrangedBy(Subjects.you()),
                                new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.LOOK))),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.ANY),
                                "Target must be a player"))
        )));
    }
}
