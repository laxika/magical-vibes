package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreeCastCostIncreaseSupportTest {

    @Mock private CastingCostService castingCostService;
    @Mock private PotentialManaService potentialManaService;
    @Mock private SpellCastingService spellCastingService;
    @Mock private PlayerInputService playerInputService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private GameQueryService gameQueryService;
    @Mock private CastingPermissionService castingPermissionService;

    private FreeCastCostIncreaseSupport support;
    private GameData gd;
    private UUID casterId;
    private Card card;

    @BeforeEach
    void setUp() {
        support = new FreeCastCostIncreaseSupport(castingCostService, potentialManaService);
        ReflectionTestUtils.setField(support, "spellCastingService", spellCastingService);
        ReflectionTestUtils.setField(support, "playerInputService", playerInputService);
        ReflectionTestUtils.setField(support, "permanentRemovalService", permanentRemovalService);
        ReflectionTestUtils.setField(support, "gameQueryService", gameQueryService);
        ReflectionTestUtils.setField(support, "castingPermissionService", castingPermissionService);
        casterId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", casterId, "Player1");
        card = new Card();
        card.setName("Revealed sorcery");
        card.setType(CardType.SORCERY);
    }

    private static PayFreeCastCostIncreaseEffect.LibraryCast paidLibraryCast(int genericMana) {
        return new PayFreeCastCostIncreaseEffect.LibraryCast(UUID.randomUUID(), null, false, false,
                Integer.MAX_VALUE, PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_TOP)
                .payingRatherThanManaCost(genericMana);
    }

    @Test
    @DisplayName("A paid cast pays its base cost with its cost changes from the pool when the pool covers them")
    void paidCastPaysTheBaseFromThePool() {
        when(spellCastingService.payFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(true);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrAsk(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(1));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.PAID);
    }

    @Test
    @DisplayName("A paid cast the pool can't cover asks for the base cost plus its cost increase")
    void paidCastAsksForTheBasePlusTheIncrease() {
        when(spellCastingService.payFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(1);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.COLORLESS, 2);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrAsk(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(1));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.ASKED);
        PendingMayAbility question = gd.pendingMayAbilities.getFirst();
        assertThat(question.manaCost()).isEqualTo("{2}");
        assertThat(question.description().renderPublic()).doesNotContain("cost increase");
        verify(playerInputService).processNextMayAbility(gd);
    }

    @Test
    @DisplayName("A paid cast whose base cost with its increase exceeds every source can't be cast")
    void paidCastBeyondThePotentialManaIsUnpayable() {
        when(spellCastingService.payFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(1);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.COLORLESS, 1);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrAsk(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(1));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.UNPAYABLE);
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("A cost reduction lowers the base cost of a paid cast")
    void reductionLowersTheBaseCost() {
        when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(-1);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(new VirtualManaPool());

        assertThat(support.payableWithManaAbilities(gd, casterId, card, Zone.LIBRARY, 1)).isTrue();
    }

    @Test
    @DisplayName("A payment deferred to the target choice keeps its paid cast's base cost")
    void deferredPaymentKeepsTheBaseCost() {
        when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1)).thenReturn(false);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(0);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.COLORLESS, 1);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrDefer(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(1));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.DEFERRED);
        assertThat(gd.freeCastCostIncreasesAfterTargets.get(card.getId()).origin().baseGenericCost()).isEqualTo(1);
    }

    @Test
    @DisplayName("A targeted spell's cost increase the pool covers is still left for its target choice, paying nothing yet")
    void poolPayableIncreaseIsDeferredToTheTargets() {
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(1);
        when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 0)).thenReturn(true);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrDefer(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(0));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.DEFERRED);
        assertThat(gd.freeCastCostIncreasesAfterTargets).containsKey(card.getId());
        verify(spellCastingService, never()).payFreeCastCostIncreases(any(), any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("A targeted spell with no cost increase has nothing to pay and leaves nothing for its target choice")
    void noIncreaseIsPaidAtOnce() {
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.LIBRARY)).thenReturn(0);

        FreeCastCostIncreaseSupport.Payment payment = support.payOrDefer(gd, casterId, card, card.getId(),
                Zone.LIBRARY, paidLibraryCast(0));

        assertThat(payment).isEqualTo(FreeCastCostIncreaseSupport.Payment.PAID);
        assertThat(gd.freeCastCostIncreasesAfterTargets).isEmpty();
    }

    private StackEntry graveyardCastEntry() {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 0,
                casterId, null);
        entry.setTargetCardIds(List.of(UUID.randomUUID()));
        gd.freeCastCostIncreasesAfterTargets.put(card.getId(), new PayFreeCastCostIncreaseEffect.Deferred(
                Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.HandCast()));
        return entry;
    }

    @Test
    @DisplayName("A payment left for the graveyard card targets is asked once they are chosen, resuming that cast")
    void paymentLeftForGraveyardTargetsIsAskedAfterThem() {
        StackEntry entry = graveyardCastEntry();
        when(spellCastingService.payFreeCastCostIncreases(gd, casterId, card, Zone.GRAVEYARD, 0)).thenReturn(false);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 0, Zone.GRAVEYARD)).thenReturn(1);

        boolean asked = support.askAfterGraveyardTargets(gd, entry);

        assertThat(asked).isTrue();
        assertThat(gd.freeCastCostIncreasesAfterTargets).isEmpty();
        PayFreeCastCostIncreaseEffect question = (PayFreeCastCostIncreaseEffect)
                gd.pendingMayAbilities.getFirst().effects().getFirst();
        assertThat(question.paused()).isEqualTo(new PayFreeCastCostIncreaseEffect.AfterGraveyardTargets(
                new PayFreeCastCostIncreaseEffect.HandCast(), entry));
        verify(permanentRemovalService, never()).removeCardFromGraveyardById(any(), any());
    }

    @Test
    @DisplayName("A payment left for the graveyard card targets that the pool covers is paid and the card leaves its graveyard")
    void poolPaysThePaymentLeftForGraveyardTargets() {
        StackEntry entry = graveyardCastEntry();
        when(spellCastingService.payFreeCastCostIncreases(gd, casterId, card, Zone.GRAVEYARD, 0)).thenReturn(true);

        boolean asked = support.askAfterGraveyardTargets(gd, entry);

        assertThat(asked).isFalse();
        assertThat(gd.pendingMayAbilities).isEmpty();
        verify(permanentRemovalService).removeCardFromGraveyardById(gd, card.getId());
    }

    @Test
    @DisplayName("A spell with no payment left for its targets asks nothing after its graveyard card targets")
    void nothingLeftAsksNothingAfterGraveyardTargets() {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 0,
                casterId, null);

        assertThat(support.askAfterGraveyardTargets(gd, entry)).isFalse();
        verify(spellCastingService, never()).payFreeCastCostIncreases(any(), any(), any(), any(), anyInt());
    }

    private PermanentChoiceContext.GraveyardCastSpellTarget paidGraveyardCast(int xValue) {
        return new PermanentChoiceContext.GraveyardCastSpellTarget(card, casterId, List.of(),
                StackEntryType.SORCERY_SPELL, false, false, casterId, false, false, 0, false, null, null, xValue,
                "", 0);
    }

    @Test
    @DisplayName("A paid graveyard cast's mana its sources could make is asked for as its whole mana cost and tax")
    void paidGraveyardCastAsksForItsWholeManaCost() {
        card.setManaCost("{X}{U}");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 2,
                casterId, null);
        when(castingCostService.getCastCostModifier(gd, casterId, card, 2, Zone.GRAVEYARD)).thenReturn(1);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.BLUE, 4);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);

        assertThat(support.askGraveyardCastMana(gd, entry, paidGraveyardCast(2))).isTrue();

        PendingMayAbility question = gd.pendingMayAbilities.getFirst();
        assertThat(question.manaCost()).isEqualTo("{3}{U}");
        assertThat(question.effects()).containsExactly(new PayFreeCastCostIncreaseEffect(card.getId(),
                Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.GraveyardCastMana(entry)));
        verify(playerInputService).processNextMayAbility(gd);
    }

    @Test
    @DisplayName("A paid graveyard cast's mana beyond every source isn't asked for")
    void paidGraveyardCastBeyondItsSourcesIsNotAsked() {
        card.setManaCost("{1}{U}");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 0,
                casterId, null);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.RED, 2);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);

        assertThat(support.askGraveyardCastMana(gd, entry, paidGraveyardCast(0))).isFalse();

        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("A paid graveyard cast whose black mana its caster may pay with life is asked for at its printed cost")
    void paidGraveyardCastPayableWithLifeForBlackManaIsAsked() {
        card.setManaCost("{1}{B}");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 0,
                casterId, null);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.RED, 1);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);
        when(gameQueryService.canPayBlackManaWithLife(gd, casterId)).thenReturn(true);

        assertThat(support.askGraveyardCastMana(gd, entry, paidGraveyardCast(0))).isTrue();

        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{1}{B}");
    }

    @Test
    @DisplayName("A paid graveyard cast its caster may pay with mana of any type is asked for")
    void paidGraveyardCastPayableWithAnyTypeIsAsked() {
        card.setManaCost("{1}{U}");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, casterId, card.getName(), List.of(), 0,
                casterId, null);
        VirtualManaPool potential = new VirtualManaPool();
        potential.add(ManaColor.RED, 2);
        when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(potential);
        when(castingPermissionService.canSpendAnyManaTypeToCast(gd, casterId, card)).thenReturn(true);

        assertThat(support.askGraveyardCastMana(gd, entry, paidGraveyardCast(0))).isTrue();

        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{1}{U}");
    }
}
