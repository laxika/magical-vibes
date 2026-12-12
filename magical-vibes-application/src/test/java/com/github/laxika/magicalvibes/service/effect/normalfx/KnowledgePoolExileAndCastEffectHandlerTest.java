package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingKnowledgePoolCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.KnowledgePoolExileAndCastEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.KnowledgePoolCastChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgePoolExileAndCastEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PlayerInputService playerInputService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private SpellEvents spellEvents;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private ExileService exileService;
    @Mock private InputCompletionService inputCompletionService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private ValidTargetService validTargetService;
    @Mock private CastingPermissionService castingPermissionService;
    @Mock private FreeCastTargetSupport freeCastTargetSupport;
    @InjectMocks
    private ExileSupport exileSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private KnowledgePoolExileAndCastEffectHandler knowledgePoolExileAndCastHandler;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(gameQueryService.choosablePermanentIds(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenCallRealMethod();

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
        ReflectionTestUtils.setField(exileSupport, "exileCastTargetSupport", new ExileCastTargetSupport(
                gameQueryService, predicateEvaluationService, targetLegalityService, validTargetService));
        ReflectionTestUtils.setField(exileSupport, "castingPermissionService", castingPermissionService);
        ReflectionTestUtils.setField(exileSupport, "freeCastTargetSupport", freeCastTargetSupport);
        lenient().when(castingPermissionService.mayBeginCastDuringResolution(any(), any(), any())).thenReturn(true);
        lenient().when(castingPermissionService.canCastWithSpellTimingRestriction(any(), any(), any())).thenReturn(true);
        lenient().when(castingPermissionService.canCastWithCastCondition(any(), any(), any())).thenReturn(true);
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(
                () -> mock(com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        registry.register(new KnowledgePoolCastChoiceInteractionHandler(exileSupport));
        knowledgePoolExileAndCastHandler = new KnowledgePoolExileAndCastEffectHandler(gameLogService, registry, exileService);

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
            @DisplayName("Logs and returns when original spell is no longer on the stack")
            void fizzlesWhenOriginalSpellGone() {
                Card kpCard = createCard("Knowledge Pool");
                Permanent kp = new Permanent(kpCard);

                KnowledgePoolExileAndCastEffect effect = new KnowledgePoolExileAndCastEffect();
                // The cast trigger's entry: Knowledge Pool its source, the caster its "that player", the spell its
                // triggering card.
                StackEntry entry = TestStackDoor.triggered(kpCard, player1Id, kpCard.getName(),
                        List.of(effect), player1Id, kp.getId()
                );
                entry.setTriggeringCardId(UUID.randomUUID());


                knowledgePoolExileAndCastHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Knowledge Pool's ability — original spell is no longer on the stack.")));
            }

            @Test
            @DisplayName("Exiles original spell and logs no-choice when pool has no eligible cards")
            void noEligibleCardsInPool() {
                Card kpCard = createCard("Knowledge Pool");
                Permanent kp = new Permanent(kpCard);

                Card originalCard = createSorceryCard("Lightning Bolt");
                StackEntry originalSpell = new StackEntry(
                        StackEntryType.SORCERY_SPELL, originalCard, player1Id, originalCard.getName(),
                        List.of()
                );
                gd.stack.add(originalSpell);

                KnowledgePoolExileAndCastEffect effect = new KnowledgePoolExileAndCastEffect();
                // The cast trigger's entry: Knowledge Pool its source, the caster its "that player", the spell its
                // triggering card.
                StackEntry entry = TestStackDoor.triggered(kpCard, player1Id, kpCard.getName(),
                        List.of(effect), player1Id, kp.getId()
                );
                entry.setTriggeringCardId(originalCard.getId());

                stubExileCardTrackedWithSource();

                knowledgePoolExileAndCastHandler.resolve(gd, entry, effect);

                // Original spell removed from stack
                assertThat(gd.stack).doesNotContain(originalSpell);
                // Original card added to pool and exile
                assertThat(gd.getCardsExiledByPermanent(kp.getId())).contains(originalCard);
                verify(exileService).exileCard(gd, player1Id, originalCard, kp.getId());
                // No eligible cards A?†’ log message
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Knowledge Pool — no other nonland cards exiled. Player1 cannot cast a spell.")));
            }

            @Test
            @DisplayName("Presents choice when pool has eligible nonland cards")
            void presentsChoiceWhenEligibleCardsExist() {
                Card kpCard = createCard("Knowledge Pool");
                Permanent kp = new Permanent(kpCard);

                // Pre-seed pool with an eligible card
                Card poolCard = createSorceryCard("Doom Blade");
                gd.addToExile(player1Id, poolCard, kp.getId());

                Card originalCard = createSorceryCard("Lightning Bolt");
                StackEntry originalSpell = new StackEntry(
                        StackEntryType.SORCERY_SPELL, originalCard, player1Id, originalCard.getName(),
                        List.of()
                );
                gd.stack.add(originalSpell);

                KnowledgePoolExileAndCastEffect effect = new KnowledgePoolExileAndCastEffect();
                // The cast trigger's entry: Knowledge Pool its source, the caster its "that player", the spell its
                // triggering card.
                StackEntry entry = TestStackDoor.triggered(kpCard, player1Id, kpCard.getName(),
                        List.of(effect), player1Id, kp.getId()
                );
                entry.setTriggeringCardId(originalCard.getId());

                CardView mockCardView = mock(CardView.class);
                when(cardViewFactory.create(poolCard)).thenReturn(mockCardView);

                knowledgePoolExileAndCastHandler.resolve(gd, entry, effect);

                assertThat(gd.peekPendingInteraction(PendingKnowledgePoolCast.class).sourcePermanentId()).isEqualTo(kp.getId());
                assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.KnowledgePoolCastChoice.class);
                assertThat(gd.interaction.activeInteraction(PendingInteraction.KnowledgePoolCastChoice.class)
                        .validCardIds()).containsExactly(poolCard.getId());
                InteractionPromptMessage prompt =
                        (InteractionPromptMessage) new InteractionPromptProjectionRegistry(
                                cardViewFactory)
                                .project(gd, gd.interaction.activeInteraction(),
                                        gd.interaction.activeInteraction().decidingPlayerId())
                                .orElseThrow();
                assertThat(prompt.cardIds()).containsExactly(poolCard.getId());
                assertThat(prompt.cards()).containsExactly(mockCardView);
            }


    @Test
            @DisplayName("Player declines — logs and completes through the shared epilogue")
            void playerDeclines() {
                Player player = new Player(player1Id, "Player1");
                UUID kpId = UUID.randomUUID();
                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(), 1));

                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of());

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player1 declines to cast a spell from Knowledge Pool.")));
                // The epilogue resumes the Knowledge Pool trigger parked for this choice.
                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
                assertThat(gd.peekPendingInteraction(PendingKnowledgePoolCast.class)).isNull();
            }

            @Test
            @DisplayName("Non-targeted spell is put directly on the stack")
            void nonTargetedSpellOnStack() {
                Player player = new Player(player1Id, "Player1");
                Card chosenCard = createSorceryCard("Wrath of God");
                UUID kpId = UUID.randomUUID();

                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.addToExile(player1Id, chosenCard, kpId);
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(chosenCard.getId()), 1));

                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(chosenCard.getId()));

                // Card removed from pool and exile
                assertThat(gd.getCardsExiledByPermanent(kpId)).doesNotContain(chosenCard);
                assertThat(gd.getPlayerExiledCards(player1Id)).doesNotContain(chosenCard);
                // Spell on stack
                assertThat(gd.stack).anyMatch(se -> se.getCard() == chosenCard);
                assertThat(gd.getSpellsCastThisTurnCount(player1Id)).isEqualTo(1);
                verify(spellEvents).cast(gd, chosenCard, player1Id, false);
                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            }

            @Test
            @DisplayName("Chosen spell whose own timing restriction doesn't hold stays exiled with Knowledge Pool")
            void ownTimingRestrictionKeepsCardExiled() {
                Player player = new Player(player1Id, "Player1");
                Card chosenCard = createSorceryCard("Wrath of God");
                UUID kpId = UUID.randomUUID();
                when(castingPermissionService.canCastWithSpellTimingRestriction(any(), any(), any())).thenReturn(false);

                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.addToExile(player1Id, chosenCard, kpId);
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(chosenCard.getId()), 1));

                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(chosenCard.getId()));

                assertThat(gd.getCardsExiledByPermanent(kpId)).contains(chosenCard);
                assertThat(gd.stack).noneMatch(se -> se.getCard() == chosenCard);
                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            }

            @Test
            @DisplayName("Chosen spell with no legal target stays exiled with Knowledge Pool")
            void noLegalTargetKeepsCardExiled() {
                Player player = new Player(player1Id, "Player1");
                Card chosenCard = createSorceryCard("Vindicate");
                chosenCard.addSpellEffect(new ExileTargetPermanentEffect());
                UUID kpId = UUID.randomUUID();

                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.addToExile(player1Id, chosenCard, kpId);
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(chosenCard.getId()), 1));

                // Both battlefields are empty, so the spell can never be legally cast.
                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(chosenCard.getId()));

                // It was never cast, so it stays in the pool and can be chosen by a later trigger.
                assertThat(gd.getCardsExiledByPermanent(kpId)).contains(chosenCard);
                assertThat(gd.playerGraveyards.get(player1Id)).isEmpty();
                assertThat(gd.stack).isEmpty();
                verify(freeCastTargetSupport, never()).begin(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(),
                        org.mockito.ArgumentMatchers.anyBoolean(), any(), anyString());
                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            }

            @Test
            @DisplayName("Player-only targeting spell only offers players as targets, not creatures")
            void playerOnlySpellDoesNotOfferCreatureTargets() {
                Player player = new Player(player1Id, "Player1");
                Card chosenCard = createSorceryCard("Traumatize");
                chosenCard.addSpellEffect(new MillEffect(2, Subjects.targetPlayer()));
                UUID kpId = UUID.randomUUID();

                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.addToExile(player1Id, chosenCard, kpId);
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(chosenCard.getId()), 1));

                // Put a creature on the battlefield — it must NOT appear as a valid target
                Card creatureCard = createCreatureCard("Baneslayer Angel");
                addPermanent(player2Id, creatureCard);

                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(chosenCard.getId()));

                // The free cast's target choice is offered only the two player IDs
                @SuppressWarnings("unchecked")
                org.mockito.ArgumentCaptor<List<UUID>> targetsCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
                verify(freeCastTargetSupport).begin(eq(gd), eq(player1Id), any(), eq(chosenCard), any(), eq(0), eq(false),
                        targetsCaptor.capture(), anyString());
                List<UUID> validTargets = targetsCaptor.getValue();
                assertThat(validTargets).containsExactlyInAnyOrder(player1Id, player2Id);
            }

            @Test
            @DisplayName("Completes through the shared epilogue when the chosen card is not in the pool")
            void chosenCardNotInPool() {
                Player player = new Player(player1Id, "Player1");
                Card poolCard = createSorceryCard("Wrath of God");
                UUID kpId = UUID.randomUUID();

                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.addToExile(player1Id, poolCard, kpId);
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(poolCard.getId()), 1));

                // The pool is non-empty but the answer names a card that is not in it.
                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(UUID.randomUUID()));

                assertThat(gd.getCardsExiledByPermanent(kpId)).contains(poolCard);
                assertThat(gd.stack).isEmpty();
                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            }

            @Test
            @DisplayName("Completes through the shared epilogue when the pool is null")
            void broadcastsWhenPoolNull() {
                Player player = new Player(player1Id, "Player1");
                UUID kpId = UUID.randomUUID();
                gd.queueInteraction(new PendingKnowledgePoolCast(kpId));
                gd.interaction.beginInteraction(new PendingInteraction.KnowledgePoolCastChoice(player1Id, List.of(), 1));

                exileSupport.handleKnowledgePoolCastChoice(gd, player, List.of(UUID.randomUUID()));

                verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            }
}
