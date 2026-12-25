package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.KnowledgePoolExileAndCastEffect;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import com.github.laxika.magicalvibes.service.interaction.CardPickInteractionHandler;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgePoolExileAndCastEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private ExileService exileService;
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
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(
                () -> mock(com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        registry.register(new CardPickInteractionHandler(mock(ChoiceContinuationRegistry.class)));
        knowledgePoolExileAndCastHandler = new KnowledgePoolExileAndCastEffectHandler(gameLogService, registry, exileService);

    }

    // ===== Helper methods =====

        private Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.ARTIFACT);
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

                assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CardPick.class);
                assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class)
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
}
