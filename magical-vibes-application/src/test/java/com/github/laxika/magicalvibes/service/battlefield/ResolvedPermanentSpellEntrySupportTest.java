package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.BattlefieldEntryBatchPlace;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResolvedPermanentSpellEntrySupportTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private GraveyardReturnSupport graveyardReturnSupport;
    @Mock private AsEntersInteractionService asEntersInteractionService;
    @Mock private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Mock private BattlefieldPlacementService battlefieldPlacementService;

    private ResolvedPermanentSpellEntrySupport support;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        support = new ResolvedPermanentSpellEntrySupport(gameQueryService, gameLogService);
        ReflectionTestUtils.setField(support, "graveyardReturnSupport", graveyardReturnSupport);
        ReflectionTestUtils.setField(support, "asEntersInteractionService", asEntersInteractionService);
        ReflectionTestUtils.setField(support, "battlefieldEntryBatchSupport", battlefieldEntryBatchSupport);
        ReflectionTestUtils.setField(support, "battlefieldPlacementService", battlefieldPlacementService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.addAll(List.of(player1Id, player2Id));
        gd.orderedPlayerIds.addAll(List.of(player1Id, player2Id));
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, new ArrayList<>());
        gd.playerBattlefields.put(player2Id, new ArrayList<>());
    }

    private static Card creature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }

    private StackEntry spell(Card card) {
        return new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id, card.getName(), List.of());
    }

    @Nested
    @DisplayName("Handing the cast context to the permanent")
    class ApplyCastContext {

        @Test
        @DisplayName("A warped spell's permanent is exiled at the next end step")
        void warpSchedulesExile() {
            Card card = creature("Warped creature");
            StackEntry entry = spell(card);
            entry.setCastWithWarp(true);
            Permanent permanent = new Permanent(card);

            support.applyCastContext(gd, player1Id, permanent, entry);

            assertThat(DelayedPermanentMoves.waiting(gd))
                    .anyMatch(action -> action.permanentId().equals(permanent.getId()));
        }

        @Test
        @DisplayName("A dashed spell's permanent returns to hand at the next end step")
        void dashSchedulesReturn() {
            Card card = creature("Dashing creature");
            card.setKeywords(Set.of(Keyword.DASH));
            StackEntry entry = spell(card);
            entry.setAlternativeCost(AlternativeCostKind.DASH);
            Permanent permanent = new Permanent(card);

            support.applyCastContext(gd, player1Id, permanent, entry);

            assertThat(gd.temporaryGlobalTriggeredAbilities)
                    .anyMatch(delayed -> permanent.getId().equals(delayed.sourcePermanentId()));
        }

        @Test
        @DisplayName("An alternative cost without dash schedules no return")
        void otherAlternativeCostSchedulesNoReturn() {
            Card card = creature("Dashing creature");
            card.setKeywords(Set.of(Keyword.DASH));
            StackEntry entry = spell(card);
            entry.setAlternativeCost(AlternativeCostKind.OTHER);

            support.applyCastContext(gd, player1Id, new Permanent(card), entry);

            assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        }

        @Test
        @DisplayName("The evoke, prowl, madness and spectacle flags carry over")
        void castFlagsCarryOver() {
            Card card = creature("Flagged creature");
            StackEntry entry = spell(card);
            entry.setEvoked(true);
            entry.setProwl(true);
            entry.setMadness(true);
            entry.setSpectacle(true);
            Permanent permanent = new Permanent(card);

            support.applyCastContext(gd, player1Id, permanent, entry);

            assertThat(permanent.isEvoked()).isTrue();
            assertThat(permanent.isProwl()).isTrue();
            assertThat(permanent.isMadness()).isTrue();
            assertThat(permanent.isSpectacle()).isTrue();
        }

        @Test
        @DisplayName("Cards exiled to pay escape are linked to the permanent")
        void escapeLinksExiledCards() {
            Card card = creature("Escaping creature");
            Card exiled = creature("Exiled for escape");
            gd.addToExile(player1Id, exiled);
            StackEntry entry = spell(card);
            entry.setCastWithEscape(true);
            entry.setEscapeExiledCardIds(List.of(exiled.getId()));
            Permanent permanent = new Permanent(card);

            support.applyCastContext(gd, player1Id, permanent, entry);

            assertThat(gd.findExiledCard(exiled.getId()).sourcePermanentId()).isEqualTo(permanent.getId());
        }

        @Test
        @DisplayName("A spell controlled by a non-owner keeps its permanent with that controller")
        void nonOwnerControllerIsTracked() {
            Card card = creature("Stolen creature");
            StackEntry entry = spell(card);
            entry.setOwnerIdOverride(player2Id);
            Permanent permanent = new Permanent(card);

            support.applyCastContext(gd, player1Id, permanent, entry);

            verify(graveyardReturnSupport).trackStolenCreature(gd, permanent.getId(), player1Id, player2Id);
        }

        @Test
        @DisplayName("A copy of a non-owner's spell is not tracked as stolen")
        void copiedSpellIsNotTracked() {
            Card card = creature("Copied creature");
            StackEntry entry = spell(card);
            entry.setOwnerIdOverride(player2Id);
            entry.setCopy(true);

            support.applyCastContext(gd, player1Id, new Permanent(card), entry);

            verify(graveyardReturnSupport, never()).trackStolenCreature(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Finishing an entry resumed after a pre-entry choice")
    class FinishResumedEntry {

        private BattlefieldEntryRequest request(Permanent permanent, StackEntry spell) {
            return new BattlefieldEntryRequest(player1Id, permanent, Set.of(), List.of(), 0, false, List.of(),
                    0, null, null, spell);
        }

        @Test
        @DisplayName("Logs a spell's permanent entering")
        void logsSpellEntry() {
            Card card = creature("Resumed creature");
            Permanent permanent = new Permanent(card);
            gd.playerBattlefields.get(player1Id).add(permanent);
            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player1Id);

            support.finishResumedEntry(gd, request(permanent, spell(card)));

            ArgumentCaptor<GameLogEntry> logged = ArgumentCaptor.forClass(GameLogEntry.class);
            verify(gameLogService).append(eq(gd), logged.capture());
            assertThat(logged.getValue().plainText())
                    .isEqualTo("Resumed creature enters the battlefield under Player1's control.");
        }

        @Test
        @DisplayName("Logs nothing while the permanent isn't on the battlefield yet")
        void logsNothingWhilePaused() {
            Card card = creature("Paused creature");
            Permanent permanent = new Permanent(card);

            support.finishResumedEntry(gd, request(permanent, spell(card)));

            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("Logs nothing for an entry that no spell made")
        void logsNothingWithoutASpell() {
            Permanent permanent = new Permanent(creature("Put creature"));

            support.finishResumedEntry(gd, request(permanent, null));

            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("Runs the entry abilities with the spell's targets")
        void runsEntryAbilitiesWithSpellTargets() {
            Card card = creature("Targeting creature");
            UUID targetId = UUID.randomUUID();
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id, card.getName(),
                    List.of(), targetId, (UUID) null);
            Permanent permanent = new Permanent(card);

            support.finishResumedEntry(gd, request(permanent, entry));

            verify(asEntersInteractionService).handleCreatureEnteredBattlefield(eq(gd), eq(player1Id), eq(card),
                    eq(targetId), anyBoolean(), anyInt(), anyInt(), anyBoolean(), anyList(), anyList(), anyList());
        }

        @Test
        @DisplayName("Gives the spell's gift and sacrificed card to its entry triggers")
        void carriesGiftAndSacrificedCardToEntryTriggers() {
            Card card = creature("Gifting creature");
            Card sacrificed = creature("Sacrificed creature");
            StackEntry entry = spell(card);
            entry.setGiftPromised(true);
            entry.setSacrificedCard(sacrificed);
            Permanent permanent = new Permanent(card);
            StackEntry entryTrigger = TestStackDoor.triggered(card, player1Id, card.getName() + "'s ability",
                    List.of());
            doAnswer(invocation -> gd.stack.add(entryTrigger)).when(asEntersInteractionService)
                    .handleCreatureEnteredBattlefield(any(), any(), any(), any(), anyBoolean(), anyInt(), anyInt(),
                            anyBoolean(), anyList(), anyList(), anyList());

            support.finishResumedEntry(gd, request(permanent, entry));

            assertThat(entryTrigger.isGiftPromised()).isTrue();
            assertThat(entryTrigger.getSacrificedCard()).isSameAs(sacrificed);
        }

        @Test
        @DisplayName("An entry whose answer asks the next choice doesn't go on yet")
        void doesNotFinishWhileTheNextChoiceIsAsked() {
            Permanent permanent = new Permanent(creature("Paused creature"));

            boolean wentOn = support.placeResumedEntry(gd, request(permanent, null), () -> false);

            assertThat(wentOn).isFalse();
            verifyNoInteractions(asEntersInteractionService);
        }

        @Test
        @DisplayName("An entry of its own runs its entry abilities once its permanent is placed")
        void placesThenRunsEntryAbilities() {
            Card card = creature("Resumed creature");
            BattlefieldEntryRequest request = request(new Permanent(card), null);

            support.placeResumedEntry(gd, request);

            InOrder order = inOrder(battlefieldPlacementService, asEntersInteractionService);
            order.verify(battlefieldPlacementService).place(gd, request);
            order.verify(asEntersInteractionService).handleCreatureEnteredBattlefield(eq(gd), eq(player1Id), eq(card),
                    any(), anyBoolean(), anyInt(), anyInt(), anyBoolean(), anyList(), anyList(), anyList());
        }

        @Test
        @DisplayName("A batch member's placement is left to its batch, which runs the entry abilities of all its members")
        void leavesABatchMemberToItsBatch() {
            Card card = creature("Batch creature");
            Permanent permanent = new Permanent(card);
            BattlefieldEntryRequest request = request(permanent, null).withBatchPlace(new BattlefieldEntryBatchPlace(
                    new BattlefieldEntryCard(player1Id, player1Id, card, Zone.GRAVEYARD, null), List.of(), List.of(),
                    List.of()));
            BooleanSupplier placement = () -> true;
            when(battlefieldEntryBatchSupport.finishPausedMember(gd, request, placement)).thenReturn(true);

            assertThat(support.placeResumedEntry(gd, request, placement)).isTrue();

            verifyNoInteractions(asEntersInteractionService);
        }
    }
}
