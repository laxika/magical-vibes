package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFreeCastForNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpecializeKarlachEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "HBG", collectorNumber = "14")
public class KarlachRagingTiefling extends Card {

    public KarlachRagingTiefling() {
        addSpecializeAbility(CardColor.WHITE, CardSubtype.PLAINS);
        addSpecializeAbility(CardColor.BLUE, CardSubtype.ISLAND);
        addSpecializeAbility(CardColor.BLACK, CardSubtype.SWAMP);
        addSpecializeAbility(CardColor.RED, CardSubtype.MOUNTAIN);
        addSpecializeAbility(CardColor.GREEN, CardSubtype.FOREST);
    }

    private void addSpecializeAbility(CardColor color, CardSubtype basicLandType) {
        addActivatedAbility(createSpecializeAbility(color, basicLandType));
        addActivatedAbility(AbilityZones.GRAVEYARD, createSpecializeAbility(color, basicLandType));
    }

    private static ActivatedAbility createSpecializeAbility(CardColor color, CardSubtype basicLandType) {
        CardPredicate discardFilter = new CardAnyOfPredicate(List.of(
                new CardColorPredicate(color), new CardSubtypePredicate(basicLandType)));
        String discardLabel = color.name().toLowerCase() + " card or " + basicLandType.name().toLowerCase();
        return new ActivatedAbility(
                false,
                "{6}",
                List.of(new DiscardCardTypeCost(discardFilter, discardLabel),
                        new SpecializeKarlachEffect(color)),
                "Rage Beyond Death — Specialize {6} (discard a " + discardLabel + ")",
                ActivationTimingRestriction.SORCERY_SPEED);
    }

    public static CardEffect specializedTrigger(CardColor color) {
        return switch (color) {
            case BLACK -> new MayEffect(
                    SequenceEffect.of(
                            new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                            new ConditionalEffect(HappenedThisWay.sacrificed(), SequenceEffect.of(new DrawCardEffect(2),
                                    new LoseLifeEffect(2, Subjects.eachOpponent())))),
                    "Sacrifice a creature?");
            case BLUE -> SequenceEffect.of(
                    new SeekLibraryEffect(1, CardPredicateUtils.instantOrSorceryWithManaValueAtMost(3)),
                    new GrantFreeCastForNextMatchingSpellEffect(
                            new CardIsAmongCardsPredicate(Subjects.cardsThisWay(StepKind.SEEK))));
            case RED -> ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target());
            case GREEN -> BoostEffect.target(4, 4, anotherCreatureYouControl());
            case WHITE -> SequenceEffect.of(
                    new CreateTokenEffect(1, "Knight", 2, 2, CardColor.WHITE,
                            List.of(CardSubtype.KNIGHT), Set.of(), Set.of()),
                    BoostEffect.creaturesYouControl(1, 1),
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl()));
        };
    }

    public static TargetFilter specializedTargetFilter(CardColor color) {
        return switch (color) {
            case RED -> TargetFilters.creatureAnOpponentControls();
            case GREEN -> new ControlledPermanentPredicateTargetFilter(
                    anotherCreatureYouControl(), "Target must be another creature you control");
            default -> null;
        };
    }

    public static void setSpecializedBaseCharacteristics(Card card) {
        card.setSetCode("HBG");
        card.setCollectorNumber("14");
        card.setType(CardType.CREATURE);
        card.setAdditionalTypes(Set.of());
        card.setSupertypes(EnumSet.of(CardSupertype.LEGENDARY));
        card.setSubtypes(List.of(CardSubtype.TIEFLING, CardSubtype.BARBARIAN));
        card.setColor(CardColor.RED);
        card.setColors(List.of(CardColor.RED));
        card.setColorIdentity(List.of(CardColor.RED));
        card.setKeywords(Set.of(Keyword.FIRST_STRIKE, Keyword.HASTE));
    }

    private static PermanentPredicate anotherCreatureYouControl() {
        return new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())));
    }
}
