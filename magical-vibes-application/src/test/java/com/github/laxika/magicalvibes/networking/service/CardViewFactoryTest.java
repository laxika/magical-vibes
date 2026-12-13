package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.networking.model.ActivatedAbilityView;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.KickerObjectsView;
import com.github.laxika.magicalvibes.networking.model.ModalOptionView;
import com.github.laxika.magicalvibes.networking.model.RepeatableCostOptionView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CardViewFactoryTest {

    private final CardViewFactory factory = new CardViewFactory();

    private Card card(String name, CardType type) {
        Card c = new Card();
        c.setName(name);
        c.setType(type);
        return c;
    }

    /** A prepare card: the Prepared keyword plus a back face holding the prepare spell. */
    private Card prepareCard() {
        Card spell = card("Heroic Stanza", CardType.SORCERY);
        spell.setManaCost("{1}{W/B}");
        spell.setCardText("Put a +1/+1 counter on target creature.");

        Card front = card("Abigale, Poet Laureate", CardType.CREATURE);
        front.setKeywords(Set.of(Keyword.FLYING, Keyword.PREPARED));
        front.setBackFaceCard(spell);
        return front;
    }

    @Test
    @DisplayName("Only an ability that pays X energy marks its X as bounded by energy")
    void payXEnergyAbilityMarksItsXAsEnergy() {
        Card card = card("Energy Sphinx", CardType.CREATURE);
        card.addActivatedAbility(new ActivatedAbility(true, "{W}{U}{U}",
                List.of(PayEnergyCost.x(), new DrawCardEffect(new XValue())), "Pay X {E}: Draw X cards.").withXValue());
        card.addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new PayEnergyCost(2), new DrawCardEffect(1)), "Pay {E}{E}: Draw a card."));

        CardView view = factory.create(card);

        assertThat(view.activatedAbilities()).extracting(ActivatedAbilityView::xValueFromEnergyCounters)
                .containsExactly(true, false);
    }

    @Test
    @DisplayName("Only a remove-X-counters cost asks for its X; removing all of them asks for none")
    void onlyRemoveXCountersCostAsksForX() {
        Card card = card("Counter Jar", CardType.ARTIFACT);
        card.addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new RemoveXCountersFromSourceCost(CounterType.CHARGE), new DrawCardEffect(new XValue())),
                "Remove X charge counters: Draw X cards."));
        card.addActivatedAbility(new ActivatedAbility(false, null,
                List.of(RemoveXCountersFromSourceCost.all(CounterType.CHARGE), new DrawCardEffect(new XValue())),
                "Remove all charge counters: Draw X cards."));

        CardView view = factory.create(card);

        assertThat(view.activatedAbilities()).extracting(ActivatedAbilityView::variableCounterCostType)
                .containsExactly("CHARGE", null);
    }

    @Test
    @DisplayName("Only an ability any player may activate is marked as offered to players who don't control it")
    void anyPlayerAbilityIsMarkedActivatableByAnyPlayer() {
        Card card = card("Oona's Prowler", CardType.CREATURE);
        card.addActivatedAbility(new ActivatedAbility(false, null, List.of(new DrawCardEffect(1)),
                "Discard a card: Draw a card. Any player may activate this ability.").withActivatableByAnyPlayer());
        card.addActivatedAbility(new ActivatedAbility(false, "{1}", List.of(new DrawCardEffect(1)),
                "{1}: Draw a card."));

        CardView view = factory.create(card);

        assertThat(view.activatedAbilities()).extracting(ActivatedAbilityView::activatableByAnyPlayer)
                .containsExactly(true, false);
    }

    @Test
    @DisplayName("An ability whose target is chosen at random asks the activating player for no target")
    void randomTargetAbilityAsksForNoTarget() {
        Card card = card("Goblin Test Pilot", CardType.CREATURE);
        card.addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toAnyTargetChosenAtRandom(new Fixed(2))),
                "{T}: This creature deals 2 damage to any target chosen at random."));
        card.addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toAnyTarget(1)), "{T}: This creature deals 1 damage to any target."));

        CardView view = factory.create(card);

        assertThat(view.activatedAbilities()).extracting(ActivatedAbilityView::needsTarget)
                .containsExactly(false, true);
    }

    @Test
    @DisplayName("A prepare card projects its prepare spell as a nested view")
    void prepareCardProjectsItsPrepareSpell() {
        CardView view = factory.create(prepareCard());

        assertThat(view.prepareSpell()).isNotNull();
        assertThat(view.prepareSpell().name()).isEqualTo("Heroic Stanza");
        assertThat(view.prepareSpell().manaCost()).isEqualTo("{1}{W/B}");
        assertThat(view.prepareSpell().type()).isEqualTo(CardType.SORCERY);
        assertThat(view.prepareSpell().cardText()).isEqualTo("Put a +1/+1 counter on target creature.");
        // The prepare spell has no prepare spell of its own, so the nesting terminates.
        assertThat(view.prepareSpell().prepareSpell()).isNull();
    }

    @Test
    @DisplayName("A modal double-faced card projects its back face's own mana cost, Phyrexian mana and kicker")
    void modalDoubleFacedCardProjectsItsBackFace() {
        Card back = card("Sword of the Realms", CardType.ARTIFACT);
        back.setManaCost("{1}{W/P}");
        back.addStaticEffect(new KickerEffect("{2}"));
        Card front = card("Halvar, God of Battle", CardType.CREATURE);
        front.setManaCost("{2}{W}{W}");
        front.setBackFaceCard(back);
        front.setModalDoubleFaced(true);

        CardView view = factory.create(front);

        assertThat(view.backFace()).isNotNull();
        assertThat(view.backFace().manaCost()).isEqualTo("{1}{W/P}");
        assertThat(view.backFace().hasPhyrexianMana()).isTrue();
        assertThat(view.backFace().kickerCost()).isEqualTo("{2}");
        assertThat(view.hasPhyrexianMana()).isFalse();
        assertThat(view.kickerCost()).isNull();
    }

    @Test
    @DisplayName("Only a modal double-faced card projects its back face")
    void onlyModalDoubleFacedCardProjectsItsBackFace() {
        Card front = card("Huntmaster of the Fells", CardType.CREATURE);
        front.setKeywords(Set.of(Keyword.TRANSFORM));
        front.setBackFaceCard(card("Ravager of the Fells", CardType.CREATURE));

        assertThat(factory.create(front).backFace()).isNull();
        assertThat(factory.create(prepareCard()).backFace()).isNull();
        assertThat(factory.create(card("Grizzly Bears", CardType.CREATURE)).backFace()).isNull();
    }

    @Test
    @DisplayName("A transform card's back face is not projected as a prepare spell")
    void transformBackFaceIsNotAPrepareSpell() {
        Card front = card("Huntmaster of the Fells", CardType.CREATURE);
        front.setKeywords(Set.of(Keyword.TRANSFORM));
        front.setBackFaceCard(card("Ravager of the Fells", CardType.CREATURE));

        assertThat(factory.create(front).prepareSpell()).isNull();
    }

    @Test
    @DisplayName("Only a split card's fused mode is marked as castable from hand alone")
    void splitCardFusedModeIsHandOnly() {
        Card card = card("Wax // Wane", CardType.INSTANT);
        card.setKeywords(Set.of(Keyword.FUSE));
        card.setSplitHalves(List.of(splitHalf("Wax", "{G}"), splitHalf("Wane", "{W}")));
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Wax", List.of(new DrawCardEffect(1))).withManaCost("{G}"),
                new ChooseOneEffect.ChooseOneOption("Wane", List.of(new DrawCardEffect(1))).withManaCost("{W}"),
                new ChooseOneEffect.ChooseOneOption("Fuse — Wax and then Wane",
                        List.of(new DrawCardEffect(1), new DrawCardEffect(1))).withManaCost("{G}{W}"))));

        assertThat(factory.create(card).modalOptions())
                .extracting(ModalOptionView::handOnly)
                .containsExactly(false, false, true);
    }

    @Test
    @DisplayName("A \"choose X\" modal is marked as one whose number of modes is its X")
    void chooseXModalIsMarkedAsModesEqualX() {
        Card chooseX = card("Doomsday Confluence", CardType.SORCERY);
        chooseX.addSpellEffect(ChooseOneEffect.withRepeatedModesForX(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Draw again", new DrawCardEffect(1)))));
        Card chooseTwo = card("Cryptic Command", CardType.INSTANT);
        chooseTwo.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Draw again", new DrawCardEffect(1))), 2));

        assertThat(factory.create(chooseX).modalChoicesEqualX()).isTrue();
        assertThat(factory.create(chooseTwo).modalChoicesEqualX()).isFalse();
    }

    private static OracleData splitHalf(String name, String manaCost) {
        return new OracleData(name, CardType.INSTANT, Set.of(), manaCost, null, List.of(), List.of(),
                Set.of(), List.of(), "", null, null, Set.of(), null, null, null);
    }

    @Test
    @DisplayName("A multikicker is offered as a repeatable cost paid any number of times")
    void multikickerIsOfferedAsRepeatableCost() {
        Card card = card("Joraga Warcaller", CardType.CREATURE);
        card.addCastingCost(RepeatableAdditionalManaCost.multikicker(List.of("{1}{G}")));

        assertThat(factory.create(card).repeatableCostOptions())
                .containsExactly(new RepeatableCostOptionView("{1}{G}", Integer.MAX_VALUE, true));
    }

    @Test
    @DisplayName("A repeatable cost whose payments also exile graveyard cards is offered with how many each exiles")
    void repeatableCostNamingCardsIsOfferedWithItsCardCount() {
        Card card = card("Graveyard Eater", CardType.SORCERY);
        card.addCastingCost(RepeatableAdditionalManaCost.graveyardExile(2));

        assertThat(factory.create(card).repeatableCostOptions()).singleElement()
                .satisfies(option -> {
                    assertThat(option.graveyardCardsPerPayment()).isEqualTo(2);
                    assertThat(option.handCardsPerPayment()).isZero();
                });
    }

    @Test
    @DisplayName("A kicker that sacrifices a land tells the client to ask for one permanent")
    void sacrificeKickerAsksForOnePermanent() {
        Card card = card("Land Kicker", CardType.INSTANT);
        card.addStaticEffect(new KickerEffect(new PermanentIsLandPredicate(), "a land"));

        assertThat(factory.create(card).kickerObjects())
                .isEqualTo(new KickerObjectsView("Sacrifice a land", 1, false, 0, 0, false));
    }

    @Test
    @DisplayName("A forage kicker tells the client to ask for a Food or three graveyard cards")
    void forageKickerAsksForAFoodOrThreeGraveyardCards() {
        Card card = card("Forage Kicker", CardType.SORCERY);
        card.addStaticEffect(KickerEffect.forage());

        assertThat(factory.create(card).kickerObjects())
                .isEqualTo(new KickerObjectsView("Forage", 1, false, 0, 3, true));
    }

    @Test
    @DisplayName("A mana kicker names no objects")
    void manaKickerNamesNoObjects() {
        Card card = card("Mana Kicker", CardType.SORCERY);
        card.addStaticEffect(new KickerEffect("{2}"));

        assertThat(factory.create(card).kickerObjects()).isNull();
    }

    @Test
    @DisplayName("A multikicker whose payments are bought by extra targets is not offered")
    void multikickerBoughtByTargetsIsNotOffered() {
        Card card = card("Strength Spell", CardType.INSTANT);
        card.addCastingCost(RepeatableAdditionalManaCost.multikicker(List.of("{1}")));
        card.setAdditionalCostPerExtraTarget(1);

        assertThat(factory.create(card).repeatableCostOptions()).isEmpty();
    }

    @Test
    @DisplayName("A plain card has no prepare spell")
    void plainCardHasNoPrepareSpell() {
        assertThat(factory.create(card("Grizzly Bears", CardType.CREATURE)).prepareSpell()).isNull();
    }

    /**
     * CardView carries a Lombok builder for deriving copies; that must not leak into or disturb
     * the JSON the client actually receives, which is still driven by the record components.
     */
    @Test
    @DisplayName("The prepare spell is serialised as a nested card object")
    void prepareSpellSerialisesAsNestedObject() {
        String json = JsonMapper.builder().build()
                .writeValueAsString(factory.create(prepareCard()));

        assertThat(json).contains("\"prepareSpell\":{");
        assertThat(json).contains("\"name\":\"Heroic Stanza\"");
        assertThat(json).doesNotContain("builder");
    }

    /**
     * Views are derived by copying, so a component added to CardView must survive every
     * derivation. Hand-listed constructor calls used to drop whatever was added last.
     */
    @Test
    @DisplayName("Deriving a view with granted subtypes preserves the prepare spell")
    void derivedViewsPreserveThePrepareSpell() {
        CardView derived = factory.create(prepareCard(), List.of(CardSubtype.WIZARD));

        assertThat(derived.subtypes()).contains(CardSubtype.WIZARD);
        assertThat(derived.prepareSpell()).isNotNull();
        assertThat(derived.prepareSpell().name()).isEqualTo("Heroic Stanza");
    }

    @Test
    @DisplayName("A creature whose only targets belong to its ETB ability asks for no targets while casting")
    void etbTargetsAreNotCastTimeTargets() {
        Card creature = card("Nekrataal", CardType.CREATURE);
        creature.target(new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(),
                        "Target must be a creature"))
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new DestroyTargetPermanentEffect());

        assertThat(factory.create(creature).needsTarget()).isFalse();
    }

    @Test
    @DisplayName("A frozen card's view is built once and is the view a fresh build gives")
    void frozenCardViewIsBuiltOnce() {
        Card bear = card("Grizzly Bears", CardType.CREATURE);
        bear.setManaCost("{1}{G}");
        bear.freeze();

        CardView first = factory.create(bear);

        assertThat(factory.create(bear)).isSameAs(first);
        assertThat(new CardViewFactory().create(bear)).isEqualTo(first);
    }

    @Test
    @DisplayName("A card that isn't frozen yet is viewed as it is now")
    void unfrozenCardIsViewedAsItIsNow() {
        Card card = card("Runtime Copy", CardType.CREATURE);
        assertThat(factory.create(card).name()).isEqualTo("Runtime Copy");

        card.setName("Changed Copy");

        assertThat(factory.create(card).name()).isEqualTo("Changed Copy");
    }

    @Test
    @DisplayName("A card changed before it freezes is viewed as it was frozen")
    void cardChangedBeforeFreezingIsViewedAsFrozen() {
        Card card = card("Runtime Copy", CardType.CREATURE);
        factory.create(card);
        card.setName("Baked Copy");
        card.freeze();

        assertThat(factory.create(card).name()).isEqualTo("Baked Copy");
    }
}
