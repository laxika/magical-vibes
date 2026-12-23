package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExileTargetPermanentUntilSourceLeavesEffectHandlerTest {

    @Mock private GraveyardService graveyardService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PlayerInputService playerInputService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private ExileService exileService;
    @InjectMocks
    private ExileSupport exileSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ExileTargetPermanentUntilSourceLeavesEffectHandler exileTargetPermanentUntilSourceLeavesHandler;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(permanentRemovalService.removePermanentToExile(any(), any()))
                .thenReturn(true);

        player1Id = UUID.randomUUID();
        // Permanents that leave together leave inside the removal service's simultaneous scope: run the removals.
        org.mockito.Mockito.lenient().doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return null;
        }).when(permanentRemovalService).removeTogether(any(), any(), any());
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        exileTargetPermanentUntilSourceLeavesHandler = new ExileTargetPermanentUntilSourceLeavesEffectHandler(gameQueryService, gameLogService, permanentRemovalService,
                new SubjectResolutionService(gameQueryService, null, null));

    }

    // ===== Helper methods =====

        private Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.ARTIFACT);
            return card;
        }

        private Card createCreatureCard(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.setPower(2);
            card.setToughness(2);
            return card;
        }

        private Card createSorceryCard(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.SORCERY);
            return card;
        }

        private Card createLandCard(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.LAND);
            return card;
        }

        private Permanent addPermanent(UUID playerId, Card card) {
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(playerId).add(perm);
            return perm;
        }

        private StackEntry createSingleTargetEntry(Card sourceCard, UUID controllerId, UUID targetId) {
            return new StackEntry(
                    StackEntryType.SORCERY_SPELL, sourceCard, controllerId, sourceCard.getName(),
                    List.of(new ExileTargetPermanentEffect()), 0, targetId, null
            );
        }

        private StackEntry createMultiTargetEntry(Card sourceCard, UUID controllerId, List<UUID> targetIds) {
            return new StackEntry(
                    StackEntryType.INSTANT_SPELL, sourceCard, controllerId, sourceCard.getName(),
                    List.of(new ExileTargetPermanentEffect()), 0, targetIds
            );
        }

        /** Makes the mocked exileService actually add cards to exile so assertions on GameData work. */
        private void stubExileCardTrackedWithSource() {
            doAnswer(inv -> {
                GameData gameData = inv.getArgument(0);
                UUID ownerId = inv.getArgument(1);
                Card card = inv.getArgument(2);
                UUID sourcePermanentId = inv.getArgument(3);
                gameData.addToExile(ownerId, card, sourcePermanentId);
                return null;
            }).when(exileService).exileCard(any(), any(), any(), any());
        }


    private StackEntry createEntry(Card sourceCard, UUID controllerId, UUID targetId) {
                return TestStackDoor.triggered(sourceCard, controllerId, sourceCard.getName(),
                        List.of(new ExileTargetPermanentUntilSourceLeavesEffect()), 0, targetId, null
                );
            }

            @Test
            @DisplayName("Exiles target permanent and tracks return on source leave")
            void exilesTargetAndTracksReturn() {
                Card targetCard = createCard("Spellbook");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCreatureCard("Leonin Relic-Warder");
                Permanent source = addPermanent(player1Id, sourceCard);

                StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

                when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
                when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, new ExileTargetPermanentUntilSourceLeavesEffect());

                verify(permanentRemovalService).removePermanentToExile(gd, target);
                assertThat(gd.exileReturnOnPermanentLeave).isNotEmpty();
                assertThat(gd.exileReturnOnPermanentLeave.get(source.getId()))
                        .isNotNull()
                        .singleElement()
                        .satisfies(per -> {
                            assertThat(per.card().getName()).isEqualTo("Spellbook");
                            assertThat(per.controllerId()).isEqualTo(player2Id);
                        });
            }

            @Test
            @DisplayName("An imprint exile is imprinted on the source and recorded under the imprint link")
            void imprintExileRecordsTheImprintLink() {
                Card targetCard = createCard("Sol Ring");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCreatureCard("Idris, Soul of the TARDIS");
                Permanent source = addPermanent(player1Id, sourceCard);
                StackEntry entry = createEntry(sourceCard, player1Id, target.getId());
                when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
                when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);
                doAnswer(invocation -> {
                    gd.addToExile(player1Id, targetCard);
                    return true;
                }).when(permanentRemovalService).removePermanentToExile(gd, target);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry,
                        new ExileTargetPermanentUntilSourceLeavesEffect(true, null));

                assertThat(gd.findExiledCard(targetCard.getId()).sourcePermanentId()).isEqualTo(source.getId());
                assertThat(gd.findExiledCard(targetCard.getId()).abilityLink())
                        .isEqualTo(CardSubject.ExiledWithSource.IMPRINT);
                assertThat(gd.getImprintedCard(sourceCard)).isSameAs(targetCard);
            }

            @Test
            @DisplayName("The chosen form exiles every permanent the choice before it chose, targeting none")
            void exilesTheChosenPermanents() {
                Permanent first = new Permanent(createCreatureCard("Grizzly Bears"));
                Permanent second = new Permanent(createCreatureCard("Hill Giant"));
                Card sourceCard = createCreatureCard("Foreboding Steamboat");
                Permanent source = addPermanent(player1Id, sourceCard);
                var exile = ExileTargetPermanentUntilSourceLeavesEffect.chosen();
                StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                        List.of(exile), 0, source.getId());
                entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(first.getId(), second.getId()),
                        List.of(player1Id, player2Id)));
                when(gameQueryService.findPermanentById(gd, first.getId())).thenReturn(first);
                when(gameQueryService.findPermanentById(gd, second.getId())).thenReturn(second);
                when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, exile);

                assertThat(exile.targetSpec()).isEqualTo(TargetSpec.NONE);
                verify(permanentRemovalService).removePermanentToExile(gd, first);
                verify(permanentRemovalService).removePermanentToExile(gd, second);
                assertThat(gd.exileReturnOnPermanentLeave.get(source.getId())).hasSize(2);
            }

            @Test
            @DisplayName("Does nothing when target permanent is removed before resolution")
            void fizzlesWhenTargetRemoved() {
                UUID targetId = UUID.randomUUID();
                Card sourceCard = createCreatureCard("Leonin Relic-Warder");
                addPermanent(player1Id, sourceCard);

                StackEntry entry = createEntry(sourceCard, player1Id, targetId);

                when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, new ExileTargetPermanentUntilSourceLeavesEffect());

                verify(permanentRemovalService, never()).removePermanentToExile(any(), any());
                assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
            }

            @Test
            @DisplayName("Does nothing when source has left the battlefield")
            void doesNothingWhenSourceGone() {
                Card targetCard = createCard("Spellbook");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCreatureCard("Leonin Relic-Warder");
                // Source is NOT on battlefield

                StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, new ExileTargetPermanentUntilSourceLeavesEffect());

                verify(permanentRemovalService, never()).removePermanentToExile(gd, target);
                assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
            }

            @Test
            @DisplayName("Stolen permanent tracks original owner for return")
            void stolenPermanentUsesOriginalOwner() {
                Card targetCard = createCard("Spellbook");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCreatureCard("Leonin Relic-Warder");
                Permanent source = addPermanent(player1Id, sourceCard);

                // Mark target as stolen from player2
                gd.stolenCreatures.put(target.getId(), player2Id);

                StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

                when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
                when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, new ExileTargetPermanentUntilSourceLeavesEffect());

                assertThat(gd.exileReturnOnPermanentLeave.get(source.getId()))
                        .isNotNull()
                        .singleElement()
                        .satisfies(per -> {
                            assertThat(per.card().getName()).isEqualTo("Spellbook");
                            assertThat(per.controllerId()).isEqualTo(player2Id);
                        });
            }

            @Test
            @DisplayName("Logs exile message with source name")
            void logsExile() {
                Card targetCard = createCard("Spellbook");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCreatureCard("Leonin Relic-Warder");
                addPermanent(player1Id, sourceCard);

                StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

                when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
                when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);

                exileTargetPermanentUntilSourceLeavesHandler.resolve(gd, entry, new ExileTargetPermanentUntilSourceLeavesEffect());

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Spellbook is exiled by Leonin Relic-Warder.")));
            }
}
