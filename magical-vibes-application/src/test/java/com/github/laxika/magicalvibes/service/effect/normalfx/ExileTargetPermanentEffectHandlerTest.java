package com.github.laxika.magicalvibes.service.effect.normalfx;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.Destination;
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
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import org.mockito.InOrder;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExileTargetPermanentEffectHandlerTest {

    @Mock private GraveyardService graveyardService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PlayerInputService playerInputService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private ExileService exileService;
    @Mock private DestructionSupport destructionSupport;
    @Mock private SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private ExileSupport exileSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ExileTargetPermanentEffectHandler exileTargetPermanentHandler;

    @BeforeEach
    void setUp() {
        // The removals run inside the one leave event, as the real service runs them.
        lenient().doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return null;
        }).when(permanentRemovalService).removeTogether(any(), any(), any());

        player1Id = UUID.randomUUID();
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
        exileTargetPermanentHandler = new ExileTargetPermanentEffectHandler(gameQueryService, gameLogService, permanentRemovalService, destructionSupport,
                subjectResolutionService, exileSupport);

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


    @Test
            @DisplayName("Exiles target permanent and logs the exile")
            void exilesTargetPermanent() {
                Card targetCard = createCard("Spellbook");
                Permanent target = new Permanent(targetCard);
                Card sourceCard = createCard("Revoke Existence");

                StackEntry entry = createSingleTargetEntry(sourceCard, player1Id, target.getId());

                when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);

                exileTargetPermanentHandler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

                verify(permanentRemovalService).removePermanentToExile(gd, target);
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Spellbook is exiled.")));
                verify(permanentRemovalService).removeOrphanedAuras(gd);
            }

            @Test
            @DisplayName("Does nothing when target permanent is removed before resolution")
            void fizzlesWhenTargetRemoved() {
                UUID targetId = UUID.randomUUID();
                Card sourceCard = createCard("Revoke Existence");

                StackEntry entry = createSingleTargetEntry(sourceCard, player1Id, targetId);

                when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);

                exileTargetPermanentHandler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

                verify(permanentRemovalService, never()).removePermanentToExile(any(), any());
                verify(permanentRemovalService).removeOrphanedAuras(gd);
            }


    @Test
            @DisplayName("Exiles two target artifacts as one leave event")
            void exilesTwoTargetArtifacts() {
                Card targetCard1 = createCard("Spellbook");
                Permanent target1 = new Permanent(targetCard1);
                Card targetCard2 = createCard("Spellbook");
                Permanent target2 = new Permanent(targetCard2);
                Card sourceCard = createCard("Into the Core");

                StackEntry entry = createMultiTargetEntry(sourceCard, player1Id,
                        List.of(target1.getId(), target2.getId()));

                when(gameQueryService.findPermanentById(gd, target1.getId())).thenReturn(target1);
                when(gameQueryService.findPermanentById(gd, target2.getId())).thenReturn(target2);

                exileTargetPermanentHandler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

                verify(permanentRemovalService).removeTogether(eq(gd), eq(List.of(target1, target2)), any());
                verify(permanentRemovalService).removePermanentToExile(gd, target1);
                verify(permanentRemovalService).removePermanentToExile(gd, target2);
                verify(gameLogService, times(2)).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Spellbook is exiled.")));
                verify(permanentRemovalService).removeOrphanedAuras(gd);
            }

            @Test
            @DisplayName("Skips targets that were removed before resolution and exiles the rest")
            void skipsRemovedTargets() {
                UUID removedId = UUID.randomUUID();
                Card targetCard = createCard("Spellbook");
                Permanent target2 = new Permanent(targetCard);
                Card sourceCard = createCard("Into the Core");

                StackEntry entry = createMultiTargetEntry(sourceCard, player1Id,
                        List.of(removedId, target2.getId()));

                when(gameQueryService.findPermanentById(gd, removedId)).thenReturn(null);
                when(gameQueryService.findPermanentById(gd, target2.getId())).thenReturn(target2);

                exileTargetPermanentHandler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

                verify(permanentRemovalService).removePermanentToExile(gd, target2);
                verify(permanentRemovalService).removeOrphanedAuras(gd);
            }

            @Test
            @DisplayName("Exiles nothing when optional multi-target list is empty")
            void emptyTargetListExilesNothing() {
                Card sourceCard = createCard("Dust");
                StackEntry entry = createMultiTargetEntry(sourceCard, player1Id, List.of());

                exileTargetPermanentHandler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

                verify(permanentRemovalService, never()).removePermanentToExile(any(), any());
                verify(permanentRemovalService).removeOrphanedAuras(gd);
            }

    @Test
    @DisplayName("Exiles this permanent and the target as one leave event, keeping the target's last-known controller")
    void exilesSourceAndTargetTogether() {
        Permanent source = addPermanent(player1Id, createCreatureCard("Giant Trap Door Spider"));
        Permanent target = addPermanent(player2Id, createCreatureCard("Grizzly Bears"));
        var effect = new ExileTargetPermanentEffect(Subjects.allOf(Subjects.source(), Subjects.target()));
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), player1Id,
                "Giant Trap Door Spider", List.of(effect), target.getId(), source.getId());

        when(subjectResolutionService.permanents(gd, entry, effect, effect.subject()))
                .thenReturn(List.of(source, target));
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.target()))
                .thenReturn(List.of(target.getId()));
        when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
        when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
        when(permanentRemovalService.removePermanentToExile(eq(gd), any())).thenReturn(true);

        exileTargetPermanentHandler.resolve(gd, entry, effect);

        InOrder order = inOrder(permanentRemovalService);
        order.verify(permanentRemovalService).removeTogether(eq(gd), eq(List.of(source, target)), any());
        order.verify(permanentRemovalService).removePermanentToExile(gd, source);
        order.verify(permanentRemovalService).removePermanentToExile(gd, target);
        assertThat(entry.lastKnownPermanentController(target.getId())).isEqualTo(player2Id);
    }

    @Test
    @DisplayName("Exiles this permanent face down and logs it so")
    void exilesSourceFaceDown() {
        Permanent source = addPermanent(player1Id, createCreatureCard("The Foretold Soldier"));
        var effect = new ExileTargetPermanentEffect(Subjects.source()).faceDown();
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), player1Id,
                "The Foretold Soldier", List.of(effect), null, source.getId());
        when(subjectResolutionService.permanents(gd, entry, effect, effect.subject())).thenReturn(List.of(source));
        when(permanentRemovalService.removePermanentTo(gd, source, Destination.exileFaceDown())).thenReturn(true);

        exileTargetPermanentHandler.resolve(gd, entry, effect);

        verify(permanentRemovalService, never()).removePermanentToExile(any(), any());
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) ->
                e.plainText().equals("The Foretold Soldier is exiled face down.")));
        assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                .containsExactly(source.getId());
    }

    @Test
    @DisplayName("Rejects a face-down exile linked to the source")
    void rejectsFaceDownLinkedToSource() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new ExileTargetPermanentEffect(Subjects.source())
                        .withSource().faceDown())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Nested
    @DisplayName("Exile linked to the source")
    class LinkedToSource {

        private Permanent target;
        private Card targetCard;

        @BeforeEach
        void addTarget() {
            targetCard = createCreatureCard("Grizzly Bears");
            target = addPermanent(player2Id, targetCard);
            lenient().when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
        }

        private void stubExileWithSource(UUID sourceId) {
            when(permanentRemovalService.removePermanentTo(gd, target, Destination.exiledWith(sourceId))).thenAnswer(inv -> {
                gd.addToExile(player2Id, targetCard, sourceId);
                return true;
            });
        }

        private StackEntry entry(Card sourceCard, ExileTargetPermanentEffect effect, UUID sourceId) {
            return new StackEntry(StackEntryType.ACTIVATED_ABILITY, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), target.getId(), sourceId);
        }

        @Test
        @DisplayName("Exiles the target with the source permanent")
        void exilesWithSource() {
            Permanent source = addPermanent(player1Id, createCard("Karn Liberated"));
            stubExileWithSource(source.getId());
            var effect = new ExileTargetPermanentEffect().withSource();
            StackEntry entry = entry(source.getCard(), effect, source.getId());

            exileTargetPermanentHandler.resolve(gd, entry, effect);

            assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(targetCard);
            assertThat(gd.findExiledCard(targetCard.getId()).abilityLink()).isNull();
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        @Test
        @DisplayName("Links to the permanent of the entry's card when the entry names no source permanent")
        void fallsBackToSourceCardPermanent() {
            Permanent source = addPermanent(player1Id, createCard("Karn Liberated"));
            stubExileWithSource(source.getId());
            var effect = new ExileTargetPermanentEffect().withSource();
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), player1Id,
                    "Karn Liberated", List.of(effect), 0, target.getId(), null);

            exileTargetPermanentHandler.resolve(gd, entry, effect);

            assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(targetCard);
        }

        @Test
        @DisplayName("Records the ability link on the exiled card")
        void recordsAbilityLink() {
            Permanent source = addPermanent(player1Id, createCard("Dark Impostor"));
            stubExileWithSource(source.getId());
            var effect = new ExileTargetPermanentEffect().withSource("printed-exile");

            exileTargetPermanentHandler.resolve(gd, entry(source.getCard(), effect, source.getId()), effect);

            assertThat(gd.findExiledCard(targetCard.getId()).abilityLink()).isEqualTo("printed-exile");
        }

        @Test
        @DisplayName("Imprints the exiled card on the source under the imprint link")
        void imprintsOnSource() {
            Permanent source = addPermanent(player1Id, createCard("Exclusion Ritual"));
            lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            stubExileWithSource(source.getId());
            var effect = new ExileTargetPermanentEffect().imprintedOnSource();

            exileTargetPermanentHandler.resolve(gd, entry(source.getCard(), effect, source.getId()), effect);

            assertThat(gd.getImprintedCard(source.getCard())).isSameAs(targetCard);
            assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(targetCard);
            assertThat(gd.findExiledCard(targetCard.getId()).abilityLink())
                    .isEqualTo(CardSubject.ExiledWithSource.IMPRINT);
        }

        @Test
        @DisplayName("Still exiles the target, unlinked and not imprinted, when no source permanent is left")
        void exilesUnlinkedWithoutSource() {
            Card sourceCard = createCard("Exclusion Ritual");
            var effect = new ExileTargetPermanentEffect().imprintedOnSource();
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, sourceCard, player1Id,
                    "Exclusion Ritual", List.of(effect), 0, target.getId(), null);

            exileTargetPermanentHandler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToExile(gd, target);
            assertThat(gd.getImprintedCard(sourceCard)).isNull();
        }

        @Test
        @DisplayName("Links but does not imprint when the source left the battlefield before resolution")
        void doesNotImprintWhenSourceLeft() {
            Card sourceCard = createCard("Exclusion Ritual");
            UUID departedSourceId = UUID.randomUUID();
            stubExileWithSource(departedSourceId);
            var effect = new ExileTargetPermanentEffect().imprintedOnSource();

            exileTargetPermanentHandler.resolve(gd, entry(sourceCard, effect, departedSourceId), effect);

            assertThat(gd.findExiledCard(targetCard.getId())).isNotNull();
            assertThat(gd.getImprintedCard(sourceCard)).isNull();
        }

        @Test
        @DisplayName("Does not imprint a token, which ceases to exist in exile")
        void doesNotImprintToken() {
            Card tokenCard = createCreatureCard("Soldier");
            tokenCard.setToken(true);
            Permanent token = addPermanent(player2Id, tokenCard);
            lenient().when(gameQueryService.findPermanentById(gd, token.getId())).thenReturn(token);
            Permanent source = addPermanent(player1Id, createCard("Exclusion Ritual"));
            lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            when(permanentRemovalService.removePermanentTo(gd, token, Destination.exiledWith(source.getId()))).thenReturn(true);
            var effect = new ExileTargetPermanentEffect().imprintedOnSource();
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), player1Id,
                    "Exclusion Ritual", List.of(effect), token.getId(), source.getId());

            exileTargetPermanentHandler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentTo(gd, token, Destination.exiledWith(source.getId()));
            assertThat(gd.getImprintedCard(source.getCard())).isNull();
        }

        @Test
        @DisplayName("Exiles what an earlier step chose with the source permanent")
        void exilesChosenPermanentsWithSource() {
            Permanent source = addPermanent(player1Id, createCard("Sothera, the Supervoid"));
            stubExileWithSource(source.getId());
            var effect = new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource();
            StackEntry entry = entry(source.getCard(), effect, source.getId());
            when(subjectResolutionService.permanents(gd, entry, effect, effect.subject())).thenReturn(List.of(target));

            exileTargetPermanentHandler.resolve(gd, entry, effect);

            assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(targetCard);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(target.getId());
        }

        @Test
        @DisplayName("Rejects a source link on a permanent removed from the game rather than exiled")
        void rejectsLinkOutsideGame() {
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> new ExileTargetPermanentEffect(
                            null, null, Subjects.source(), true, new ExileTargetPermanentEffect.SourceLink(null, false)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
