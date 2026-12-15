package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Takes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("The costs a cast may name objects for")
class CastCostsTest {

    private static final UUID PERMANENT = UUID.randomUUID();
    private static final CostKey KICKER = CostKey.of(CostKey.Group.KICKER, 0);
    private static final CastCosts.CastChoices CHOICES = new CastCosts.CastChoices(null, null, true, false);

    private final GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "creator");
    private final Card card = new Card();

    /** The enumeration listing one kicker cost that takes one permanent, as a group lists its costs. */
    private static final CastCosts ONE_KICKER_PERMANENT = new CastCosts(null) {
        @Override
        public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
            return choices.kicked()
                    ? List.of(new PayableCost(KICKER, "Sacrifice a creature", null, CostAction.SACRIFICE, 1,
                            Takes.ONE, Takes.NONE, Takes.NONE))
                    : List.of();
        }
    };

    @Test
    @DisplayName("No cost is listed yet for a cast from hand")
    void listsNothingForHandCast() {
        assertThat(new CastCosts(null).payableCosts(gameData, UUID.randomUUID(), card,
                CastCosts.CastChoices.offering("evoke", null))).isEmpty();
    }

    @Test
    @DisplayName("A flashback lists each cost of its own that takes objects as a permission part, in order")
    void flashbackListsItsObjectCostsInOrder() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, new FlashbackCast(List.of(new ManaCastingCost("{1}{R}"),
                new SacrificePermanentsCost(1, null), new TapUntappedPermanentsCost(2, null),
                new DiscardCardCastingCost())));

        List<CastCosts.PayableCost> parts = new CastCosts(null).payableCosts(gameData, ownerId, spell,
                CastCosts.CastChoices.offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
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
        Card spell = graveyardCard(ownerId, new FlashbackCast(List.of(new ManaCastingCost("{1}"),
                new ExileNCardsFromGraveyardCastingCost(null, "other cards", 3),
                ExileNCardsFromGraveyardCastingCost.anyNumberWithCardTypes(4))));

        List<CastCosts.PayableCost> parts = new CastCosts(null).payableCosts(gameData, ownerId, spell,
                CastCosts.CastChoices.offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
                        GraveyardCastPermission.Kind.FLASHBACK.id())));

        assertThat(parts).extracting(CastCosts.PayableCost::action)
                .containsOnly(CostAction.EXILE_FROM_GRAVEYARD);
        assertThat(parts).extracting(CastCosts.PayableCost::count).containsExactly(3, 0);
        assertThat(parts).extracting(CastCosts.PayableCost::label)
                .containsExactly("Exile 3 other cards", "Exile any number of other cards");
    }

    @Test
    @DisplayName("Retrace lists its discard of one land card as the permission's only part")
    void retraceListsItsDiscard() {
        UUID ownerId = UUID.randomUUID();
        Card spell = graveyardCard(ownerId, null);

        List<CastCosts.PayableCost> parts = new CastCosts(null).payableCosts(gameData, ownerId, spell,
                CastCosts.CastChoices.offering(null, new CastSource.Graveyard(ownerId, spell.getId(),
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

        assertThatThrownBy(() -> new CastCosts(null).validate(gameData, ownerId, card,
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
        when(permissions.findAdditionalCounterCostFromSource(gameData, playerId, card.getId()))
                .thenReturn(OptionalInt.of(1));

        List<CastCosts.PayableCost> parts = new CastCosts(permissions).payableCosts(gameData, playerId, card,
                CastCosts.CastChoices.offering(null, new CastSource.Exile(card.getId(), Zone.EXILE)));

        assertThat(parts).singleElement().satisfies(part -> {
            assertThat(part.key()).isEqualTo(CostKey.permission(0));
            assertThat(part.action()).isEqualTo(CostAction.REMOVE_COUNTERS);
            assertThat(part.permanents()).isEqualTo(Takes.ANY);
        });
    }

    @Test
    @DisplayName("Objects are read from each part's own payment, joined in the order of the parts")
    void objectsForJoinsPartsInOrder() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        List<CastCosts.PayableCost> parts = CastCosts.parts(List.of(new SacrificePermanentsCost(1, null),
                new TapUntappedPermanentsCost(1, null), new SacrificePermanentsCost(1, null)));

        CastCosts.PartObjects sacrificed = CastCosts.objectsFor(parts, List.of(
                CostPayment.permanent(CostKey.permission(2), second), CostPayment.permanent(CostKey.permission(1),
                        UUID.randomUUID()), CostPayment.permanent(CostKey.permission(0), first)),
                SacrificePermanentsCost.class);

        assertThat(sacrificed.permanents()).containsExactly(first, second);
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
        assertThatThrownBy(() -> new CastCosts(null).validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost KICKER 0 to pay");
    }

    @Test
    @DisplayName("A keyed payment of a cost the cast's choices don't list is refused")
    void keyOutsideChoicesRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(null, null, false, false), List.of(CostPayment.permanent(KICKER, PERMANENT))))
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
    @DisplayName("Payments named by an id are left to the routes that read them")
    void idPaymentsIgnored() {
        assertThatCode(() -> new CastCosts(null).validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(CostId.SACRIFICE, PERMANENT)))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A keyed payment is refused when no card is being cast")
    void noCardRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), null, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
