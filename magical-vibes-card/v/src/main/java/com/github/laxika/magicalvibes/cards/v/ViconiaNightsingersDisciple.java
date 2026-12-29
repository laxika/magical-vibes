package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAnyColorManaToCastEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantKeywordsToTriggeringCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpecializeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "HBG", collectorNumber = "11")
public class ViconiaNightsingersDisciple extends Card {

    private static final CardPredicate CREATURE = new CardTypePredicate(CardType.CREATURE);
    private static final CardPredicate INSTANT_OR_SORCERY = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));

    public ViconiaNightsingersDisciple() {
        addExileAbility(this);

        addSpecializeAbility(CardColor.WHITE, CardSubtype.PLAINS);
        addSpecializeAbility(CardColor.BLUE, CardSubtype.ISLAND);
        addSpecializeAbility(CardColor.BLACK, CardSubtype.SWAMP);
        addSpecializeAbility(CardColor.RED, CardSubtype.MOUNTAIN);
        addSpecializeAbility(CardColor.GREEN, CardSubtype.FOREST);
    }

    public static void addExileAbility(Card card) {
        card.addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(ExileCardsEffect.cardsWithSource(Subjects.targetCard(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS))),
                "{1}: Exile target card from a graveyard."));
    }

    private void addSpecializeAbility(CardColor color, CardSubtype basicLandType) {
        CardPredicate discardFilter = new CardAnyOfPredicate(List.of(
                new CardColorPredicate(color), new CardSubtypePredicate(basicLandType)));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(
                        new DiscardCardTypeCost(discardFilter,
                                color.name().toLowerCase() + " card or " + basicLandType.name().toLowerCase()),
                        new SpecializeEffect(color, ViconiaNightsingersDisciple::specializedFace)),
                "Specialize {2} — " + color.name().toLowerCase()
                        + " (discard a " + color.name().toLowerCase() + " card or "
                        + basicLandType.name().toLowerCase() + ")",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    /**
     * The steps of each target group of the face's "when this creature specializes" ability, in group order: each
     * conjures a duplicate of its target card exiled with this creature into your hand, then changes that duplicate
     * perpetually.
     */
    private static List<CardEffect> specializedTriggers(CardColor color) {
        return switch (color) {
            // "If it has mana value 3 or less, you may put it onto the battlefield" is part of the resolution
            // (CR 608.2c).
            case WHITE -> List.of(duplicateIntoHand(CREATURE,
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.CONJURE, new CardMaxManaValuePredicate(3)),
                            new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CONJURE)),
                                    "Put the conjured card onto the battlefield?"))));
            case BLUE -> List.of(
                    duplicateIntoHand(CREATURE),
                    duplicateIntoHand(INSTANT_OR_SORCERY));
            case BLACK -> List.of(duplicateIntoHand(CREATURE, List.of(new TriggeredAbility(
                    Triggers.enters(ObjectRelation.THIS),
                    SequenceEffect.of(new LoseLifeEffect(2, Subjects.eachOpponent()), new GainLifeEffect(2))))));
            case RED -> List.of(duplicateIntoHand(CREATURE,
                    PerpetuallyBoostCardEffect.toCards(Subjects.cardsThisWay(StepKind.CONJURE), 1, 0),
                    PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(Subjects.cardsThisWay(StepKind.CONJURE),
                            Keyword.HASTE)));
            case GREEN -> List.of(duplicateIntoHand(CREATURE,
                    PerpetuallyBoostCardEffect.toCards(Subjects.cardsThisWay(StepKind.CONJURE), 2, 2)));
        };
    }

    /**
     * "Conjure a duplicate of target {@code filter} card exiled with this creature into your hand. The duplicate
     * perpetually gains 'You may spend mana as though it were mana of any color to cast this spell'", then
     * {@code after}.
     */
    private static CardEffect duplicateIntoHand(CardPredicate filter, CardEffect... after) {
        return duplicateIntoHand(filter, List.of(), after);
    }

    /** {@link #duplicateIntoHand(CardPredicate, CardEffect...)} whose duplicate also perpetually has {@code abilities}. */
    private static CardEffect duplicateIntoHand(CardPredicate filter, List<TriggeredAbility> abilities,
                                                CardEffect... after) {
        List<CardEffect> steps = new ArrayList<>();
        steps.add(ConjureCardsEffect.duplicateOf(Subjects.targetCardExiledWithSource(filter),
                ConjureDestination.intoHand()).withAbilities(abilities));
        steps.add(new PerpetuallyGrantAnyColorManaToCastEffect(Subjects.cardsThisWay(StepKind.CONJURE)));
        steps.addAll(List.of(after));
        return new SequenceEffect(steps);
    }

    public static void setSpecializedBaseCharacteristics(Card card) {
        card.setSetCode("HBG");
        card.setCollectorNumber("11");
        card.setType(CardType.CREATURE);
        card.setAdditionalTypes(Set.of());
        card.setSupertypes(EnumSet.of(com.github.laxika.magicalvibes.model.CardSupertype.LEGENDARY));
        card.setSubtypes(List.of(CardSubtype.ELF, CardSubtype.CLERIC));
        card.setColor(CardColor.BLACK);
        card.setColors(List.of(CardColor.BLACK));
        card.setColorIdentity(List.of(CardColor.BLACK));
        card.setKeywords(Set.of());
    }

    /** Writes Viconia's specialized face for {@code color}; returns its "when this creature specializes" ability. */
    public static List<CardEffect> specializedFace(Card face, CardColor color) {
        setSpecializedBaseCharacteristics(face);
        addExileAbility(face);
        face.setPower(3);
        face.setToughness(4);
        setFaceCharacteristics(face, color);
        List<CardEffect> triggers = specializedTriggers(color);
        installSpecializedTargets(face, color, triggers);
        return triggers;
    }

    /**
     * Binds each of the face's target groups to its steps: blue's "up to one target creature card and up to one target
     * instant or sorcery card", every other face's one target creature card.
     */
    private static void installSpecializedTargets(Card specialized, CardColor color, List<CardEffect> triggers) {
        List<CardPredicate> filters = color == CardColor.BLUE
                ? List.of(CREATURE, INSTANT_OR_SORCERY) : List.of(CREATURE);
        int minimumTargets = color == CardColor.BLUE ? 0 : 1;
        for (int i = 0; i < triggers.size(); i++) {
            int targetIndex = specialized.target(new ExiledCardPredicateTargetFilter(
                            filters.get(i), "Target must be a matching card exiled with Viconia."),
                            minimumTargets, 1)
                    .getIndex();
            specialized.registerEffectTargetIndex(triggers.get(i), targetIndex);
        }
    }

    private static void setFaceCharacteristics(Card card, CardColor color) {
        switch (color) {
            case WHITE -> {
                card.setName("Viconia, Disciple of Rebirth");
                card.setManaCost("{1}{W}{B}");
                card.setColors(List.of(CardColor.WHITE, CardColor.BLACK));
                card.setColorIdentity(List.of(CardColor.WHITE, CardColor.BLACK));
                card.setColor(CardColor.WHITE);
                card.setCardText("When this creature specializes, conjure a duplicate of target creature card "
                        + "exiled with this creature into your hand. The duplicate perpetually gains \"You may "
                        + "spend mana as though it were mana of any color to cast this spell.\" If it has mana "
                        + "value 3 or less, you may put it onto the battlefield.\n"
                        + "{1}: Exile target card from a graveyard.");
            }
            case BLUE -> {
                card.setName("Viconia, Disciple of Arcana");
                card.setManaCost("{1}{U}{B}");
                card.setColors(List.of(CardColor.BLUE, CardColor.BLACK));
                card.setColorIdentity(List.of(CardColor.BLUE, CardColor.BLACK));
                card.setColor(CardColor.BLUE);
                card.setCardText("When this creature specializes, choose up to one target creature card and up "
                        + "to one target instant or sorcery card from among cards exiled with this creature. "
                        + "Conjure a duplicate of each of those cards into your hand. The duplicates perpetually "
                        + "gain \"You may spend mana as though it were mana of any color to cast this spell.\"\n"
                        + "{1}: Exile target card from a graveyard.");
            }
            case BLACK -> {
                card.setName("Viconia, Disciple of Blood");
                card.setManaCost("{1}{B}{B}");
                card.setCardText("When this creature specializes, conjure a duplicate of target creature card "
                        + "exiled with this creature into your hand. The duplicate perpetually gains \"You may "
                        + "spend mana as though it were mana of any color to cast this spell\" and \"When this "
                        + "creature enters, each opponent loses 2 life and you gain 2 life.\"\n"
                        + "{1}: Exile target card from a graveyard.");
            }
            case RED -> {
                card.setName("Viconia, Disciple of Violence");
                card.setManaCost("{1}{B}{R}");
                card.setColors(List.of(CardColor.BLACK, CardColor.RED));
                card.setColorIdentity(List.of(CardColor.BLACK, CardColor.RED));
                card.setColor(CardColor.RED);
                card.setCardText("When this creature specializes, conjure a duplicate of target creature card "
                        + "exiled with this creature into your hand. The duplicate perpetually gets +1/+0 and "
                        + "gains haste and \"You may spend mana as though it were mana of any color to cast this "
                        + "spell.\"\n{1}: Exile target card from a graveyard.");
            }
            case GREEN -> {
                card.setName("Viconia, Disciple of Strength");
                card.setManaCost("{1}{B}{G}");
                card.setColors(List.of(CardColor.BLACK, CardColor.GREEN));
                card.setColorIdentity(List.of(CardColor.BLACK, CardColor.GREEN));
                card.setColor(CardColor.GREEN);
                card.setCardText("When this creature specializes, conjure a duplicate of target creature card "
                        + "exiled with this creature into your hand. The duplicate perpetually gets +2/+2 and "
                        + "gains \"You may spend mana as though it were mana of any color to cast this spell.\"\n"
                        + "{1}: Exile target card from a graveyard.");
            }
        }
    }
}
