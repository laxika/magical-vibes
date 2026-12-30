package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.OptionalInt;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("The costs a cast may name objects for")
class CastCostsTest {

    private static final UUID PERMANENT = UUID.randomUUID();
    private static final CostKey KICKER = CostKey.kicker(0);
    private static final CostKey CONSPIRE = CostKey.of(CostKey.Group.CONSPIRE, 0);
    private static final CastCosts.CastChoices CHOICES = new CastCosts.CastChoices(null, CastSource.OWN_HAND, true, false);
    private static final CastCosts.CastChoices NO_CHOICES = new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false);

    /** Reads a card's own additional costs as printed, with none granted by the battlefield. */
    private static final AdditionalSpellCostService ADDITIONAL_COSTS = new AdditionalSpellCostService(null, null,
            (com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry) null) {
        @Override
        public List<CostEffect> costsOf(GameData gameData, UUID playerId, Card card) {
            return takeCosts(new java.util.ArrayList<>(card.getCastingCostsAndSpellEffects()));
        }
    };

    private final GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "creator");
    private final Card card = new Card();

    /** The enumeration listing one kicker cost that takes one permanent, as a group lists its costs. */
    private static final CastCosts ONE_KICKER_PERMANENT = new CastCosts(null, ADDITIONAL_COSTS,
            costsImposingSacrifices(0)) {
        @Override
        public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
            return choices.kicked()
                    ? List.of(new PayableCost(KICKER, "Sacrifice a creature", null, CostAction.SACRIFICE, 1,
                            Takes.ONE, Takes.NONE, Takes.NONE))
                    : List.of();
        }
    };

    /** The choices of a cast announcing its kicker and its buyback. */
    private static CastCosts.CastChoices offering(HandAlternativeCost alternativeCost, CastSource source) {
        return new CastCosts.CastChoices(alternativeCost, source, true, true);
    }

    @Test
    @DisplayName("A card with no optional costs lists nothing for a cast from hand")
    void listsNothingForHandCast() {
        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card,
                offering(null, CastSource.OWN_HAND))).isEmpty();
    }

    @Test
    @DisplayName("A flashback lists each cost of its own that takes objects as a permission part, in order")
    void flashbackListsItsObjectCostsInOrder() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, new FlashbackCast("{1}{R}", List.of(
                SacrificePermanentCost.of(1, null, "a permanent"), new TapMultiplePermanentsCost(2, null),
                new DiscardCardTypeCost(null, null))));

        List<CastCosts.PayableCost> parts = castCosts(null).payableCosts(gameData, ownerId, spell,
                offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
                        GraveyardCastPermission.Kind.FLASHBACK.id())));

        assertThat(parts).extracting(CastCosts.PayableCost::key)
                .containsExactly(CostKey.permission(0), CostKey.permission(1), CostKey.permission(2));
        assertThat(parts).extracting(CastCosts.PayableCost::permanents)
                .containsExactly(Takes.ONE, Takes.ANY, Takes.NONE);
        assertThat(parts).extracting(CastCosts.PayableCost::action)
                .containsExactly(CostAction.SACRIFICE, CostAction.TAP, CostAction.DISCARD);
        assertThat(parts).extracting(CastCosts.PayableCost::count).containsExactly(1, 2, 1);
        assertThat(parts.get(2).handCards()).isEqualTo(Takes.ONE);
    }

    @Test
    @DisplayName("A flashback's graveyard exiles are listed with how many cards each asks for, or 0 for any number")
    void flashbackListsItsGraveyardExileCounts() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, new FlashbackCast("{1}", List.of(
                new ExileCardsFromGraveyardCost(3, null),
                ExileCardsFromGraveyardCost.anyNumberWithCardTypes(4))));

        List<CastCosts.PayableCost> parts = castCosts(null).payableCosts(gameData, ownerId, spell,
                offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
                        GraveyardCastPermission.Kind.FLASHBACK.id())));

        assertThat(parts).extracting(CastCosts.PayableCost::action)
                .containsOnly(CostAction.EXILE_FROM_GRAVEYARD);
        assertThat(parts).extracting(CastCosts.PayableCost::count).containsExactly(3, 0);
        assertThat(parts).extracting(CastCosts.PayableCost::label)
                .containsExactly("Exile 3 cards from your graveyard", "Exile cards from your graveyard");
    }

    @Test
    @DisplayName("Retrace lists its discard of one land card as the permission's only part")
    void retraceListsItsDiscard() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, null);

        List<CastCosts.PayableCost> parts = castCosts(null).payableCosts(gameData, ownerId, spell,
                offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
                        GraveyardCastPermission.Kind.RETRACE.id())));

        assertThat(parts).singleElement().satisfies(part -> {
            assertThat(part.key()).isEqualTo(CostKey.permission(0));
            assertThat(part.action()).isEqualTo(CostAction.DISCARD);
            assertThat(part.count()).isEqualTo(1);
            assertThat(part.handCards()).isEqualTo(Takes.ONE);
            assertThat(part.label()).isEqualTo("Discard a land card");
        });
    }

    @Test
    @DisplayName("A permission part is refused for a card no longer in the graveyard it is cast from")
    void graveyardPermissionOfMissingCardListsNothing() {
        UUID ownerId = UUID.randomUUID();

        assertThatThrownBy(() -> castCosts(null).validate(gameData, ownerId, card,
                new CastCosts.CastChoices(null, new CastSource.Graveyard(ownerId, card.getId(),
                        GraveyardCastPermission.Kind.JUMP_START.id()), false, false),
                List.of(CostPayment.handCard(CostKey.permission(0), 0))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A cast from exile lists the counter removal of the permission it was exiled with")
    void exileCastListsCounterRemoval() {
        CastingPermissionService permissions = mock(CastingPermissionService.class);
        UUID playerId = UUID.randomUUID();
        when(permissions.findAdditionalCounterCostFromSource(gameData, playerId, card.getId(), card))
                .thenReturn(OptionalInt.of(1));

        List<CastCosts.PayableCost> parts = castCosts(permissions).payableCosts(gameData, playerId, card,
                offering(null, new CastSource.Exile(card.getId(), Zone.EXILE)));

        assertThat(parts).singleElement().satisfies(part -> {
            assertThat(part.key()).isEqualTo(CostKey.permission(0));
            assertThat(part.action()).isEqualTo(CostAction.REMOVE_COUNTERS);
            assertThat(part.permanents()).isEqualTo(Takes.ANY);
        });
    }

    @Test
    @DisplayName("A kicked cast lists the kicker's sacrifice, with how many permanents it asks for")
    void kickedCastListsTheKickerSacrifice() {
        card.addStaticEffect(new KickerEffect(2, new PermanentIsLandPredicate(), "lands"));

        List<CastCosts.PayableCost> parts = castCosts(null).payableCosts(gameData, UUID.randomUUID(), card,
                CHOICES);

        assertThat(parts).singleElement().satisfies(part -> {
            assertThat(part.key()).isEqualTo(CostKey.kicker(0));
            assertThat(part.action()).isEqualTo(CostAction.SACRIFICE);
            assertThat(part.count()).isEqualTo(2);
            assertThat(part.permanents()).isEqualTo(Takes.ANY);
        });
        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false))).isEmpty();
    }

    @Test
    @DisplayName("A kicker's discard takes one hand card and its forage a Food or graveyard cards, each its own part")
    void kickerDiscardAndForageParts() {
        Card discarding = new Card();
        discarding.addStaticEffect(KickerEffect.discarding("{2}{B}", new CardTypePredicate(CardType.CREATURE), "creature"));
        Card foraging = new Card();
        foraging.addStaticEffect(KickerEffect.forage());

        assertThat(castCosts(null).optionalCosts(gameData, discarding, true, false, List.of()))
                .singleElement().satisfies(part -> {
                    assertThat(part.action()).isEqualTo(CostAction.DISCARD);
                    assertThat(part.handCards()).isEqualTo(Takes.ONE);
                    assertThat(part.permanents()).isEqualTo(Takes.NONE);
                });
        assertThat(castCosts(null).optionalCosts(gameData, foraging, true, false, List.of()))
                .singleElement().satisfies(part -> {
                    assertThat(part.action()).isEqualTo(CostAction.FORAGE);
                    assertThat(part.permanents()).isEqualTo(Takes.ONE);
                    assertThat(part.graveyardCards()).isEqualTo(Takes.ANY);
                });
    }

    @Test
    @DisplayName("A buyback lists its sacrifice and its chosen discards, a random discard none")
    void buybackParts() {
        Card sacrificing = new Card();
        sacrificing.addStaticEffect(new BuybackEffect(new PermanentIsLandPredicate(), "a land"));
        Card discarding = new Card();
        discarding.addStaticEffect(new BuybackEffect(2));
        Card randomDiscard = new Card();
        randomDiscard.addStaticEffect(new BuybackEffect(1, true));
        CastCosts castCosts = castCosts(null);

        assertThat(castCosts.optionalCosts(gameData, sacrificing, false, true, List.of()))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(CostKey.buyback(0), CostAction.SACRIFICE));
        assertThat(castCosts.optionalCosts(gameData, discarding, false, true, List.of())).singleElement()
                .satisfies(part -> {
                    assertThat(part.key()).isEqualTo(CostKey.buyback(0));
                    assertThat(part.count()).isEqualTo(2);
                    assertThat(part.handCards()).isEqualTo(Takes.ANY);
                });
        assertThat(castCosts.optionalCosts(gameData, randomDiscard, false, true, List.of())).isEmpty();
        assertThat(castCosts.optionalCosts(gameData, sacrificing, false, false, List.of())).isEmpty();
    }

    @Test
    @DisplayName("A repeatable cost's option is listed once paid, asking for its cards times the payments")
    void repeatedPartCountsThePayments() {
        card.addCastingCost(RepeatableAdditionalManaCost.withDiscard(List.of("{1}")));
        CastCosts castCosts = castCosts(null);

        assertThat(castCosts.optionalCosts(gameData, card, false, false, List.of("{1}", "{1}"))).singleElement()
                .satisfies(part -> {
                    assertThat(part.key()).isEqualTo(CostKey.repeated(0));
                    assertThat(part.action()).isEqualTo(CostAction.DISCARD);
                    assertThat(part.count()).isEqualTo(2);
                });
        assertThat(castCosts.optionalCosts(gameData, card, false, false, List.of())).isEmpty();
    }

    @Test
    @DisplayName("A payment beyond the times its option may be paid takes the cards of the next option of that mana cost")
    void repeatedPaymentsFillOptionsInOrder() {
        card.addCastingCost(RepeatableAdditionalManaCost.singlePayment(List.of("{2}")));
        card.addCastingCost(RepeatableAdditionalManaCost.withDiscard(List.of("{2}")));
        CastCosts castCosts = castCosts(null);

        assertThat(castCosts.optionalCosts(gameData, card, false, false, List.of("{2}"))).isEmpty();
        assertThat(castCosts.optionalCosts(gameData, card, false, false, List.of("{2}", "{2}", "{2}")))
                .singleElement().satisfies(part -> assertThat(part.count()).isEqualTo(2));
    }

    @Test
    @DisplayName("Each kicker cost goes with the objects its own part names, and a card that isn't there is refused")
    void chosenOptionalCostsPairObjects() {
        Card inHand = new Card();
        card.addStaticEffect(new KickerEffect(2, new PermanentIsLandPredicate(), "lands"));
        card.addCastingCost(RepeatableAdditionalManaCost.withDiscard(List.of("{1}")));

        CastCosts.OptionalCosts chosen = castCosts(null).chosenOptionalCosts(gameData, card, true, false,
                List.of("{1}"), List.of(CostPayment.permanents(KICKER, List.of(PERMANENT)),
                        CostPayment.handCard(CostKey.repeated(0), 1)), List.of(card, inHand), List.of());

        assertThat(chosen.kicker()).singleElement()
                .satisfies(cost -> assertThat(cost.objects().permanentIds()).containsExactly(PERMANENT));
        assertThat(chosen.buyback()).isEmpty();
        assertThat(chosen.repeated()).singleElement()
                .satisfies(cost -> assertThat(cost.objects().handCards()).containsExactly(inHand));
        assertThatThrownBy(() -> castCosts(null).chosenOptionalCosts(gameData, card, false, false, List.of("{1}"),
                List.of(CostPayment.handCard(CostKey.repeated(0), 2)), List.of(card, inHand), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A repeatable option's part is numbered by its place among the options, those taking no cards too")
    void repeatedPartIsNumberedAmongAllOptions() {
        card.addCastingCost(new RepeatableAdditionalManaCost(List.of("{2}")));
        card.addCastingCost(RepeatableAdditionalManaCost.graveyardExile(4));

        assertThat(castCosts(null).optionalCosts(gameData, card, false, false, List.of("{0}"))).singleElement()
                .satisfies(part -> {
                    assertThat(part.key()).isEqualTo(CostKey.repeated(1));
                    assertThat(part.action()).isEqualTo(CostAction.EXILE_FROM_GRAVEYARD);
                    assertThat(part.count()).isEqualTo(4);
                });
    }

    @Test
    @DisplayName("A kicker's object named for another cost too is refused, a behold's look aside")
    void optionalCostObjectNamedTwiceIsRefused() {
        card.addStaticEffect(new KickerEffect(new PermanentIsLandPredicate(), "a land"));
        card.addCastingCost(new BeholdAndExileCost(CardSubtype.DRAGON));
        CastCosts castCosts = imposingCastCosts();

        assertThatThrownBy(() -> castCosts.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, List.of(PERMANENT)),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The costs KICKER 0 and IMPOSED 0 can't both be paid with one object");
        assertThatCode(() -> castCosts.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(CostKey.additional(0), PERMANENT),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .doesNotThrowAnyException();
        assertThatCode(() -> castCosts.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, List.of(UUID.randomUUID())),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A permanent a kicker taps may be sacrificed for a cost paid after it, but not tapped again")
    void kickerTappedPermanentMayBeMovedLater() {
        card.addStaticEffect(KickerEffect.tap(new PermanentIsLandPredicate(), "land"));
        CastCosts castCosts = imposingCastCosts();

        assertThatCode(() -> castCosts.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, List.of(PERMANENT)),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .doesNotThrowAnyException();
        card.setKeywords(Set.of(Keyword.CONSPIRE));
        assertThatThrownBy(() -> castCosts.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(CONSPIRE, List.of(PERMANENT, UUID.randomUUID())),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The costs KICKER 0 and CONSPIRE 0 can't both be paid with one object");
    }

    @Test
    @DisplayName("Objects are read from each part's own payment, joined in the order of the parts")
    void objectsForJoinsPartsInOrder() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        List<CastCosts.PayableCost> parts = CastCosts.parts(List.of(SacrificePermanentCost.of(1, null, "a permanent"),
                new TapMultiplePermanentsCost(1, null), SacrificePermanentCost.of(1, null, "a permanent")));

        CastCosts.PartObjects sacrificed = CastCosts.objectsFor(parts, List.of(
                CostPayment.permanent(CostKey.permission(2), second), CostPayment.permanent(CostKey.permission(1),
                        UUID.randomUUID()), CostPayment.permanent(CostKey.permission(0), first)),
                SacrificePermanentCost.class);

        assertThat(sacrificed.permanents()).containsExactly(first, second);
    }

    private static CastCosts castCosts(CastingPermissionService permissions) {
        return new CastCosts(permissions, ADDITIONAL_COSTS, costsImposingSacrifices(0));
    }

    /** The enumeration for a battlefield whose sacrifice tax asks every spell for one land. */
    private static CastCosts imposingCastCosts() {
        return new CastCosts(null, ADDITIONAL_COSTS, costsImposingSacrifices(1));
    }

    /**
     * A cost service whose battlefield imposes a sacrifice tax of {@code count} permanents on every spell (none when
     * 0) and grants no spell casualty or conspire.
     */
    private static CastingCostService costsImposingSacrifices(int count) {
        CastingCostService costs = mock(CastingCostService.class);
        when(costs.imposedSacrificeForSpell(any(), any())).thenReturn(count == 0 ? Optional.empty()
                : Optional.of(SacrificePermanentCost.of(count, new PermanentIsLandPredicate(), "a land")));
        return costs;
    }

    private Card graveyardCard(UUID ownerId, FlashbackCast flashback) {
        Card spell = new Card();
        if (flashback != null) {
            spell.addCastingOption(flashback);
        }
        gameData.playerGraveyards.put(ownerId, new java.util.ArrayList<>(List.of(spell)));
        return spell;
    }

    @Test
    @DisplayName("A keyed payment is refused while its cost isn't listed")
    void unlistedKeyRefused() {
        assertThatThrownBy(() -> castCosts(null).validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost KICKER 0 to pay");
    }

    @Test
    @DisplayName("A keyed payment of a cost the cast's choices don't list is refused")
    void keyOutsideChoicesRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false), List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A keyed payment fitting its listed cost passes")
    void fittingPaymentPasses() {
        assertThatCode(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT)))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A keyed payment naming objects its listed cost doesn't take is refused")
    void misfitRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(KICKER, List.of(PERMANENT, UUID.randomUUID())))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The cost KICKER 0 takes one permanent, not 2");
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.handCard(KICKER, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The cost KICKER 0 takes no hand card");
    }

    @Test
    @DisplayName("A keyed payment is refused when no card is being cast")
    void noCardRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), null, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An alternative cost lists each of its costs that takes objects as its own part, in order")
    void alternativeCostListsItsObjectCostsInOrder() {
        HandAlternativeCost alternative = HandAlternativeCost.printed(new AlternateHandCast("{1}", List.of(
                SacrificePermanentCost.of(2, null, "permanents"), new PayLifeCost(2),
                new ExileCardFromHandCost(null, "blue", 2), new DiscardCardTypeCost(null, null),
                new DiscardCardTypeCost(null, null), new ExileCardsFromGraveyardCost(1, null))));

        assertThat(CastCosts.alternativeCostParts(alternative))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action, CastCosts.PayableCost::count,
                        CastCosts.PayableCost::permanents, CastCosts.PayableCost::handCards,
                        CastCosts.PayableCost::graveyardCards)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternativeCost(0), CostAction.SACRIFICE, 2,
                                Takes.ANY, Takes.NONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternativeCost(1), CostAction.EXILE_FROM_HAND, 2,
                                Takes.NONE, Takes.ANY, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternativeCost(2), CostAction.DISCARD, 1,
                                Takes.NONE, Takes.ONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternativeCost(3), CostAction.DISCARD, 1,
                                Takes.NONE, Takes.ONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternativeCost(4),
                                CostAction.EXILE_FROM_GRAVEYARD, 1, Takes.NONE, Takes.NONE, Takes.ANY));
    }

    @Test
    @DisplayName("Collecting evidence and a permission's waterbend each take their objects as an alternative cost part")
    void evidenceAndWaterbendAreAlternativeParts() {
        HandAlternativeCost evidence = HandAlternativeCost.granted(
                HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE, new AlternateHandCast(List.of()),
                new CollectEvidenceCost(4));
        HandAlternativeCost waterbend = HandAlternativeCost.exileMana(HandAlternativeCost.Source.EXILE_WATERBEND,
                "{3}");

        assertThat(CastCosts.alternativeCostParts(evidence)).singleElement().satisfies(part -> {
            assertThat(part.key()).isEqualTo(CostKey.alternativeCost(0));
            assertThat(part.action()).isEqualTo(CostAction.EXILE_FROM_GRAVEYARD);
            assertThat(part.graveyardCards()).isEqualTo(Takes.ANY);
        });
        assertThat(CastCosts.alternativeCostParts(waterbend)).singleElement().satisfies(part -> {
            assertThat(part.action()).isEqualTo(CostAction.TAP);
            assertThat(part.permanents()).isEqualTo(Takes.ANY);
        });
        assertThat(CastCosts.alternativeCostParts(HandAlternativeCost.exileMana(
                HandAlternativeCost.Source.FORETELL, "{1}"))).isEmpty();
    }

    @Test
    @DisplayName("A cast lists the parts of the alternative cost it pays, and none when it pays none")
    void castListsThePaidAlternativeCostsParts() {
        HandAlternativeCost alternative = HandAlternativeCost.printed(new AlternateHandCast(List.of(
                new TapMultiplePermanentsCost(1, null))));
        CastCosts castCosts = castCosts(null);

        assertThat(castCosts.payableCosts(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(alternative, CastSource.OWN_HAND, false, false)))
                .extracting(CastCosts.PayableCost::key).containsExactly(CostKey.alternativeCost(0));
        assertThatThrownBy(() -> castCosts.validate(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false),
                List.of(CostPayment.permanent(CostKey.alternativeCost(0), PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An object an alternative cost takes pays no other cost, a permanent it taps included")
    void alternativeCostObjectNamedTwiceIsRefused() {
        card.addStaticEffect(new KickerEffect(new PermanentIsLandPredicate(), "a land"));
        card.addCastingCost(new BeholdAndExileCost(CardSubtype.DRAGON));
        HandAlternativeCost alternative = HandAlternativeCost.printed(new AlternateHandCast(List.of(
                new TapMultiplePermanentsCost(1, null))));
        CastCosts.CastChoices choices = new CastCosts.CastChoices(alternative, CastSource.OWN_HAND, true, false);
        CastCosts castCosts = imposingCastCosts();
        CostPayment tapped = CostPayment.permanent(CostKey.alternativeCost(0), PERMANENT);

        assertThatThrownBy(() -> castCosts.validate(gameData, UUID.randomUUID(), card, choices,
                List.of(tapped, CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, List.of(PERMANENT)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The costs ALTERNATIVE 0 and IMPOSED 0 can't both be paid with one object");
        assertThatThrownBy(() -> castCosts.validate(gameData, UUID.randomUUID(), card, choices,
                List.of(tapped, CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> castCosts.validate(gameData, UUID.randomUUID(), card, choices,
                List.of(tapped, CostPayment.permanent(CostKey.additional(0), PERMANENT))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A spell's own additional costs are listed at their position, costs taking no objects counted too")
    void additionalCostsListedAtTheirPosition() {
        card.addCastingCost(new PayLifeCost(2));
        card.addCastingCost(new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land"));
        card.addCastingCost(new DiscardCardTypeCost(null, null, 2));
        card.addCastingCost(new ExileCardsFromGraveyardCost(3, null));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action, CastCosts.PayableCost::count,
                        CastCosts.PayableCost::permanents, CastCosts.PayableCost::handCards,
                        CastCosts.PayableCost::graveyardCards)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(1), CostAction.SACRIFICE, 1,
                                Takes.ONE, Takes.NONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(2), CostAction.DISCARD, 2,
                                Takes.NONE, Takes.ANY, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(3),
                                CostAction.EXILE_FROM_GRAVEYARD, 3, Takes.NONE, Takes.NONE, Takes.ANY));
    }

    @Test
    @DisplayName("Each side of an \"[A] or [B]\" cost is listed under its side, those paying life or mana taking nothing")
    void anyOfSidesListedUnderTheirSide() {
        card.addCastingCost(AnyOfCost.of(new DiscardCardTypeCost(null, null), new PayManaCost("{5}")));
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(3),
                new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land")));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action,
                        CastCosts.PayableCost::permanents, CastCosts.PayableCost::handCards)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0),
                                CostAction.DISCARD, Takes.NONE, Takes.ONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1),
                                CostAction.PAY_MANA, Takes.NONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 0),
                                CostAction.PAY_LIFE, Takes.NONE, Takes.NONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 1),
                                CostAction.SACRIFICE, Takes.ONE, Takes.NONE));
    }

    @Test
    @DisplayName("A spell's own life or mana payment that isn't a side of an \"[A] or [B]\" cost has no part")
    void plainLifeOrManaCostHasNoPart() {
        card.addCastingCost(new PayLifeCost(2));
        card.addCastingCost(new DiscardCardTypeCost(null, null));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .extracting(CastCosts.PayableCost::key)
                .containsExactly(CostKey.additional(1));
    }

    @Test
    @DisplayName("A payment naming nothing keyed to a side taking no object is valid and announces that side")
    void emptyPaymentAnnouncesAnObjectlessSide() {
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(3), new DiscardCardTypeCost(null, null)));
        List<CostPayment> payments = List.of(CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0)));

        castCosts(null).validate(gameData, UUID.randomUUID(), card, NO_CHOICES, payments);

        assertThat(CastCosts.announcedSides(payments)).isEqualTo(java.util.Map.of(0, 0));
    }

    @Test
    @DisplayName("A payment naming nothing keyed to a side taking objects announces that side and names none of them")
    void emptyPaymentAnnouncesASideTakingObjects() {
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(3), new DiscardCardTypeCost(null, null)));

        AdditionalCosts.Part part = announced(List.of(),
                CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1))).parts().getFirst();

        assertThat(part.cost()).isEqualTo(new DiscardCardTypeCost(null, null));
        assertThat(part.objects().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("Announcing two sides of one \"[A] or [B]\" cost is refused, the sides of two costs are not")
    void twoSidesOfOneCostAreRefused() {
        assertThatThrownBy(() -> CastCosts.announcedSides(List.of(
                CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0)),
                CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1)))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(CastCosts.announcedSides(List.of(
                CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0)),
                CostPayment.none(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 0)))))
                .isEqualTo(java.util.Map.of(0, 0, 1, 0));
    }

    @Test
    @DisplayName("A cost-reducing sacrifice is listed after the spell's own additional costs")
    void costReductionListedAfterTheOwnCosts() {
        card.addCastingCost(new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land"));
        card.addStaticEffect(new SacrificeCreaturesForCostReductionEffect(2));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action,
                        CastCosts.PayableCost::permanents)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(0), CostAction.SACRIFICE, Takes.ONE),
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(1), CostAction.SACRIFICE, Takes.ANY));
    }

    @Test
    @DisplayName("The costs inside a modal spell's modes are listed after its own costs, mode by mode")
    void modeCostsListedAfterTheOwnCosts() {
        card.addCastingCost(new DiscardCardTypeCost(null, null));
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Sacrifice", List.of(
                        new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land"), new GainLifeEffect(1))),
                new ChooseOneEffect.ChooseOneOption("Gain", new GainLifeEffect(2)))));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .extracting(CastCosts.PayableCost::key, CastCosts.PayableCost::action)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(0), CostAction.DISCARD),
                        org.assertj.core.groups.Tuple.tuple(CostKey.additional(1), CostAction.SACRIFICE));
    }

    @Test
    @DisplayName("A behold is listed as a part that takes one permanent or one hand card")
    void beholdPart() {
        card.addCastingCost(new BeholdAndExileCost(CardSubtype.DRAGON));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .singleElement().satisfies(part -> {
                    assertThat(part.key()).isEqualTo(CostKey.additional(0));
                    assertThat(part.action()).isEqualTo(CostAction.BEHOLD);
                    assertThat(part.permanents()).isEqualTo(Takes.ONE);
                    assertThat(part.handCards()).isEqualTo(Takes.ONE);
                    assertThat(part.label()).isEqualTo("Behold a dragon");
                });
    }

    @Test
    @DisplayName("A \"behold a [subtype] or pay {N}\" cost names a permanent or hand card, or none")
    void beholdInsteadOfManaPart() {
        card.addCastingCost(new DiscardCardTypeCost(null, null));
        card.addCastingCost(BeholdCost.orPayMana(CardSubtype.MERFOLK, "{2}"));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .last().satisfies(part -> {
                    assertThat(part.key()).isEqualTo(CostKey.additional(1));
                    assertThat(part.action()).isEqualTo(CostAction.BEHOLD);
                    assertThat(part.permanents()).isEqualTo(Takes.ANY);
                    assertThat(part.handCards()).isEqualTo(Takes.ANY);
                });
    }

    @Test
    @DisplayName("A \"reveal a [subtype] card or pay {N}\" cost lists a side that reveals a hand card and one of mana")
    void revealOrPayManaListsBothSides() {
        card.addCastingCost(AnyOfCost.of(new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.ELF), "Elf"),
                new PayManaCost("{3}")));

        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card, NO_CHOICES))
                .satisfiesExactly(reveal -> {
                    assertThat(reveal.key()).isEqualTo(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0));
                    assertThat(reveal.action()).isEqualTo(CostAction.REVEAL);
                    assertThat(reveal.label()).isEqualTo("Reveal an Elf card from your hand");
                    assertThat(reveal.handCards()).isEqualTo(Takes.ONE);
                }, mana -> assertThat(mana.action()).isEqualTo(CostAction.PAY_MANA));
    }

    @Test
    @DisplayName("Naming both sides of one \"[A] or [B]\" cost is refused")
    void bothSidesRefused() {
        card.addCastingCost(AnyOfCost.of(new DiscardCardTypeCost(null, null),
                new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land")));

        assertThatThrownBy(() -> castCosts(null).validate(gameData, UUID.randomUUID(), card, NO_CHOICES,
                List.of(CostPayment.handCard(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0), 0),
                        CostPayment.permanent(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1), PERMANENT))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Choose only one additional cost payment");
    }

    @Test
    @DisplayName("An additional cost's payment is refused under a key its cost isn't listed at")
    void additionalPaymentUnderAnotherKeyRefused() {
        card.addCastingCost(AnyOfCost.of(new DiscardCardTypeCost(null, null), new PayManaCost("{5}")));

        assertThatThrownBy(() -> castCosts(null).validate(gameData, UUID.randomUUID(), card, NO_CHOICES,
                List.of(CostPayment.handCard(CostKey.additional(0), 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost ADDITIONAL 0 to pay");
    }

    /** The additional costs of the card as a cast with {@code payments} announces them, {@code granted} given to it. */
    private AdditionalCosts announced(List<CostEffect> granted, CostPayment... payments) {
        List<CostEffect> costs = new java.util.ArrayList<>(ADDITIONAL_COSTS.costsOf(gameData, UUID.randomUUID(), card));
        costs.addAll(granted);
        return announced(costs, granted.size(), payments);
    }

    private AdditionalCosts announced(List<CostEffect> costs, int granted, CostPayment... payments) {
        return CastCosts.announcedCosts(card, costs, granted,
                CastRequest.forCard(0).costPayments(List.of(payments)).build(), CostObjects.NONE,
                List.of(HAND_CARD, OTHER_HAND_CARD), List.of(GRAVEYARD_CARD));
    }

    private static final Card HAND_CARD = new Card();
    private static final Card OTHER_HAND_CARD = new Card();
    private static final Card GRAVEYARD_CARD = new Card();

    @Test
    @DisplayName("Each cost has the objects of the payment under its key, cards by their index, and the side announced")
    void announcedCostsHaveTheirObjects() {
        card.addCastingCost(new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land"));
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(3), new DiscardCardTypeCost(null, null)));
        card.addCastingCost(new ExileCardsFromGraveyardCost(1, null));

        AdditionalCosts costs = announced(List.of(), CostPayment.permanent(CostKey.additional(0), PERMANENT),
                CostPayment.handCard(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 1), 1),
                CostPayment.graveyardCards(CostKey.additional(2), List.of(0)));

        assertThat(costs.parts()).extracting(AdditionalCosts.Part::objects).containsExactly(
                CostObjects.permanents(List.of(PERMANENT)), CostObjects.handCards(List.of(OTHER_HAND_CARD)),
                CostObjects.graveyardCards(List.of(GRAVEYARD_CARD)));
        assertThat(costs.parts().get(1).chosenFrom()).isEqualTo(card.getCastingCosts().get(1));
    }

    @Test
    @DisplayName("Two equal costs each have the objects named for their own place")
    void equalCostsAreToldApart() {
        card.addCastingCost(SacrificePermanentCost.creature());
        card.addCastingCost(SacrificePermanentCost.creature());

        assertThat(announced(List.of(), CostPayment.permanent(CostKey.additional(1), PERMANENT)).parts())
                .extracting(AdditionalCosts.Part::objects)
                .containsExactly(CostObjects.NONE, CostObjects.permanents(List.of(PERMANENT)));
    }

    @Test
    @DisplayName("A granted cost is keyed after the spell's own costs, and a chosen mode's after the granted ones")
    void grantedAndModeCostsAreKeyedInThatOrder() {
        CostEffect mode = SacrificePermanentCost.creature();
        CostEffect otherMode = new DiscardCardTypeCost(null, null);
        card.addCastingCost(new PayLifeCost(1));
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Discard", List.of(otherMode)),
                new ChooseOneEffect.ChooseOneOption("Sacrifice", List.of(mode)))));
        CostEffect granted = new DelveCost();

        AdditionalCosts costs = announced(List.of(card.getCastingCosts().getFirst(), mode, granted), 1,
                CostPayment.graveyardCards(CostKey.additional(1), List.of(0)),
                CostPayment.permanent(CostKey.additional(3), PERMANENT));

        assertThat(costs.objectsOf(SacrificePermanentCost.class))
                .isEqualTo(CostObjects.permanents(List.of(PERMANENT)));
        assertThat(costs.objectsOf(DelveCost.class)).isEqualTo(CostObjects.graveyardCards(List.of(GRAVEYARD_CARD)));
    }

    @Test
    @DisplayName("A payment naming a card that isn't in the hand is refused")
    void cardOutsideTheHandIsRefused() {
        card.addCastingCost(new DiscardCardTypeCost(null, null));

        assertThatThrownBy(() -> announced(List.of(), CostPayment.handCard(CostKey.additional(0), 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A sacrifice tax a permanent imposes is one IMPOSED part asking for every sacrifice")
    void imposedSacrificeListedAsOnePart() {
        CastingCostService costs = costsImposingSacrifices(2);

        List<CastCosts.PayableCost> parts = new CastCosts(null, ADDITIONAL_COSTS, costs)
                .payableCosts(gameData, UUID.randomUUID(), card, offering(null, CastSource.OWN_HAND));

        assertThat(parts).extracting(CastCosts.PayableCost::key).containsExactly(CastCosts.IMPOSED_SACRIFICE);
        assertThat(parts.getFirst().action()).isEqualTo(CostAction.SACRIFICE);
        assertThat(parts.getFirst().count()).isEqualTo(2);
        assertThat(parts.getFirst().permanents()).isEqualTo(Takes.ANY);
        assertThat(castCosts(null).payableCosts(gameData, UUID.randomUUID(), card,
                offering(null, CastSource.OWN_HAND))).isEmpty();
    }

    @Test
    @DisplayName("Each casualty instance granted to the spell is its own part sacrificing one creature")
    void grantedCasualtiesListedPerInstance() {
        CastingCostService costs = costsImposingSacrifices(0);
        when(costs.spellCastingAbilityGrantValues(any(), any(), any(), eq(Keyword.CASUALTY), eq(Zone.HAND)))
                .thenReturn(List.of(2, 3));

        List<CastCosts.PayableCost> parts = new CastCosts(null, ADDITIONAL_COSTS, costs)
                .payableCosts(gameData, UUID.randomUUID(), card, offering(null, CastSource.OWN_HAND));

        assertThat(parts).extracting(CastCosts.PayableCost::key).containsExactly(
                CostKey.of(CostKey.Group.CASUALTY, 0), CostKey.of(CostKey.Group.CASUALTY, 1));
        assertThat(parts).extracting(CastCosts.PayableCost::action)
                .containsOnly(CostAction.SACRIFICE);
        assertThat(parts).extracting(CastCosts.PayableCost::permanents).containsOnly(Takes.ONE);
        assertThat(parts.get(1).label()).contains("power 3 or greater");
    }

    @Test
    @DisplayName("A spell's own conspire and each granted one are parts tapping two creatures each")
    void conspiresListedPerInstance() {
        CastingCostService costs = costsImposingSacrifices(0);
        when(costs.spellCastingAbilityGrantValues(any(), any(), any(), eq(Keyword.CONSPIRE), eq(Zone.HAND)))
                .thenReturn(List.of(0));
        card.setKeywords(Set.of(Keyword.CONSPIRE));

        List<CastCosts.PayableCost> parts = new CastCosts(null, ADDITIONAL_COSTS, costs)
                .payableCosts(gameData, UUID.randomUUID(), card, offering(null, CastSource.OWN_HAND));

        assertThat(parts).extracting(CastCosts.PayableCost::key).containsExactly(
                CostKey.of(CostKey.Group.CONSPIRE, 0), CostKey.of(CostKey.Group.CONSPIRE, 1));
        assertThat(parts).extracting(CastCosts.PayableCost::action).containsOnly(CostAction.TAP);
        assertThat(parts).extracting(CastCosts.PayableCost::count).containsOnly(2);
    }

    @Test
    @DisplayName("An instant lists the cards it may reveal to splice, then the permanents each revealed card's cost takes")
    void spliceListsRevealThenRevealedCosts() {
        UUID playerId = UUID.randomUUID();
        card.setType(CardType.INSTANT);
        card.setSubtypes(List.of(CardSubtype.ARCANE));
        gameData.playerHands.put(playerId, new ArrayList<>(List.of(card,
                spliceCard(ReturnPermanentToHandCost.youControl(new PermanentIsCreaturePredicate(), "creature you control")),
                spliceCard(SacrificePermanentCost.of(2, new PermanentIsLandPredicate(), "lands")),
                spliceCard(new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate())))));

        List<CastCosts.PayableCost> parts = castCosts(null).payableCosts(gameData, playerId, card,
                splicing(List.of(2, 1)));

        assertThat(parts).extracting(CastCosts.PayableCost::key).containsExactly(CastCosts.SPLICE_REVEAL,
                CostKey.of(CostKey.Group.SPLICE, 1), CostKey.of(CostKey.Group.SPLICE, 2));
        assertThat(parts).extracting(CastCosts.PayableCost::action)
                .containsExactly(CostAction.REVEAL, CostAction.SACRIFICE, CostAction.RETURN_TO_HAND);
        assertThat(parts).extracting(CastCosts.PayableCost::count).containsExactly(0, 2, 1);
        assertThat(parts.getFirst().handCards()).isEqualTo(Takes.ANY);
    }

    private static CastCosts.CastChoices splicing(List<Integer> handCards) {
        return new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false, List.of(), handCards);
    }

    @Test
    @DisplayName("An instant with no splice card in hand lists only its reveal; a creature spell lists no splice")
    void spliceRevealOnlyForInstantsAndSorceries() {
        UUID playerId = UUID.randomUUID();
        card.setType(CardType.SORCERY);

        assertThat(castCosts(null).payableCosts(gameData, playerId, card, offering(null, CastSource.OWN_HAND)))
                .extracting(CastCosts.PayableCost::key).containsExactly(CastCosts.SPLICE_REVEAL);

        Card creature = new Card();
        creature.setType(CardType.CREATURE);
        assertThat(castCosts(null).payableCosts(gameData, playerId, creature,
                offering(null, CastSource.OWN_HAND))).isEmpty();
    }

    @Test
    @DisplayName("Splice permanents are named for the costs that take them, in order, extra ones for the last cost")
    void splicePermanentsAreNamedPerCost() {
        SpliceEffect sacrificing = new SpliceEffect(CardSubtype.ARCANE,
                List.of(SacrificePermanentCost.of(2, new PermanentIsLandPredicate(), "lands")));
        SpliceEffect lifePaying = new SpliceEffect(CardSubtype.ARCANE, List.of(new PayLifeCost(1)));
        SpliceEffect returning = new SpliceEffect(CardSubtype.ARCANE, List.of(
                ReturnPermanentToHandCost.youControl(new PermanentIsCreaturePredicate(), "creature you control")));
        UUID land = UUID.randomUUID();
        UUID otherLand = UUID.randomUUID();
        UUID extra = UUID.randomUUID();
        List<SpliceEffect> revealed = List.of(sacrificing, lifePaying, returning);

        assertThat(CastCosts.splicePayments(revealed, List.of(land, otherLand, PERMANENT, extra))).containsExactly(
                CostPayment.permanents(CostKey.of(CostKey.Group.SPLICE, 1), List.of(land, otherLand)),
                CostPayment.permanents(CostKey.of(CostKey.Group.SPLICE, 2), List.of(PERMANENT, extra)));
        assertThat(CastCosts.splicePayments(revealed, List.of(land))).containsExactly(
                CostPayment.permanents(CostKey.of(CostKey.Group.SPLICE, 1), List.of(land)));
        assertThat(CastCosts.splicePayments(List.of(lifePaying), List.of(land))).isEmpty();
    }

    @Test
    @DisplayName("Each cost gets the permanents its own part's payment names, equal costs apart, the others none")
    void chosenCostsTakeTheirOwnPayments() {
        CostEffect sacrifice = SacrificePermanentCost.creature();
        CostEffect sameSacrifice = SacrificePermanentCost.creature();
        CostEffect life = new PayLifeCost(1);
        List<CostEffect> costs = List.of(sacrifice, life, sameSacrifice);
        UUID other = UUID.randomUUID();

        assertThat(CastCosts.chosenCosts(costs, CastCosts.parts(costs), List.of(
                CostPayment.permanent(CostKey.permission(1), other),
                CostPayment.permanent(CostKey.permission(0), PERMANENT)), List.of(), List.of())).containsExactly(
                new ChosenCost(sacrifice, CostObjects.permanents(List.of(PERMANENT))),
                new ChosenCost(life, CostObjects.NONE),
                new ChosenCost(sameSacrifice, CostObjects.permanents(List.of(other))));
        assertThat(CastCosts.chosenCosts(costs, CastCosts.parts(costs), List.of(), List.of(), List.of()))
                .isEqualTo(ChosenCost.withoutObjects(costs));
    }

    @Test
    @DisplayName("A cost gets the hand and graveyard cards its payment names, and one naming no card there is refused")
    void chosenCostsNameCards() {
        CostEffect discard = new DiscardCardTypeCost(null, null);
        CostEffect exile = new ExileCardsFromGraveyardCost(2, null);
        List<CostEffect> costs = List.of(discard, exile);
        Card inHand = new Card();
        List<Card> graveyard = List.of(new Card(), new Card(), new Card());

        assertThat(CastCosts.chosenCosts(costs, CastCosts.parts(costs), List.of(
                CostPayment.handCard(CostKey.permission(0), 1),
                CostPayment.graveyardCards(CostKey.permission(1), List.of(2, 0))), List.of(new Card(), inHand),
                graveyard)).containsExactly(
                new ChosenCost(discard, CostObjects.handCards(List.of(inHand))),
                new ChosenCost(exile, CostObjects.graveyardCards(List.of(graveyard.get(2), graveyard.get(0)))));
        assertThatThrownBy(() -> CastCosts.chosenCosts(costs, CastCosts.parts(costs),
                List.of(CostPayment.handCard(CostKey.permission(0), 2)), List.of(new Card(), inHand), graveyard))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("One card can't be discarded or exiled for two costs of a cast")
    void oneCardCantMoveForTwoCosts() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, new FlashbackCast("{1}", List.of(new DiscardCardTypeCost(null, null),
                new DiscardCardTypeCost(null, null), new ExileCardsFromGraveyardCost(1, null),
                new ExileCardsFromGraveyardCost(1, null))));
        CastCosts.CastChoices choices = offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
                GraveyardCastPermission.Kind.FLASHBACK.id()));

        assertThatThrownBy(() -> castCosts(null).validate(gameData, ownerId, spell, choices, List.of(
                CostPayment.handCard(CostKey.permission(0), 0), CostPayment.handCard(CostKey.permission(1), 0))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("with one object");
        assertThatThrownBy(() -> castCosts(null).validate(gameData, ownerId, spell, choices, List.of(
                CostPayment.graveyardCards(CostKey.permission(2), List.of(1)),
                CostPayment.graveyardCards(CostKey.permission(3), List.of(1)))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("with one object");
        castCosts(null).validate(gameData, ownerId, spell, choices, List.of(
                CostPayment.handCard(CostKey.permission(0), 0), CostPayment.handCard(CostKey.permission(1), 1),
                CostPayment.graveyardCards(CostKey.permission(2), List.of(0)),
                CostPayment.graveyardCards(CostKey.permission(3), List.of(1))));
    }

    @Test
    @DisplayName("A permanent a kicker taps may then be sacrificed for casualty, but not revealed-and-tapped for splice")
    void kickerTappedPermanentMayPayCasualtyButNotSplice() {
        CastingCostService costs = costsImposingSacrifices(0);
        when(costs.spellCastingAbilityGrantValues(any(), any(), any(), eq(Keyword.CASUALTY), eq(Zone.HAND)))
                .thenReturn(List.of(1));
        UUID playerId = UUID.randomUUID();
        card.setType(CardType.INSTANT);
        card.setSubtypes(List.of(CardSubtype.ARCANE));
        card.addStaticEffect(KickerEffect.tap(new PermanentIsLandPredicate(), "land"));
        Card spliceCard = spliceCard(new TapMultiplePermanentsCost(1, null));
        gameData.playerHands.put(playerId, new ArrayList<>(List.of(card, spliceCard)));
        CastCosts castCosts = new CastCosts(null, ADDITIONAL_COSTS, costs);
        CastCosts.CastChoices choices = new CastCosts.CastChoices(null, CastSource.OWN_HAND, true, false, List.of(), List.of(1));

        assertThatCode(() -> castCosts.validate(gameData, playerId, card, choices,
                List.of(CostPayment.permanent(CostKey.of(CostKey.Group.CASUALTY, 0), PERMANENT),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> castCosts.validate(gameData, playerId, card, choices,
                List.of(CostPayment.permanents(CostKey.of(CostKey.Group.SPLICE, 1), List.of(PERMANENT)),
                        CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The costs KICKER 0 and SPLICE 1 can't both be paid with one object");
    }

    private static Card spliceCard(CostEffect cost) {
        Card spliceCard = new Card();
        spliceCard.addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, List.of(cost)));
        return spliceCard;
    }

    @Test
    @DisplayName("A cost only an ability pays is refused as a spell's cost instead of being left unpaid")
    void refusesACostNoSpellPays() {
        assertThatThrownBy(() -> CastCosts.parts(List.of(new CrewCost(2)))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("X is part of a cost that takes X objects, not of one with a fixed number")
    void saysWhichCostsIncludeX() {
        assertThat(SacrificePermanentCost.x(null).paidWith().includesX()).isTrue();
        assertThat(new DiscardXCardsCost().paidWith().includesX()).isTrue();
        assertThat(ExileCardsFromGraveyardCost.x().paidWith().includesX()).isTrue();
        assertThat(SacrificePermanentCost.of(2, null, "creatures").paidWith().includesX()).isFalse();
        assertThat(ExileCardsFromGraveyardCost.anyNumberWithCardTypes(4).paidWith().includesX()).isFalse();
    }
}
