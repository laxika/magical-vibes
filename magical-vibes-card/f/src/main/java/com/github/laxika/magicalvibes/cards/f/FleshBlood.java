package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;

/**
 * Flesh // Blood — a split card with fuse.
 * <p>
 * Flesh {3}{B}{G}: Exile target creature card from a graveyard. Put X +1/+1 counters on target
 * creature, where X is the power of the card you exiled.
 * Blood {R}{G}: Target creature you control deals damage equal to its power to any target.
 * Fuse {3}{B}{G}{R}{G}: cast both halves as one spell, resolving Flesh and then Blood (CR 702.102d).
 * <p>
 * The caster chooses which half (or both) before the spell goes on the stack (CR 709.3), so the
 * three choices are modelled as the modes of one {@link ChooseOneEffect}, each carrying its own
 * total mana cost — the fuse mode's is the two halves combined (CR 702.102c). Every mode declares
 * one target filter per target it takes.
 * <p>
 * Flesh is an exile step that reads the graveyard card chosen for its target group (declared by the
 * mode's filter), then a counter step whose X is the power that card had as it last existed in the
 * graveyard ({@link AmountThisWay#exiledPower()}): a graveyard target that became illegal exiles
 * nothing, so X is 0, and an illegal creature target still leaves the card exiled (CR 608.2b).
 * <p>
 * Each half is one effect, Flesh a sequence of its two steps, because the modal unwrap binds the mode's
 * effects to its filters positionally, and only a bound effect whose {@code targetSpec()} admits players
 * makes a position player-targetable: the fused mode's Blood sits at the any-target position. The steps
 * read their real groups from their declared group indices, so the declaration order is free.
 */
@CardRegistration(set = "DGM", collectorNumber = "128")
public class FleshBlood extends Card {

    public FleshBlood() {
        setAllowSharedTargets(true);

        TargetFilter creatureCardInGraveyard = new GraveyardCardPredicateTargetFilter(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.ALL_GRAVEYARDS);
        TargetFilter creature = new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature");
        TargetFilter controlledCreature = new ControlledPermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature you control");
        TargetFilter anyTarget = new AnyTargetPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate(),
                        new PermanentIsBattlePredicate()
                )),
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be any target");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Flesh — Exile target creature card from a graveyard, then put that many +1/+1 counters on target creature",
                        List.<CardEffect>of(flesh(1)),
                        List.of(creatureCardInGraveyard, creature)
                ).withManaCost("{3}{B}{G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Blood — Target creature you control deals damage equal to its power to any target",
                        List.<CardEffect>of(DealDamageEffect.toAnyTargetInGroup(new SourcePower(), 0)
                                .dealtBy(Subjects.target(1))),
                        List.of(anyTarget, controlledCreature)
                ).withManaCost("{R}{G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Fuse — Flesh and then Blood",
                        List.<CardEffect>of(
                                flesh(2),
                                DealDamageEffect.toAnyTargetInGroup(new SourcePower(), 1).dealtBy(Subjects.target(3))),
                        List.of(creatureCardInGraveyard, anyTarget, creature, controlledCreature)
                ).withManaCost("{3}{B}{G}{R}{G}")
        )));
    }

    /**
     * "Exile target creature card from a graveyard. Put X +1/+1 counters on target creature, where X is the power of
     * the card you exiled": the graveyard card is target group 0, the creature {@code creatureGroup}.
     */
    private static CardEffect flesh(int creatureGroup) {
        return SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.targetCardDeclaredElsewhere(
                        0, new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.ALL_GRAVEYARDS)),
                new PutCountersEffect(Subjects.target(creatureGroup), CounterType.PLUS_ONE_PLUS_ONE,
                        AmountThisWay.exiledPower()));
    }
}
