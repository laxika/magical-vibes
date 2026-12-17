package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.d.DesperatePlea;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExileFreeCastQueueSupportTest {

    @Nested
    @DisplayName("The mana a spree or tiered cost asks for the chosen modes")
    class ModeCostMana {

        @Test
        @DisplayName("A spree cost asks for each chosen mode's cost")
        void spreeAddsEachChosenMode() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new FinalShowdown().getCastingCosts(), List.of(0, 2)))
                    .isEqualTo("{1}{3}{W}{W}");
        }

        @Test
        @DisplayName("A tiered cost asks for the chosen tier's cost")
        void tieredAsksForTheChosenTier() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new FireMagic().getCastingCosts(), List.of(1)))
                    .isEqualTo("{2}");
        }

        @Test
        @DisplayName("A spell without a mode-priced cost asks for nothing")
        void otherCostsAskForNothing() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new DesperatePlea().getCastingCosts(), List.of(0)))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("Casting costs with a mode-priced cost replaced by its mana")
    class PricedModeCosts {

        @Test
        @DisplayName("A spree cost becomes the mana of the chosen modes")
        void spreeBecomesItsMana() {
            List<CardEffect> priced = ExileFreeCastQueueSupport.pricedModeCosts(
                    new FinalShowdown().getCastingCosts(), List.of(1));

            assertThat(priced).containsExactly(new PayManaCost("{1}"));
        }

        @Test
        @DisplayName("A tier that costs nothing leaves no cost")
        void freeTierLeavesNoCost() {
            assertThat(ExileFreeCastQueueSupport.pricedModeCosts(new FireMagic().getCastingCosts(), List.of(0)))
                    .isEmpty();
        }

        @Test
        @DisplayName("Costs that aren't priced by mode are kept")
        void otherCostsAreKept() {
            DesperatePlea desperatePlea = new DesperatePlea();

            assertThat(ExileFreeCastQueueSupport.pricedModeCosts(desperatePlea.getCastingCosts(), List.of(0)))
                    .containsExactlyElementsOf(desperatePlea.getCastingCosts());
        }
    }

    @Nested
    @DisplayName("A paused graveyard cast's mana, paid once its graveyard card targets are chosen")
    class GraveyardCastManaAfterTargets {

        private static final UUID PLAYER_ID = UUID.randomUUID();

        private final GraveyardService graveyardService = mock(GraveyardService.class);
        private final SpellCastingService spellCastingService = mock(SpellCastingService.class);
        private final InputCompletionService inputCompletionService = mock(InputCompletionService.class);
        private final FreeCastCostIncreaseSupport freeCastCostIncreaseSupport = mock(FreeCastCostIncreaseSupport.class);
        private ExileFreeCastQueueSupport support;
        private GameData gd;
        private Card card;
        private StackEntry entry;

        @BeforeEach
        void setUp() {
            support = new ExileFreeCastQueueSupport(mock(GameLogService.class), null, null, null,
                    inputCompletionService, graveyardService, mock(CopySupport.class), null, spellCastingService,
                    null, null);
            ReflectionTestUtils.setField(support, "freeCastCostIncreaseSupport", freeCastCostIncreaseSupport);
            ReflectionTestUtils.setField(support, "gameQueryService", mock(GameQueryService.class));
            when(spellCastingService.payingAnnouncedAlternativeCost(any(), any(), any()))
                    .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(2).get());
            gd = new GameData(UUID.randomUUID(), "test-game", PLAYER_ID, "Alice");
            gd.playerManaPools.put(PLAYER_ID, new ManaPool());
            card = new Card();
            card.setName("Paid Journey");
            card.setType(CardType.INSTANT);
            entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, PLAYER_ID, card.getName(), List.of(), 0,
                    PLAYER_ID, null);
            entry.setSourceZone(Zone.GRAVEYARD);
            gd.pausedGraveyardCasts.put(card.getId(), new GameData.PausedGraveyardCast(
                    new PermanentChoiceContext.GraveyardCastSpellTarget(card, PLAYER_ID, List.of(),
                            StackEntryType.INSTANT_SPELL, true, false),
                    GameText.plain("Alice"), true));
        }

        @Test
        @DisplayName("Mana that can't be paid abandons the cast: the card goes back and its paused record is dropped")
        void unpayableManaAbandonsTheCast() {
            when(spellCastingService.paySpellManaCostFromNonHandZone(eq(gd), eq(PLAYER_ID), eq(card), anyInt(),
                    eq(Zone.GRAVEYARD), anyBoolean(), any(), any()))
                    .thenThrow(new IllegalStateException("Not enough mana"));

            support.completeCastAfterGraveyardTargets(gd, entry, List.of(UUID.randomUUID()));

            verify(graveyardService).addCardToGraveyard(gd, PLAYER_ID, card);
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            assertThat(gd.pausedGraveyardCasts).isEmpty();
        }

        @Test
        @DisplayName("Mana the pool can't pay is asked for when mana abilities could pay it: the cast waits")
        void unpaidManaIsAskedForWhenManaAbilitiesCouldPayIt() {
            when(spellCastingService.paySpellManaCostFromNonHandZone(eq(gd), eq(PLAYER_ID), eq(card), anyInt(),
                    eq(Zone.GRAVEYARD), anyBoolean(), any(), any()))
                    .thenThrow(new IllegalStateException("Not enough mana"));
            when(freeCastCostIncreaseSupport.askGraveyardCastMana(eq(gd), eq(entry), any())).thenReturn(true);

            support.completeCastAfterGraveyardTargets(gd, entry, List.of(UUID.randomUUID()));

            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any());
            assertThat(gd.pausedGraveyardCasts.get(card.getId()).manaUnpaid()).isTrue();
        }

        @Test
        @DisplayName("Declining the mana question abandons the cast without paying anything")
        void decliningTheManaQuestionAbandonsTheCast() {
            support.resumeGraveyardCastAfterManaDecision(gd, entry, false);

            verify(spellCastingService, never()).paySpellManaCostFromNonHandZone(any(), any(), any(), anyInt(),
                    any(Zone.class), anyBoolean(), any(), any());
            verify(graveyardService).addCardToGraveyard(gd, PLAYER_ID, card);
            assertThat(gd.pausedGraveyardCasts).isEmpty();
        }

        @Test
        @DisplayName("Abandoning a cast whose mana was paid gives its caster that mana back")
        void abandoningACastWhoseManaWasPaidGivesTheManaBack() {
            ManaPool poolBeforeMana = new ManaPool();
            poolBeforeMana.add(ManaColor.BLUE, 2);
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(card.getId());
            gd.pausedGraveyardCasts.put(card.getId(), paused.withManaPaid(poolBeforeMana, List.of(), 0));

            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(gd.playerManaPools.get(PLAYER_ID).get(ManaColor.BLUE)).isEqualTo(2);
            assertThat(gd.pausedGraveyardCasts).isEmpty();
        }

        @Test
        @DisplayName("Abandoning a cast whose mana was paid takes the abilities that payment triggered off the stack")
        void abandoningACastWhoseManaWasPaidUndoesItsPaymentTriggers() {
            StackEntry earlier = new StackEntry(StackEntryType.INSTANT_SPELL, card, PLAYER_ID, "Earlier", List.of(),
                    0, PLAYER_ID, null);
            StackEntry paymentTrigger = new StackEntry(StackEntryType.SORCERY_SPELL, card, PLAYER_ID,
                    "Tax trigger", List.of(), 0, PLAYER_ID, null);
            gd.stack.add(earlier);
            gd.stack.add(paymentTrigger);
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(card.getId());
            gd.pausedGraveyardCasts.put(card.getId(), paused.withManaPaid(new ManaPool(), List.of(paymentTrigger), 0));

            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(gd.stack).containsExactly(earlier);
        }

        @Test
        @DisplayName("Abandoning a cast forgets what paying for it granted the spell, so a later cast doesn't keep it")
        void abandoningACastForgetsWhatItsPaymentGranted() {
            UUID cardId = card.getId();
            gd.spellsMadeUncounterable.add(cardId);
            gd.spellsGrantedHasteOnEntry.add(cardId);
            gd.spellsGrantedPermanentHasteOnEntry.add(cardId);
            gd.spellsGrantedRiotOnEntry.add(cardId);
            gd.spellAdditionalEnterCounters.put(cardId, 2);
            gd.setSpellCastSnowManaSpent(cardId, 1);
            gd.addSpellCastTreasureManaSpent(cardId, 1);
            gd.markSpellCastUsedTreasureMana(cardId);
            gd.markSpellPaidUsingPendingAnyManaType(cardId);
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(cardId);
            gd.pausedGraveyardCasts.put(cardId, paused.withManaPaid(new ManaPool(), List.of(), 0));

            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(gd.spellsMadeUncounterable).doesNotContain(cardId);
            assertThat(gd.spellsGrantedHasteOnEntry).doesNotContain(cardId);
            assertThat(gd.spellsGrantedPermanentHasteOnEntry).doesNotContain(cardId);
            assertThat(gd.spellsGrantedRiotOnEntry).doesNotContain(cardId);
            assertThat(gd.spellAdditionalEnterCounters).doesNotContainKey(cardId);
            assertThat(gd.spellCastSnowManaSpent).doesNotContainKey(cardId);
            assertThat(gd.spellCastTreasureManaSpent).doesNotContainKey(cardId);
            assertThat(gd.spellCastUsedTreasureMana(cardId)).isFalse();
            assertThat(gd.spellsPaidUsingPendingAnyManaTypeThisTurn).doesNotContain(cardId);
        }

        @Test
        @DisplayName("Abandoning a cast whose mana was paid with life gives its caster that life back")
        void abandoningACastWhoseManaWasPaidWithLifeGivesTheLifeBack() {
            gd.playerLifeTotals.put(PLAYER_ID, 16);
            LifeHistoryFixtures.lostLife(gd, PLAYER_ID, 4);
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(card.getId());
            gd.pausedGraveyardCasts.put(card.getId(), paused.withManaPaid(new ManaPool(), List.of(), 4));

            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(gd.getLife(PLAYER_ID)).isEqualTo(20);
            assertThat(LifeHistory.lifeLost(gd.turnHistory(), PLAYER_ID)).isZero();
        }

        @Test
        @DisplayName("A paid cost increase records the abilities its payment triggered, taken off the stack on abandon")
        void costIncreasePaymentRecordsItsTriggers() {
            StackEntry earlier = new StackEntry(StackEntryType.INSTANT_SPELL, card, PLAYER_ID, "Earlier", List.of(),
                    0, PLAYER_ID, null);
            gd.stack.add(earlier);
            gd.playerManaPools.get(PLAYER_ID).add(ManaColor.COLORLESS, 1);
            ExileFreeCastQueueSupport.PaymentSnapshot beforeIncrease =
                    ExileFreeCastQueueSupport.beforePayment(gd, PLAYER_ID);
            gd.playerManaPools.put(PLAYER_ID, new ManaPool());
            StackEntry taxTrigger = new StackEntry(StackEntryType.SORCERY_SPELL, card, PLAYER_ID, "Tax trigger",
                    List.of(), 0, PLAYER_ID, null);
            gd.stack.add(taxTrigger);

            ExileFreeCastQueueSupport.recordCostIncreasePaid(gd, card.getId(), PLAYER_ID, beforeIncrease);
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(card.getId());
            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(paused.manaPaymentTriggers()).containsExactly(taxTrigger);
            assertThat(gd.stack).containsExactly(earlier);
            assertThat(gd.playerManaPools.get(PLAYER_ID).get(ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("Abandoning a cast gives back its paid cost increase along with the mana paid after it")
        void abandoningACastGivesBackItsCostIncreaseAndLaterMana() {
            ManaPool poolBeforeIncrease = new ManaPool();
            poolBeforeIncrease.add(ManaColor.COLORLESS, 3);
            gd.playerManaPools.get(PLAYER_ID).add(ManaColor.COLORLESS, 2);
            ExileFreeCastQueueSupport.recordCostIncreasePaid(gd, card.getId(), PLAYER_ID,
                    new ExileFreeCastQueueSupport.PaymentSnapshot(poolBeforeIncrease, List.of()));
            GameData.PausedGraveyardCast paused = gd.pausedGraveyardCasts.get(card.getId());
            ManaPool poolBeforeMana = new ManaPool();
            poolBeforeMana.add(ManaColor.COLORLESS, 2);
            gd.pausedGraveyardCasts.put(card.getId(), paused.withManaPaid(poolBeforeMana, List.of(), 0));
            gd.playerManaPools.put(PLAYER_ID, new ManaPool());

            support.abandonGraveyardCast(gd, paused.cast(), " can't be cast because its additional cost can't be paid.");

            assertThat(gd.playerManaPools.get(PLAYER_ID).get(ManaColor.COLORLESS)).isEqualTo(3);
        }

        @Test
        @DisplayName("A cost increase payment that paid no mana records nothing to give back")
        void costIncreasePaymentThatPaidNothingRecordsNothing() {
            ExileFreeCastQueueSupport.PaymentSnapshot beforeIncrease =
                    ExileFreeCastQueueSupport.beforePayment(gd, PLAYER_ID);

            ExileFreeCastQueueSupport.recordCostIncreasePaid(gd, card.getId(), PLAYER_ID, beforeIncrease);

            assertThat(gd.pausedGraveyardCasts.get(card.getId()).poolBeforeMana()).isNull();
        }
    }
}
