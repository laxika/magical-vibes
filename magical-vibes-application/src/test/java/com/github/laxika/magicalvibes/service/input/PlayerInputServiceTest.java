package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CardChoiceContext.ExileFoundCards.SearchedZones;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import com.github.laxika.magicalvibes.service.interaction.CardPickInteractionHandler;
import com.github.laxika.magicalvibes.service.interaction.ColorChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.interaction.HandCardChoiceInteractionHandlers;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.MayAbilityChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.interaction.MultiGraveyardChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.interaction.MultiPermanentChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerInputServiceTest {

    @Test
    void deferredDiscardSelectionsDoNotOpenDiscardEvents() {
        gd.eachPlayerRummage.active = true;
        gd.eachPlayerRummage.deferDiscards = true;
        gd.playerHands.get(PLAYER1_ID).add(createCreature("First card"));
        gd.playerHands.get(PLAYER2_ID).add(createCreature("Second card"));

        svc.beginDiscardChoice(gd, PLAYER1_ID, 1);
        assertThat(gd.discardEventPlayerId).isNull();
        gd.interaction.clearAwaitingInput();
        svc.beginDiscardChoice(gd, PLAYER2_ID, 1);

        assertThat(gd.discardEventPlayerId).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(PLAYER2_ID);
    }

    @Test
    void deferredDiscardChooserDoesNotOpenDiscardEvent() {
        gd.deferredDiscardChooserId = PLAYER1_ID;
        gd.playerHands.get(PLAYER1_ID).add(createCreature("First card"));

        svc.beginDiscardChoice(gd, PLAYER1_ID, 1);

        assertThat(gd.discardEventPlayerId).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(PLAYER1_ID);
    }

    @Test
    @DisplayName("Naming the card a stopped cast discards as a cost does not open a discard event")
    void castCostDiscardChoiceDoesNotOpenDiscardEvent() {
        gd.playerHands.get(PLAYER1_ID).add(createCreature("First card"));

        svc.beginDiscardChoice(gd, PLAYER1_ID, 1, DiscardFollowUp.castCostChoice(
                org.mockito.Mockito.mock(GameData.SpellCastReplay.class), null));

        assertThat(gd.discardEventPlayerId).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).playerId())
                .isEqualTo(PLAYER1_ID);
    }

    @org.mockito.Spy private CardViewFactory cardViewFactory = new CardViewFactory();
    @Mock private GameQueryService gameQueryService;
    @Mock private com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;

    private PlayerInputService svc;
    private InteractionPromptProjectionRegistry promptProjections;

    private GameData gd;

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(gameQueryService.choosablePermanentIds(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenCallRealMethod();
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(() -> mock(
                com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        registry.register(new MayAbilityChoiceInteractionHandler(
                mock(MayAbilityHandlerService.class)));
        registry.register(new CardPickInteractionHandler(
                mock(ChoiceContinuationRegistry.class)));
        registry.register(new MultiPermanentChoiceInteractionHandler(
                mock(MultiPermanentChoiceHandlerService.class)));
        registry.register(new MultiGraveyardChoiceInteractionHandler(
                mock(GraveyardChoiceHandlerService.class)));
        registry.register(new ColorChoiceInteractionHandler(
                mock(ChoiceHandlerService.class)));
        CardChoiceHandlerService cardChoiceHandlerService = mock(CardChoiceHandlerService.class);
        registry.register(new HandCardChoiceInteractionHandlers.HandCardChoiceInteractionHandler(
                cardChoiceHandlerService));
        registry.register(new HandCardChoiceInteractionHandlers.TargetedHandCardChoiceInteractionHandler(
                cardChoiceHandlerService));
        registry.register(new HandCardChoiceInteractionHandlers.DiscardChoiceInteractionHandler(
                cardChoiceHandlerService));
        registry.register(new HandCardChoiceInteractionHandlers.ExileFromHandChoiceInteractionHandler(
                cardChoiceHandlerService));
        registry.register(new HandCardChoiceInteractionHandlers.ImprintFromHandChoiceInteractionHandler(
                cardChoiceHandlerService));
        registry.register(new com.github.laxika.magicalvibes.service.interaction.PermanentChoiceInteractionHandler(
                mock(PermanentChoiceHandlerService.class)));
        registry.register(new com.github.laxika.magicalvibes.service.interaction.XValueChoiceInteractionHandler(
                mock(InputCompletionService.class),
                mock(com.github.laxika.magicalvibes.service.ability.AbilityActivationService.class),
                mock(org.springframework.beans.factory.ObjectProvider.class),
                mock(org.springframework.beans.factory.ObjectProvider.class),
                mock(org.springframework.beans.factory.ObjectProvider.class)));
        svc = new PlayerInputService(registry);
        ReflectionTestUtils.setField(svc, "gameQueryService", gameQueryService);
        ReflectionTestUtils.setField(svc, "castingCostService", castingCostService);
        promptProjections = new InteractionPromptProjectionRegistry(cardViewFactory);

        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Player1");
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIdToName.put(PLAYER1_ID, "Player1");
        gd.playerIdToName.put(PLAYER2_ID, "Player2");
        gd.playerBattlefields.put(PLAYER1_ID, new ArrayList<>());
        gd.playerBattlefields.put(PLAYER2_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER1_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER2_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER1_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER2_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER1_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER2_ID, new ArrayList<>());
        gd.playerManaPools.put(PLAYER1_ID, new ManaPool());
        gd.playerManaPools.put(PLAYER2_ID, new ManaPool());
    }

    private InteractionPromptMessage projectedPrompt() {
        return (InteractionPromptMessage) promptProjections
                .project(gd, gd.interaction.activeInteraction(),
                        gd.interaction.activeInteraction().decidingPlayerId())
                .orElseThrow();
    }

    private Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    @Test
    @DisplayName("Begins a spell odd/even choice with both options")
    void beginsSpellManaValueParityChoice() {
        svc.beginSpellManaValueParityChoice(gd, PLAYER1_ID);

        PendingInteraction.ColorChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactly("ODD", "EVEN");
        assertThat(choice.prompt().renderPublic()).isEqualTo("Choose odd or even.");
        assertThat(choice.decidingPlayerId()).isEqualTo(PLAYER1_ID);
    }

    // ========================================================================
    // Decision ownership
    // ========================================================================

    @Nested
    @DisplayName("Decision ownership")
    class DecisionOwnership {

        @Test
        @DisplayName("Keeps the affected player as decision owner when mind-controlled")
        void keepsAffectedPlayerAsDecisionOwnerWhenMindControlled() {
            UUID controllerId = UUID.randomUUID();
            gd.playerIdToName.put(controllerId, "Controller");
            gd.controlPlayer("Test", null, controllerId, PLAYER1_ID,
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

            svc.beginCardChoice(gd, PLAYER1_ID, List.of(0, 1), "Pick a card");

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER1_ID);
            assertThat(projectedPrompt()).isNotNull();
        }

        @Test
        @DisplayName("Stores the choosing player as decision owner")
        void storesChoosingPlayerAsDecisionOwner() {
            svc.beginCardChoice(gd, PLAYER1_ID, List.of(0), "Pick a card");

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER1_ID);
        }

        @Test
        @DisplayName("Another mind-controlled player does not change decision ownership")
        void otherMindControlledPlayerDoesNotChangeDecisionOwnership() {
            gd.controlPlayer("Test", null, UUID.randomUUID(), PLAYER2_ID,
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

            svc.beginCardChoice(gd, PLAYER1_ID, List.of(0), "Pick a card");

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER1_ID);
        }
    }

    // ========================================================================
    // beginCardChoice
    // ========================================================================

    @Nested
    @DisplayName("beginCardChoice")
    class BeginCardChoice {

        @Test
        @DisplayName("Sets interaction state to CARD_CHOICE")
        void setsInteractionState() {
            svc.beginCardChoice(gd, PLAYER1_ID, List.of(0, 1, 2), "Choose a card");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardChoice.class);
        }

        @Test
        @DisplayName("Sends correct message with valid indices and prompt")
        void sendsCorrectMessage() {
            List<Integer> indices = List.of(0, 2, 4);

            svc.beginCardChoice(gd, PLAYER1_ID, indices, "Choose one");

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIndices()).containsExactly(0, 2, 4);
            assertThat(msg.prompt()).isEqualTo("Choose one");
            assertThat(msg.declinable()).isTrue();
        }
    }

    // ========================================================================
    // beginTargetedCardChoice
    // ========================================================================

    @Nested
    @DisplayName("beginTargetedCardChoice")
    class BeginTargetedCardChoice {

        @Test
        @DisplayName("Sets interaction state to TARGETED_CARD_CHOICE")
        void setsInteractionState() {
            UUID targetId = UUID.randomUUID();

            svc.beginTargetedCardChoice(gd, PLAYER1_ID, List.of(0), "Choose", targetId);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.TargetedHandCardChoice.class);
        }

        @Test
        @DisplayName("Stores the correct decision owner")
        void storesDecisionOwner() {
            UUID targetId = UUID.randomUUID();

            svc.beginTargetedCardChoice(gd, PLAYER2_ID, List.of(1, 3), "Choose card", targetId);

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER2_ID);
        }
    }

    // ========================================================================
    // beginPermanentChoice
    // ========================================================================

    @Nested
    @DisplayName("beginPermanentChoice")
    class BeginPermanentChoice {

        @Test
        @DisplayName("Sets interaction state to PERMANENT_CHOICE")
        void setsInteractionState() {
            UUID permId = UUID.randomUUID();

            svc.beginPermanentChoice(gd, PLAYER1_ID, List.of(permId), null, "Pick a permanent");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage with valid IDs")
        void sendsMessage() {
            UUID perm1 = UUID.randomUUID();
            UUID perm2 = UUID.randomUUID();

            svc.beginPermanentChoice(gd, PLAYER1_ID, List.of(perm1, perm2), null, "Choose permanent");

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.permanentIds()).containsExactly(perm1, perm2);
            assertThat(msg.prompt()).isEqualTo("Choose permanent");
        }
    }

    // ========================================================================
    // beginAnyTargetChoice
    // ========================================================================

    @Nested
    @DisplayName("beginAnyTargetChoice")
    class BeginAnyTargetChoice {

        @Test
        @DisplayName("Sets interaction state to PERMANENT_CHOICE")
        void setsInteractionState() {
            UUID permId = UUID.randomUUID();

            svc.beginAnyTargetChoice(gd, PLAYER1_ID, List.of(permId), List.of(PLAYER2_ID), null, "Choose target");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        }

        @Test
        @DisplayName("Sends message with both permanent and player IDs")
        void sendsMessageWithBothTargetTypes() {
            UUID permId = UUID.randomUUID();

            svc.beginAnyTargetChoice(gd, PLAYER1_ID, List.of(permId), List.of(PLAYER2_ID), null, "Choose any");

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.permanentIds()).containsExactly(permId);
            assertThat(msg.playerIds()).containsExactly(PLAYER2_ID);
        }

        @Test
        @DisplayName("Leaves out a permanent that can't be chosen")
        void leavesOutAPermanentThatCantBeChosen() {
            Permanent unchoosable = new Permanent(createCreature("Glimpse, the Unthinkable"));
            Permanent choosable = new Permanent(createCreature("Grizzly Bears"));
            org.mockito.Mockito.when(gameQueryService.findPermanentById(gd, unchoosable.getId())).thenReturn(unchoosable);
            org.mockito.Mockito.when(gameQueryService.findPermanentById(gd, choosable.getId())).thenReturn(choosable);
            org.mockito.Mockito.when(gameQueryService.cantBeChosen(gd, unchoosable)).thenReturn(true);

            svc.beginAnyTargetChoice(gd, PLAYER1_ID, List.of(unchoosable.getId(), choosable.getId()),
                    List.of(PLAYER2_ID), null, "Choose any");

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(choosable.getId(), PLAYER2_ID);
        }

        @Test
        @DisplayName("Combines permanent and player IDs in interaction valid set")
        void combinesValidIds() {
            UUID permId = UUID.randomUUID();

            svc.beginAnyTargetChoice(gd, PLAYER1_ID, List.of(permId), List.of(PLAYER2_ID), null, "Choose any");

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).containsExactlyInAnyOrder(permId, PLAYER2_ID);
        }
    }

    // ========================================================================
    // beginMultiPermanentChoice
    // ========================================================================

    @Nested
    @DisplayName("beginMultiPermanentChoice")
    class BeginMultiPermanentChoice {

        @Test
        @DisplayName("Sets interaction state to MULTI_PERMANENT_CHOICE")
        void setsInteractionState() {
            UUID perm1 = UUID.randomUUID();

            svc.beginMultiPermanentChoice(gd, PLAYER1_ID, List.of(perm1), 3,
                    new MultiPermanentChoiceContext.TapAnyNumberPermanents(), "Choose up to 3");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage with correct maxCount")
        void sendsMessageWithMaxCount() {
            UUID perm1 = UUID.randomUUID();
            UUID perm2 = UUID.randomUUID();

            svc.beginMultiPermanentChoice(gd, PLAYER1_ID, List.of(perm1, perm2), 2,
                    new MultiPermanentChoiceContext.TapAnyNumberPermanents(), "Pick");

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.permanentIds()).containsExactly(perm1, perm2);
            assertThat(msg.maxCount()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("beginMultiPermanentOrPlayerChoice")
    class BeginMultiPermanentOrPlayerChoice {

        @Test
        @DisplayName("Leaves out a permanent that can't be chosen")
        void leavesOutAPermanentThatCantBeChosen() {
            Permanent unchoosable = new Permanent(createCreature("Glimpse, the Unthinkable"));
            Permanent choosable = new Permanent(createCreature("Grizzly Bears"));
            org.mockito.Mockito.when(gameQueryService.findPermanentById(gd, unchoosable.getId())).thenReturn(unchoosable);
            org.mockito.Mockito.when(gameQueryService.findPermanentById(gd, choosable.getId())).thenReturn(choosable);
            org.mockito.Mockito.when(gameQueryService.cantBeChosen(gd, unchoosable)).thenReturn(true);

            svc.beginMultiPermanentOrPlayerChoice(gd, PLAYER1_ID, List.of(unchoosable.getId(), choosable.getId()),
                    List.of(PLAYER2_ID), 2, null, "Choose up to two");

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactly(choosable.getId());
            assertThat(choice.validPlayerIds()).containsExactly(PLAYER2_ID);
        }
    }

    @Nested
    @DisplayName("Game-rule choices")
    class RuleChoices {

        @Test
        @DisplayName("A rule permanent choice offers every permanent, without asking whether it can be chosen")
        void rulePermanentChoiceOffersEveryPermanent() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();

            svc.beginRulePermanentChoice(gd, PLAYER1_ID, List.of(first, second),
                    new PermanentChoiceContext.LegendRule("Glimpse, the Unthinkable", List.of(first, second)),
                    "Choose one to keep.");

            PendingInteraction.PermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice.validIds()).containsExactlyInAnyOrder(first, second);
            assertThat(choice.context()).isInstanceOf(PermanentChoiceContext.LegendRule.class);
            org.mockito.Mockito.verify(gameQueryService, org.mockito.Mockito.never()).cantBeChosen(any(), any());
        }

        @Test
        @DisplayName("A rule any-target choice offers every permanent and player")
        void ruleAnyTargetChoiceOffersEveryPermanentAndPlayer() {
            UUID permanentId = UUID.randomUUID();

            svc.beginRuleAnyTargetChoice(gd, PLAYER1_ID, List.of(permanentId), List.of(PLAYER2_ID), null,
                    "Choose what it enchants.");

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(permanentId, PLAYER2_ID);
            org.mockito.Mockito.verify(gameQueryService, org.mockito.Mockito.never()).cantBeChosen(any(), any());
        }

        @Test
        @DisplayName("A rule multi-permanent choice offers every permanent")
        void ruleMultiPermanentChoiceOffersEveryPermanent() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();

            svc.beginRuleMultiPermanentChoice(gd, PLAYER1_ID, List.of(first, second), 2, null,
                    "Separate them into two piles.");

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice.validIds()).containsExactly(first, second);
            assertThat(choice.maxCount()).isEqualTo(2);
            org.mockito.Mockito.verify(gameQueryService, org.mockito.Mockito.never()).cantBeChosen(any(), any());
        }
    }

    @Nested
    @DisplayName("Permanent, any-target and multi-permanent prompts that name an object")
    class PromptsNamingAnObject {

        private GameText namingHiddenBears() {
            Card bears = createCreature("Grizzly Bears");
            return GameText.builder().ref(new GameText.ObjectRef(bears, "a face-down permanent", Set.of(PLAYER1_ID)))
                    .text(" — choose a permanent.").build();
        }

        private String projectedFor(UUID recipientId) {
            return ((InteractionPromptMessage) promptProjections
                    .project(gd, gd.interaction.activeInteraction(), recipientId).orElseThrow()).prompt();
        }

        @Test
        @DisplayName("A permanent choice names the object to a player who may look at it and masks it for another")
        void permanentChoiceRendersForEachRecipient() {
            svc.beginPermanentChoice(gd, PLAYER1_ID, List.of(UUID.randomUUID()), null, namingHiddenBears());

            assertThat(projectedFor(PLAYER1_ID)).isEqualTo("Grizzly Bears — choose a permanent.");
            assertThat(projectedFor(PLAYER2_ID)).isEqualTo("a face-down permanent — choose a permanent.");
        }

        @Test
        @DisplayName("A permanent choice with a context keeps that context and renders its prompt per recipient")
        void permanentChoiceWithContextRendersForEachRecipient() {
            UUID first = UUID.randomUUID();
            var context = new PermanentChoiceContext.LegendRule("Glimpse, the Unthinkable", List.of(first));

            svc.beginPermanentChoice(gd, PLAYER1_ID, List.of(first), context, namingHiddenBears());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).context())
                    .isEqualTo(context);
            assertThat(projectedFor(PLAYER2_ID)).doesNotContain("Grizzly Bears");
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
        }

        @Test
        @DisplayName("An any-target choice renders its prompt per recipient and keeps the player ids")
        void anyTargetChoiceRendersForEachRecipient() {
            UUID permanentId = UUID.randomUUID();

            svc.beginAnyTargetChoice(gd, PLAYER1_ID, List.of(permanentId), List.of(PLAYER2_ID), null, namingHiddenBears());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(permanentId, PLAYER2_ID);
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");
        }

        @Test
        @DisplayName("A player choice renders its prompt per recipient")
        void playerChoiceRendersForEachRecipient() {
            svc.beginPlayerChoice(gd, PLAYER1_ID, List.of(PLAYER1_ID, PLAYER2_ID), null, namingHiddenBears());

            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");
        }

        @Test
        @DisplayName("A multi-permanent choice renders its prompt per recipient")
        void multiPermanentChoiceRendersForEachRecipient() {
            svc.beginMultiPermanentChoice(gd, PLAYER1_ID, List.of(UUID.randomUUID()), 1, null, namingHiddenBears());

            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");
        }

        @Test
        @DisplayName("A multi-permanent or player choice renders its prompt per recipient")
        void multiPermanentOrPlayerChoiceRendersForEachRecipient() {
            svc.beginMultiPermanentOrPlayerChoice(gd, PLAYER1_ID, List.of(UUID.randomUUID()), List.of(PLAYER2_ID), 2,
                    null, namingHiddenBears());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validPlayerIds())
                    .containsExactly(PLAYER2_ID);
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");
        }

        @Test
        @DisplayName("Game-rule choices render their prompts per recipient")
        void ruleChoicesRenderForEachRecipient() {
            UUID permanentId = UUID.randomUUID();

            svc.beginRulePermanentChoice(gd, PLAYER1_ID, List.of(permanentId), null, namingHiddenBears());
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");

            svc.beginRuleAnyTargetChoice(gd, PLAYER1_ID, List.of(permanentId), List.of(PLAYER2_ID), null,
                    namingHiddenBears());
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");

            svc.beginRuleMultiPermanentChoice(gd, PLAYER1_ID, List.of(permanentId), 1, null, namingHiddenBears());
            assertThat(projectedFor(PLAYER1_ID)).startsWith("Grizzly Bears");
            assertThat(projectedFor(PLAYER2_ID)).startsWith("a face-down permanent");
        }

        @Test
        @DisplayName("A fixed-text prompt reads the same to every recipient")
        void fixedTextPromptReadsTheSameToEveryone() {
            svc.beginPermanentChoice(gd, PLAYER1_ID, List.of(UUID.randomUUID()), null, "Choose a permanent.");

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).prompt())
                    .isEqualTo(GameText.plain("Choose a permanent."));
            assertThat(projectedFor(PLAYER1_ID)).isEqualTo("Choose a permanent.");
            assertThat(projectedFor(PLAYER2_ID)).isEqualTo("Choose a permanent.");
        }

        @Test
        @DisplayName("A discard choice renders its prompt per recipient")
        void discardChoiceRendersForEachRecipient() {
            gd.playerHands.get(PLAYER1_ID).add(createCreature("Hand card"));

            svc.beginDiscardChoice(gd, PLAYER1_ID, List.of(0), namingHiddenBears(), 1,
                    DiscardFollowUp.NONE);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).remainingCount())
                    .isEqualTo(1);
            assertThat(projectedFor(PLAYER1_ID)).isEqualTo("Grizzly Bears — choose a permanent.");
            assertThat(projectedFor(PLAYER2_ID)).isEqualTo("a face-down permanent — choose a permanent.");
        }

        @Test
        @DisplayName("A hand-card choice for a permanent renders its prompt per recipient and keeps the permanent")
        void targetedCardChoiceRendersForEachRecipient() {
            UUID targetId = UUID.randomUUID();

            svc.beginTargetedCardChoice(gd, PLAYER1_ID, List.of(0), namingHiddenBears(), targetId, false);

            PendingInteraction.TargetedHandCardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.TargetedHandCardChoice.class);
            assertThat(choice.targetId()).isEqualTo(targetId);
            assertThat(choice.declinable()).isFalse();
            assertThat(projectedFor(PLAYER1_ID)).isEqualTo("Grizzly Bears — choose a permanent.");
            assertThat(projectedFor(PLAYER2_ID)).isEqualTo("a face-down permanent — choose a permanent.");
        }

        @Test
        @DisplayName("A graveyard pick renders its prompt per recipient")
        void multiGraveyardChoiceRendersForEachRecipient() {
            Card card = createCreature("Grave Creature");

            svc.beginMultiGraveyardChoice(gd, PLAYER1_ID, List.of(card), 1, namingHiddenBears());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                    .containsExactly(card);
            assertThat(projectedFor(PLAYER1_ID)).isEqualTo("Grizzly Bears — choose a permanent.");
            assertThat(projectedFor(PLAYER2_ID)).isEqualTo("a face-down permanent — choose a permanent.");
        }
    }

    @Test
    @DisplayName("A villainous choice offers every option and says which time it is faced only when it is faced several times")
    void villainousChoicePrompt() {
        Card source = createCreature("Dalek");
        ChooseOneEffect options = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Sacrifice", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Let them draw", new DrawCardEffect(2))));

        svc.beginVillainousChoice(gd, PLAYER2_ID, source, options, 1, 1);
        PendingInteraction.ColorChoice once = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(once.playerId()).isEqualTo(PLAYER2_ID);
        assertThat(once.options()).containsExactly("Sacrifice", "Let them draw");
        assertThat(once.disabledOptions()).isEmpty();
        assertThat(once.prompt().renderPublic()).isEqualTo("Dalek - Villainous choice: choose one.");
        gd.interaction.clearAwaitingInput();

        svc.beginVillainousChoice(gd, PLAYER2_ID, source, options, 2, 3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).prompt().renderPublic())
                .isEqualTo("Dalek - Villainous choice 2 of 3: choose one.");
    }

    @Nested
    @DisplayName("Counter assignment choices")
    class CounterAssignmentChoices {

        @Test
        @DisplayName("Triggered distribution requires every remaining counter on the final target")
        void triggeredDistributionRequiresEveryRemainingCounterOnFinalTarget() {
            UUID firstTargetId = UUID.randomUUID();
            UUID finalTargetId = UUID.randomUUID();
            ChoiceContext.CounterDistributionAssignment context =
                    new ChoiceContext.CounterDistributionAssignment(dividedBy(List.of()),
                            CounterType.PLUS_ONE_PLUS_ONE, List.of(firstTargetId, finalTargetId),
                            Map.of(firstTargetId, 2), 7, 1, false);

            svc.beginCounterDistributionAssignmentChoice(gd, PLAYER1_ID, context);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("5");
        }

        private ChoiceContext.CounterDistributionAssignment.Divided dividedBy(List<CardEffect> effects) {
            return new ChoiceContext.CounterDistributionAssignment.AbilityOnStack(UUID.randomUUID(),
                    createCreature("Source"), effects);
        }

        @Test
        @DisplayName("Divided damage and divided prevention prompts name what is being divided")
        void dividedPromptNamesDamageOrPrevention() {
            List<UUID> targets = List.of(UUID.randomUUID(), UUID.randomUUID());

            svc.beginCounterDistributionAssignmentChoice(gd, PLAYER1_ID,
                    new ChoiceContext.CounterDistributionAssignment(
                            dividedBy(List.of(DealDividedDamageEffect.chosenAmongAnyTargetsEtb(3, 3))),
                            null, targets, 3, false));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).prompt().renderPublic())
                    .isEqualTo("Choose how much damage to deal to this target.");

            svc.beginCounterDistributionAssignmentChoice(gd, PLAYER1_ID,
                    new ChoiceContext.CounterDistributionAssignment(
                            dividedBy(List.of(PreventDividedDamageEffect.chosenAmongAnyTargetsEtb(5))),
                            null, targets, 5, false));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).prompt().renderPublic())
                    .isEqualTo("Choose how much damage to prevent for this target.");
        }

        @Test
        @DisplayName("A division as an effect resolves asks the chooser for 0 to what is left, naming the permanent")
        void resolutionDivisionAsksForNoneToWhatIsLeft() {
            UUID recipientId = UUID.randomUUID();

            svc.beginResolutionDivisionChoice(gd, PLAYER2_ID, recipientId, 4,
                    GameText.plain("Choose a share."), GameText.plain("Source"));

            PendingInteraction.XValueChoice choice = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(choice.playerId()).isEqualTo(PLAYER2_ID);
            assertThat(choice.minValue()).isZero();
            assertThat(choice.maxValue()).isEqualTo(4);
            assertThat(choice.divisionRecipientId()).isEqualTo(recipientId);
            assertThat(choice.manaPayment()).isFalse();
        }
    }

    // ========================================================================
    // beginMultiGraveyardChoice
    // ========================================================================

    @Nested
    @DisplayName("beginMultiGraveyardChoice")
    class BeginMultiGraveyardChoice {

        @Test
        @DisplayName("Sets interaction state to MULTI_GRAVEYARD_CHOICE")
        void setsInteractionState() {
            Card card = createCreature("Grave Creature");

            svc.beginMultiGraveyardChoice(gd, PLAYER1_ID, List.of(card), 2, "Choose cards");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage")
        void sendsMessage() {
            Card card = createCreature("Grave Creature");

            svc.beginMultiGraveyardChoice(gd, PLAYER1_ID, List.of(card), 5, "Choose");

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIds()).containsExactly(card.getId());
            assertThat(msg.maxCount()).isEqualTo(5);
        }
    }

    // ========================================================================
    // beginColorChoice
    // ========================================================================

    @Nested
    @DisplayName("beginColorChoice")
    class BeginColorChoice {

        @Test
        @DisplayName("Sets interaction state to COLOR_CHOICE")
        void setsInteractionState() {
            UUID permId = UUID.randomUUID();

            svc.beginColorChoice(gd, PLAYER1_ID, permId, null);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        }

        @Test
        @DisplayName("Sends five color options")
        void sendsFiveColors() {
            svc.beginColorChoice(gd, PLAYER1_ID, UUID.randomUUID(), null);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("WHITE", "BLUE", "BLACK", "RED", "GREEN");
            assertThat(msg.prompt()).isEqualTo("Choose a color.");
        }

        @Test
        @DisplayName("Stores the chosen-color life-gain context")
        void storesChosenColorLifeGainContext() {
            Card sourceCard = createCreature("Treva");
            svc.beginGainLifePerPermanentOfChosenColorChoice(gd, PLAYER1_ID, sourceCard,
                    com.github.laxika.magicalvibes.model.StackEntryType.TRIGGERED_ABILITY);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                    .isInstanceOf(ChoiceContext.GainLifePerPermanentOfChosenColorChoice.class);
        }
    }

    // ========================================================================
    // beginProtectionColorChoice
    // ========================================================================

    @Nested
    @DisplayName("beginProtectionColorChoice")
    class BeginProtectionColorChoice {

        @Test
        @DisplayName("Includes ARTIFACT option when includeArtifacts=true")
        void includesArtifactOption() {
            UUID targetId = UUID.randomUUID();

            svc.beginProtectionColorChoice(gd, PLAYER1_ID, targetId, true);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("ARTIFACT", "WHITE", "BLUE", "BLACK", "RED", "GREEN");
            assertThat(msg.prompt()).isEqualTo("Choose a color or artifacts.");
        }

        @Test
        @DisplayName("Excludes ARTIFACT option when includeArtifacts=false")
        void excludesArtifactOption() {
            UUID targetId = UUID.randomUUID();

            svc.beginProtectionColorChoice(gd, PLAYER1_ID, targetId, false);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("WHITE", "BLUE", "BLACK", "RED", "GREEN");
            assertThat(msg.prompt()).isEqualTo("Choose a color.");
        }

        @Test
        @DisplayName("Stores ProtectionColorChoice context")
        void storesContext() {
            UUID targetId = UUID.randomUUID();

            svc.beginProtectionColorChoice(gd, PLAYER1_ID, targetId, true);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.ProtectionColorChoice.class);
            ChoiceContext.ProtectionColorChoice ctx = (ChoiceContext.ProtectionColorChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.targetIds()).containsExactly(targetId);
            assertThat(ctx.includeArtifacts()).isTrue();
        }

        @Test
        @DisplayName("Stores every target of a shared protection choice")
        void storesAllTargets() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();

            svc.beginProtectionColorChoice(gd, PLAYER1_ID, List.of(first, second), false);

            ChoiceContext.ProtectionColorChoice ctx = (ChoiceContext.ProtectionColorChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.targetIds()).containsExactly(first, second);
            assertThat(ctx.playerIds()).isEmpty();
            assertThat(ctx.includeArtifacts()).isFalse();
        }

        @Test
        @DisplayName("Stores the players that share the protection choice with the permanents")
        void storesPlayers() {
            UUID permanentId = UUID.randomUUID();

            svc.beginProtectionColorChoice(gd, PLAYER1_ID, List.of(permanentId), List.of(PLAYER1_ID), false, false);

            ChoiceContext.ProtectionColorChoice ctx = (ChoiceContext.ProtectionColorChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.targetIds()).containsExactly(permanentId);
            assertThat(ctx.playerIds()).containsExactly(PLAYER1_ID);
            assertThat(projectedPrompt().options()).containsExactly("WHITE", "BLUE", "BLACK", "RED", "GREEN");
        }
    }

    // ========================================================================
    // beginKeywordChoice
    // ========================================================================

    @Nested
    @DisplayName("beginKeywordChoice")
    class BeginKeywordChoice {

        @Test
        @DisplayName("Sends keyword names as options")
        void sendsKeywordNames() {
            UUID targetId = UUID.randomUUID();
            List<Keyword> options = List.of(Keyword.FLYING, Keyword.TRAMPLE, Keyword.LIFELINK);

            svc.beginKeywordChoice(gd, PLAYER1_ID, targetId, options);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("FLYING", "TRAMPLE", "LIFELINK");
            assertThat(msg.prompt()).isEqualTo("Choose a keyword to grant.");
        }

        @Test
        @DisplayName("Stores KeywordGrantChoice context")
        void storesContext() {
            UUID targetId = UUID.randomUUID();
            List<Keyword> options = List.of(Keyword.FLYING, Keyword.FIRST_STRIKE);

            svc.beginKeywordChoice(gd, PLAYER1_ID, targetId, options);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.KeywordGrantChoice.class);
            ChoiceContext.KeywordGrantChoice ctx = (ChoiceContext.KeywordGrantChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.targetId()).isEqualTo(targetId);
            assertThat(ctx.options()).containsExactly(Keyword.FLYING, Keyword.FIRST_STRIKE);
        }
    }

    // ========================================================================
    // beginSubtypeChoice
    // ========================================================================

    @Nested
    @DisplayName("beginSubtypeChoice")
    class BeginSubtypeChoice {

        @Test
        @DisplayName("Excludes non-creature subtypes from options")
        void excludesNonCreatureSubtypes() {
            UUID permId = UUID.randomUUID();

            svc.beginSubtypeChoice(gd, PLAYER1_ID, permId);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).doesNotContain("FOREST", "MOUNTAIN", "ISLAND", "PLAINS", "SWAMP", "AURA", "EQUIPMENT", "LOCUS",
                    "URZAS", "MINE", "POWER_PLANT", "TOWER");
            assertThat(msg.prompt()).isEqualTo("Choose a creature type.");
        }

        @Test
        @DisplayName("Stores SubtypeChoice context")
        void storesContext() {
            UUID permId = UUID.randomUUID();

            svc.beginSubtypeChoice(gd, PLAYER1_ID, permId);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.SubtypeChoice.class);
            ChoiceContext.SubtypeChoice ctx = (ChoiceContext.SubtypeChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.permanentId()).isEqualTo(permId);
        }
    }

    // ========================================================================
    // beginPermanentTypeChoice
    // ========================================================================

    @Nested
    @DisplayName("beginPermanentTypeChoice")
    class BeginPermanentTypeChoice {

        @Test
        @DisplayName("Sends the six permanent type options")
        void sendsPermanentTypes() {
            svc.beginPermanentTypeChoice(gd, PLAYER1_ID, GraveyardChoiceDestination.BATTLEFIELD);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly(
                    "ARTIFACT", "BATTLE", "CREATURE", "ENCHANTMENT", "LAND", "PLANESWALKER");
            assertThat(msg.prompt()).isEqualTo("Choose a permanent type.");
        }

        @Test
        @DisplayName("Stores PermanentTypeChoice context with its destination")
        void storesContext() {
            svc.beginPermanentTypeChoice(gd, PLAYER1_ID, GraveyardChoiceDestination.HAND);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.PermanentTypeChoice.class);
            ChoiceContext.PermanentTypeChoice ctx = (ChoiceContext.PermanentTypeChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.controllerId()).isEqualTo(PLAYER1_ID);
            assertThat(ctx.destination()).isEqualTo(GraveyardChoiceDestination.HAND);
        }
    }

    @Nested
    @DisplayName("beginSpellPlaneswalkerTypeChoice")
    class BeginSpellPlaneswalkerTypeChoice {

        @Test
        @DisplayName("Offers the planeswalker types only and stores SpellPlaneswalkerTypeChoice context")
        void offersPlaneswalkerTypes() {
            svc.beginSpellPlaneswalkerTypeChoice(gd, PLAYER1_ID);

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.options()).contains("JACE", "CHANDRA").doesNotContain("ELF", "FOREST");
            assertThat(choice.context()).isEqualTo(new ChoiceContext.SpellPlaneswalkerTypeChoice(PLAYER1_ID));
        }
    }

    @Nested
    @DisplayName("beginSpellLandTypeChoice")
    class BeginSpellLandTypeChoice {

        @Test
        @DisplayName("Offers every land type, basic and nonbasic, and stores SpellLandTypeChoice context")
        void offersEveryLandType() {
            svc.beginSpellLandTypeChoice(gd, PLAYER1_ID);

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.options()).contains("FOREST", "ISLAND", "DESERT", "GATE", "URZAS")
                    .doesNotContain("ELF", "JACE");
            assertThat(choice.context()).isEqualTo(new ChoiceContext.SpellLandTypeChoice(PLAYER1_ID));
        }
    }

    @Nested
    @DisplayName("beginSpellCardTypeChoice")
    class BeginSpellCardTypeChoice {

        @Test
        @DisplayName("Sends every card type option")
        void sendsCardTypes() {
            svc.beginSpellCardTypeChoice(gd, PLAYER1_ID);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly(
                    "LAND", "CREATURE", "ENCHANTMENT", "SORCERY", "INSTANT", "ARTIFACT",
                    "PLANESWALKER", "BATTLE", "KINDRED", "PLANE", "PHENOMENON", "SCHEME", "CONSPIRACY", "DUNGEON",
                    "VANGUARD");
            assertThat(msg.prompt()).isEqualTo("Choose a card type.");
        }

        @Test
        @DisplayName("Stores SpellCardTypeChoice context")
        void storesContext() {
            svc.beginSpellCardTypeChoice(gd, PLAYER1_ID);

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.context()).isInstanceOf(ChoiceContext.SpellCardTypeChoice.class);
            assertThat(((ChoiceContext.SpellCardTypeChoice) choice.context()).controllerId())
                    .isEqualTo(PLAYER1_ID);
        }
    }

    // ========================================================================
    // beginBasicLandTypeChoice
    // ========================================================================

    @Nested
    @DisplayName("beginBasicLandTypeChoice")
    class BeginBasicLandTypeChoice {

        @Test
        @DisplayName("Sends five basic land type options")
        void sendsBasicLandTypes() {
            UUID permId = UUID.randomUUID();

            svc.beginBasicLandTypeChoice(gd, PLAYER1_ID, permId);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("PLAINS", "ISLAND", "SWAMP", "MOUNTAIN", "FOREST");
            assertThat(msg.prompt()).isEqualTo("Choose a basic land type.");
        }

        @Test
        @DisplayName("Stores BasicLandTypeChoice context")
        void storesContext() {
            UUID permId = UUID.randomUUID();

            svc.beginBasicLandTypeChoice(gd, PLAYER1_ID, permId);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.BasicLandTypeChoice.class);
            ChoiceContext.BasicLandTypeChoice ctx = (ChoiceContext.BasicLandTypeChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.permanentId()).isEqualTo(permId);
        }

        @Test
        @DisplayName("Offers only the allowed types when the choice is restricted")
        void sendsOnlyAllowedTypes() {
            UUID permId = UUID.randomUUID();

            svc.beginBasicLandTypeChoice(gd, PLAYER1_ID, permId, false, false,
                    List.of(CardSubtype.ISLAND, CardSubtype.SWAMP));

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("ISLAND", "SWAMP");

            ChoiceContext.BasicLandTypeChoice ctx =
                    (ChoiceContext.BasicLandTypeChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.allowedTypes()).containsExactly(CardSubtype.ISLAND, CardSubtype.SWAMP);
        }

        @Test
        @DisplayName("Offers only the allowed types for a target land choice")
        void sendsOnlyAllowedTargetLandTypes() {
            UUID targetLandId = UUID.randomUUID();

            svc.beginAddBasicLandTypeChoice(gd, PLAYER1_ID, targetLandId,
                    Duration.UNTIL_END_OF_TURN,
                    true, List.of(CardSubtype.PLAINS, CardSubtype.ISLAND));

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).containsExactly("PLAINS", "ISLAND");

            ChoiceContext.AddBasicLandTypeChoice ctx =
                    (ChoiceContext.AddBasicLandTypeChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.allowedTypes()).containsExactly(CardSubtype.PLAINS, CardSubtype.ISLAND);
            assertThat(ctx.replacing()).isTrue();
        }
    }

    // ========================================================================
    // beginCardNameChoice
    // ========================================================================

    @Nested
    @DisplayName("beginCardNameChoice")
    class BeginCardNameChoice {

        private BattlefieldEntryRequest beginCardNameChoice(ChooseCardNameOnEnterEffect effect, Card source) {
            BattlefieldEntryRequest request = new BattlefieldEntryRequest(PLAYER1_ID, new Permanent(source), Set.of(),
                    List.of(), 0, false, List.of());
            svc.beginCardNameChoice(gd, PLAYER1_ID, effect, request);
            return request;
        }

        @Test
        @DisplayName("Collects card names from all zones when no exclusions")
        void collectsFromAllZones() {
            Card handCard = createCreature("Alpha");
            Card bfCard = createCreature("Bravo");
            Card gyCard = createCreature("Charlie");
            Card deckCard = createCreature("Delta");
            Card exiledCard = createCreature("Echo");
            Card sourceCard = createCreature("Source");

            gd.playerHands.get(PLAYER1_ID).add(handCard);
            gd.playerBattlefields.get(PLAYER1_ID).add(new Permanent(bfCard));
            gd.playerGraveyards.get(PLAYER1_ID).add(gyCard);
            gd.playerDecks.get(PLAYER1_ID).add(deckCard);
            gd.addToExile(PLAYER1_ID, exiledCard);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Alpha", "Bravo", "Charlie", "Delta", "Echo");
            assertThat(msg.prompt()).isEqualTo("Choose a card name.");
        }

        @Test
        @DisplayName("Collects card names from the stack")
        void collectsFromStack() {
            Card stackCard = createCreature("StackCreature");
            Card sourceCard = createCreature("Source");
            gd.stack.add(new StackEntry(stackCard, PLAYER1_ID));

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("StackCreature");
        }

        @Test
        @DisplayName("Excludes cards with excluded types")
        void excludesCardsByType() {
            Card creature = createCreature("Bear");
            Card land = createCard("Mountain", CardType.LAND);
            Card sourceCard = createCreature("Source");

            gd.playerHands.get(PLAYER1_ID).add(creature);
            gd.playerHands.get(PLAYER1_ID).add(land);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(List.of(CardType.LAND)), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Bear");
            assertThat(msg.options()).doesNotContain("Mountain");
            assertThat(msg.prompt()).isEqualTo("Choose a nonland card name.");
        }

        @Test
        @DisplayName("Excludes cards with matching additional types")
        void excludesAdditionalTypes() {
            Card artifactCreature = createCreature("Golem");
            artifactCreature.setAdditionalTypes(Set.of(CardType.ARTIFACT));
            Card pureCreature = createCreature("Bear");
            Card sourceCard = createCreature("Source");

            gd.playerHands.get(PLAYER1_ID).add(artifactCreature);
            gd.playerHands.get(PLAYER1_ID).add(pureCreature);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(List.of(CardType.ARTIFACT)), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Bear");
            assertThat(msg.options()).doesNotContain("Golem");
        }

        @Test
        @DisplayName("The choice carries the entry it pauses")
        void carriesThePausedEntry() {
            Card land = createCard("Forest", CardType.LAND);
            gd.playerHands.get(PLAYER1_ID).add(land);

            BattlefieldEntryRequest request =
                    beginCardNameChoice(new ChooseCardNameOnEnterEffect(CardType.LAND), land);

            var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(((ChoiceContext.CardNameChoice) choice.context()).entryRequest()).isSameAs(request);
            assertThat(choice.options()).contains("Forest");
        }

        @Test
        @DisplayName("With no revealed card to name, no choice starts")
        void noRevealedCardStartsNoChoice() {
            BattlefieldEntryRequest request = new BattlefieldEntryRequest(PLAYER1_ID,
                    new Permanent(createCreature("Source")), Set.of(), List.of(), 0, false, List.of());

            assertThat(svc.beginCardNameChoice(gd, PLAYER1_ID, new ChooseCardNameOnEnterEffect(List.of(CardType.LAND),
                    ChooseCardNameOnEnterEffect.HandAccess.REVEAL_OPPONENT_HAND), request)).isFalse();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        }

        @Test
        @DisplayName("Restricts names to cards with the required type")
        void restrictsNamesToRequiredType() {
            Card land = createCard("Forest", CardType.LAND);
            Card creature = createCreature("Bear");
            Card sourceCard = createCreature("Source");

            gd.playerHands.get(PLAYER1_ID).add(land);
            gd.playerHands.get(PLAYER1_ID).add(creature);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(CardType.LAND), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Forest");
            assertThat(msg.options()).doesNotContain("Bear");
            assertThat(msg.prompt()).isEqualTo("Choose a land card name.");
            ChoiceContext.CardNameChoice ctx =
                    (ChoiceContext.CardNameChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.requiredType()).isEqualTo(CardType.LAND);
        }

        @Test
        @DisplayName("A double-faced card's faces are each offered by their own types")
        void offersABackFaceByItsOwnTypes() {
            Card front = createCard("Front Enchantment", CardType.ENCHANTMENT);
            front.setBackFaceCard(createCard("Back Land", CardType.LAND));
            gd.playerHands.get(PLAYER1_ID).add(front);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(CardType.LAND), createCreature("Source"));

            assertThat(projectedPrompt().options()).contains("Back Land").doesNotContain("Front Enchantment");
        }

        @Test
        @DisplayName("Returns sorted unique names")
        void returnsSortedUniqueNames() {
            Card card1 = createCreature("Zebra");
            Card card2 = createCreature("Alpha");
            Card card3 = createCreature("Alpha"); // duplicate
            Card sourceCard = createCreature("Source");

            gd.playerHands.get(PLAYER1_ID).add(card1);
            gd.playerHands.get(PLAYER1_ID).add(card2);
            gd.playerHands.get(PLAYER2_ID).add(card3);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(), sourceCard);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).doesNotHaveDuplicates();
            // Names should be sorted alphabetically (TreeSet)
            int alphaIdx = msg.options().indexOf("Alpha");
            int zebraIdx = msg.options().indexOf("Zebra");
            assertThat(alphaIdx).isLessThan(zebraIdx);
        }

        @Test
        @DisplayName("Stores CardNameChoice context")
        void storesContext() {
            Card sourceCard = createCreature("Source");
            List<CardType> excluded = List.of(CardType.LAND);

            beginCardNameChoice(new ChooseCardNameOnEnterEffect(excluded), sourceCard);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.CardNameChoice.class);
            ChoiceContext.CardNameChoice ctx = (ChoiceContext.CardNameChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.card()).isEqualTo(sourceCard);
            assertThat(ctx.controllerId()).isEqualTo(PLAYER1_ID);
            assertThat(ctx.excludedTypes()).containsExactly(CardType.LAND);
        }
    }

    // ========================================================================
    // beginCardNameAtResolutionChoice
    // ========================================================================

    @Nested
    @DisplayName("beginCardNameAtResolutionChoice")
    class BeginCardNameAtResolutionChoice {

        private void beginNameChoice(ChooseCardNameAtResolutionEffect choice) {
            svc.beginCardNameAtResolutionChoice(gd, new ChoiceContext.ChooseCardNameAtResolutionChoice(
                    createCard("Memoricide", CardType.SORCERY), PLAYER1_ID, null, choice, null));
        }

        @Test
        @DisplayName("Stores choosingPlayerId as the decision owner")
        void storesChoosingPlayer() {
            Card card = createCreature("Bear");
            gd.playerHands.get(PLAYER2_ID).add(card);

            beginNameChoice(ChooseCardNameAtResolutionEffect.excluding(CardType.LAND));

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER1_ID);
        }

        @Test
        @DisplayName("A required type offers only names of cards with that type")
        void requiredTypeOffersOnlyMatchingNames() {
            Card artifact = createCard("Sol Ring", CardType.ARTIFACT);
            Card creature = createCreature("Bear");
            gd.playerHands.get(PLAYER1_ID).add(artifact);
            gd.playerHands.get(PLAYER1_ID).add(creature);

            beginNameChoice(new ChooseCardNameAtResolutionEffect(CardType.ARTIFACT));

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Sol Ring");
            assertThat(msg.options()).doesNotContain("Bear");
        }

        @Test
        @DisplayName("Excludes basic land names while retaining nonbasic land names")
        void excludesBasicLandNames() {
            Card basicLand = createCard("Plains", CardType.LAND);
            basicLand.setSupertypes(Set.of(CardSupertype.BASIC));
            Card nonbasicLand = createCard("Bojuka Bog", CardType.LAND);
            Card creature = createCreature("Bear");
            gd.playerHands.get(PLAYER1_ID).addAll(List.of(basicLand, nonbasicLand, creature));

            beginNameChoice(ChooseCardNameAtResolutionEffect.otherThanABasicLand());

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Bojuka Bog", "Bear");
            assertThat(msg.options()).doesNotContain("Plains");
            assertThat(msg.prompt()).isEqualTo("Choose a card name other than a basic land card name.");
        }
    }

    // ========================================================================
    // beginSphinxAmbassadorCardNameChoice
    // ========================================================================

    @Nested
    @DisplayName("beginSphinxAmbassadorCardNameChoice")
    class BeginSphinxAmbassadorCardNameChoice {

        @Test
        @DisplayName("Collects all card names for the naming player")
        void collectsAllNames() {
            Card card = createCreature("Sphinx");
            gd.playerHands.get(PLAYER2_ID).add(card);

            svc.beginSphinxAmbassadorCardNameChoice(gd, PLAYER2_ID, PLAYER1_ID);

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER2_ID);
            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.options()).contains("Sphinx");
            assertThat(msg.prompt()).isEqualTo("Choose a card name.");
        }

        @Test
        @DisplayName("Stores SphinxAmbassadorNameChoice context")
        void storesContext() {
            svc.beginSphinxAmbassadorCardNameChoice(gd, PLAYER2_ID, PLAYER1_ID);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context()).isInstanceOf(ChoiceContext.SphinxAmbassadorNameChoice.class);
            ChoiceContext.SphinxAmbassadorNameChoice ctx = (ChoiceContext.SphinxAmbassadorNameChoice) gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
            assertThat(ctx.namingPlayerId()).isEqualTo(PLAYER2_ID);
            assertThat(ctx.controllerId()).isEqualTo(PLAYER1_ID);
        }
    }

    @Nested
    @DisplayName("beginSameNameExileChoice")
    class BeginSameNameExileChoice {

        @Test
        @DisplayName("Begins a multi-zone exile choice")
        void setsInteractionState() {
            Card card = createCreature("Bear");
            gd.playerHands.get(PLAYER2_ID).add(card);

            svc.beginSameNameExileChoice(gd, PLAYER1_ID, List.of(card), Integer.MAX_VALUE, PLAYER2_ID, "Bear", null,
                    SearchedZones.NONE, true, false);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CardPick.class);
        }

        @Test
        @DisplayName("Sends correct message with card views")
        void sendsMessage() {
            Card card1 = createCreature("Bear");
            Card card2 = createCreature("Bear");
            gd.playerHands.get(PLAYER2_ID).add(card1);
            gd.playerGraveyards.get(PLAYER2_ID).add(card2);
            CardView view1 = mock(CardView.class);
            CardView view2 = mock(CardView.class);
            when(cardViewFactory.create(card1)).thenReturn(view1);
            when(cardViewFactory.create(card2)).thenReturn(view2);

            svc.beginSameNameExileChoice(gd, PLAYER1_ID, List.of(card1, card2), Integer.MAX_VALUE, PLAYER2_ID, "Bear",
                    null, SearchedZones.NONE, true, false);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.maxCount()).isEqualTo(2);
            assertThat(msg.cards()).containsExactly(view1, view2);
            assertThat(msg.prompt()).contains("Bear");
        }
    }

    // ========================================================================
    // beginImprintFromHandChoice
    // ========================================================================

    @Nested
    @DisplayName("beginImprintFromHandChoice")
    class BeginImprintFromHandChoice {

        @Test
        @DisplayName("Sets interaction state to IMPRINT_FROM_HAND_CHOICE")
        void setsInteractionState() {
            UUID sourcePermId = UUID.randomUUID();

            svc.beginImprintFromHandChoice(gd, PLAYER1_ID, List.of(0, 1), "Choose artifact", sourcePermId);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ImprintFromHandChoice.class);
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage without canDecline")
        void sendsMessage() {
            UUID sourcePermId = UUID.randomUUID();

            svc.beginImprintFromHandChoice(gd, PLAYER1_ID, List.of(0, 2), "Choose to imprint", sourcePermId);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIndices()).containsExactly(0, 2);
            assertThat(msg.prompt()).isEqualTo("Choose to imprint");
            assertThat(msg.declinable()).isFalse();
        }
    }

    // ========================================================================
    // beginExileFromHandChoice
    // ========================================================================

    @Nested
    @DisplayName("beginExileFromHandChoice")
    class BeginExileFromHandChoice {

        @Test
        @DisplayName("Sets interaction state to EXILE_FROM_HAND_CHOICE")
        void setsInteractionState() {
            gd.playerHands.get(PLAYER1_ID).addAll(List.of(createCreature("A"), createCreature("B")));
            UUID sourcePermId = UUID.randomUUID();

            svc.beginExileFromHandChoice(gd, PLAYER1_ID, sourcePermId, 1);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ExileFromHandChoice.class);
        }

        @Test
        @DisplayName("Generates valid indices for all cards in hand")
        void generatesValidIndicesForEntireHand() {
            gd.playerHands.get(PLAYER1_ID).addAll(List.of(createCreature("A"), createCreature("B"), createCreature("C")));
            UUID sourcePermId = UUID.randomUUID();

            svc.beginExileFromHandChoice(gd, PLAYER1_ID, sourcePermId, 1);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIndices()).containsExactly(0, 1, 2);
            assertThat(msg.prompt()).isEqualTo("Choose a card to exile.");
        }
    }

    // ========================================================================
    // beginDiscardChoice
    // ========================================================================

    @Nested
    @DisplayName("beginDiscardChoice")
    class BeginDiscardChoice {

        @Test
        @DisplayName("No-args version generates indices for entire hand")
        void noArgsGeneratesIndices() {
            gd.playerHands.get(PLAYER1_ID).addAll(List.of(createCreature("A"), createCreature("B")));

            svc.beginDiscardChoice(gd, PLAYER1_ID, 1);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIndices()).containsExactly(0, 1);
            assertThat(msg.prompt()).isEqualTo("Choose a card to discard.");
        }

        @Test
        @DisplayName("Parameterized version uses provided indices and prompt")
        void parameterizedVersionUsesProvidedArgs() {
            svc.beginDiscardChoice(gd, PLAYER1_ID, List.of(1, 3), "Discard a land", 1);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.cardIndices()).containsExactly(1, 3);
            assertThat(msg.prompt()).isEqualTo("Discard a land");
        }
    }

    // ========================================================================
    // processNextMayAbility
    // ========================================================================

    @Nested
    @DisplayName("processNextMayAbility")
    class ProcessNextMayAbility {

        @Test
        @DisplayName("Does nothing when pendingMayAbilities is empty")
        void doesNothingWhenEmpty() {
            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction()).isNull();
        }

        @Test
        @DisplayName("Clears pending abilities and does nothing when game is FINISHED")
        void clearsAndDoesNothingWhenFinished() {
            gd.status = GameStatus.FINISHED;
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("May draw a card")));

            svc.processNextMayAbility(gd);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.interaction.activeInteraction()).isNull();
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage for first pending ability without mana cost")
        void sendsMessageForAbilityWithoutManaCost() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("May draw a card")));

            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.prompt()).isEqualTo("May draw a card");
            assertThat(msg.canPay()).isTrue();
            assertThat(msg.manaCost()).isNull();
        }

        @Test
        @DisplayName("Reports canPay=true when player can afford mana cost")
        void reportsCanPayTrueWhenAffordable() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {1}{U}"), null, "{1}{U}"));
            // Give player enough mana
            gd.playerManaPools.get(PLAYER1_ID).add(ManaColor.BLUE, 1);
            gd.playerManaPools.get(PLAYER1_ID).add(ManaColor.WHITE, 1);

            svc.processNextMayAbility(gd);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.canPay()).isTrue();
            assertThat(msg.manaCost()).isEqualTo("{1}{U}");
        }

        @Test
        @DisplayName("A madness offer shows its cost with the cost increases a cast from exile pays")
        void madnessOfferShowsIncreasedCost() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID,
                    List.of(new com.github.laxika.magicalvibes.model.effect.MayCastForMadnessCostEffect()),
                    GameText.plain("Cast for its madness cost?"), null, "{0}"));
            org.mockito.Mockito.when(castingCostService.getCastCostModifier(gd, PLAYER1_ID, card, 0,
                    com.github.laxika.magicalvibes.model.Zone.EXILE)).thenReturn(1);

            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).manaCost())
                    .isEqualTo("{1}");
            assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{0}");
        }

        @Test
        @DisplayName("A madness offer can be paid with mana spendable only to cast spells")
        void madnessOfferPayableWithSpellOnlyMana() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID,
                    List.of(new com.github.laxika.magicalvibes.model.effect.MayCastForMadnessCostEffect()),
                    GameText.plain("Cast for its madness cost?"), null, "{1}"));
            new com.github.laxika.magicalvibes.model.effect.ManaRestriction.Spells()
                    .applyTo(gd.playerManaPools.get(PLAYER1_ID), ManaColor.RED, 1);

            svc.processNextMayAbility(gd);

            assertThat(projectedPrompt().canPay()).isTrue();
        }

        @Test
        @DisplayName("A resolution-time payment can't be paid with mana spendable only to cast spells")
        void resolutionPaymentNotPayableWithSpellOnlyMana() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {1}"),
                    null, "{1}"));
            new com.github.laxika.magicalvibes.model.effect.ManaRestriction.Spells()
                    .applyTo(gd.playerManaPools.get(PLAYER1_ID), ManaColor.RED, 1);

            svc.processNextMayAbility(gd);

            assertThat(projectedPrompt().canPay()).isFalse();
        }

        @Test
        @DisplayName("A miracle offer shows its cost less the cost reductions a cast from hand gets")
        void miracleOfferShowsReducedCost() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID,
                    List.of(new com.github.laxika.magicalvibes.model.effect.MayCastForMiracleCostEffect(
                            new com.github.laxika.magicalvibes.model.MiracleCost("{2}{U}"))),
                    GameText.plain("Cast for its miracle cost?"), null, "{2}{U}"));
            org.mockito.Mockito.when(castingCostService.getCastCostModifier(gd, PLAYER1_ID, card, 0,
                    com.github.laxika.magicalvibes.model.Zone.HAND)).thenReturn(-1);

            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).manaCost())
                    .isEqualTo("{1}{U}");
        }

        @Test
        @DisplayName("Another question's mana cost is shown as it is, without asking for cost changes")
        void otherQuestionShowsItsOwnCost() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {1}{U}"),
                    null, "{1}{U}"));

            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).manaCost())
                    .isEqualTo("{1}{U}");
            org.mockito.Mockito.verifyNoInteractions(castingCostService);
        }

        @Test
        @DisplayName("Reports canPay=false when player cannot afford mana cost")
        void reportsCanPayFalseWhenUnaffordable() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {3}{B}{B}"), null, "{3}{B}{B}"));
            // Player has no mana

            svc.processNextMayAbility(gd);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.canPay()).isFalse();
        }

        @Test
        @DisplayName("Reports canPay=true for X cost when player has any mana")
        void reportsCanPayForXCostWithMana() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {X}"), null, "{X}"));
            gd.playerManaPools.get(PLAYER1_ID).add(ManaColor.RED, 1);

            svc.processNextMayAbility(gd);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.canPay()).isTrue();
        }

        @Test
        @DisplayName("Reports canPay=false for X cost when player has no mana")
        void reportsCanPayFalseForXCostWithNoMana() {
            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("Pay {X}"), null, "{X}"));

            svc.processNextMayAbility(gd);

            InteractionPromptMessage msg = projectedPrompt();
            assertThat(msg.canPay()).isFalse();
        }

        @Test
        @DisplayName("Keeps the affected player as decision owner when mind-controlled")
        void keepsAffectedPlayerAsDecisionOwnerWhenMindControlled() {
            UUID controllerId = UUID.randomUUID();
            gd.playerIdToName.put(controllerId, "Controller");
            gd.controlPlayer("Test", null, controllerId, PLAYER1_ID,
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

            Card card = createCreature("Source");
            gd.pendingMayAbilities.add(new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("May do something")));

            svc.processNextMayAbility(gd);

            assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(PLAYER1_ID);
            assertThat(projectedPrompt()).isNotNull();
        }
    }
}
