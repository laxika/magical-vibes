package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.effect.EffectHandler;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
abstract class AbstractPlayerInteractionHandlerTest {

    @Mock protected DrawService drawService;
    @Mock protected GraveyardService graveyardService;
    @Mock protected GameQueryService gameQueryService;
    @Mock protected PredicateEvaluationService predicateEvaluationService;
    @Mock protected GameLogService gameLogService;
    @Mock protected PlayerInputService playerInputService;
    @Mock protected SessionManager sessionManager;
    @Mock protected CardViewFactory cardViewFactory;
    @Mock protected CardRevealService cardRevealService;
    @Mock protected PermanentRemovalService permanentRemovalService;
    @Mock protected BattlefieldEntryService battlefieldEntryService;
    @Mock protected CoinFlipService coinFlipService;
    @Mock protected PermanentCounterSupport permanentCounterSupport;
    @Mock protected InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock protected LifeSupport lifeSupport;
    @Mock protected StepDepartureSupport stepDepartureSupport;
    @Mock protected ConditionEvaluationService conditionEvaluationService;
    @Mock protected PotentialManaService potentialManaService;
    @Mock protected ValidTargetService validTargetService;
    @Mock protected SacrificePermanentsEffectHandler sacrificePermanentsEffectHandler;

    protected EffectHandlerRegistry registry;
    protected PlayerInteractionSupport support;
    protected GameData gd;
    protected UUID player1Id;
    protected UUID player2Id;

    @BeforeEach
    void setUpPlayerInteractionHandlerBase() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        var game = EffectHandlerTestFixtures.newTwoPlayerGameDataFull();
        player1Id = game.player1Id();
        player2Id = game.player2Id();
        gd = game.gameData();
        lenient().when(gameQueryService.opponentLifeLossMultiplier(eq(gd), any(UUID.class))).thenReturn(1);

        support = new PlayerInteractionSupport(drawService, graveyardService, battlefieldEntryService,
                gameQueryService, predicateEvaluationService,
                gameLogService, playerInputService, cardRevealService, interactionHandlerRegistry);
        registry = new EffectHandlerRegistry();
        String handlerName = getClass().getSimpleName().replace("Test", "");
        NormalEffectHandlerBean handler = PlayerInteractionHandlerTestSupport.createHandler(
                handlerName, support, registry, gameLogService, cardRevealService, drawService, sessionManager, cardViewFactory,
                gameQueryService, predicateEvaluationService, playerInputService, battlefieldEntryService,
                permanentRemovalService, graveyardService, interactionHandlerRegistry, coinFlipService,
                permanentCounterSupport, lifeSupport, Map.of(
                        StepDepartureSupport.class, stepDepartureSupport,
                        ConditionEvaluationService.class, conditionEvaluationService,
                        PotentialManaService.class, potentialManaService,
                        ValidTargetService.class, validTargetService,
                        SacrificePermanentsEffectHandler.class, sacrificePermanentsEffectHandler));
        PlayerInteractionHandlerTestSupport.registerHandler(registry, handler);
        setUpHandler();
    }

    protected void setUpHandler() {
    }

    protected void resolveEffect(GameData gameData, StackEntry entry, CardEffect effect) {
        EffectHandler handler = registry.getHandler(effect);
        handler.resolve(gameData, entry, effect);
    }

    protected Card createCard(String name) {
        return EffectHandlerTestFixtures.createCard(name);
    }

    protected StackEntry createEntry(Card card, UUID controllerId, List<CardEffect> effects) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(), effects);
    }

    protected StackEntry createEntryWithTarget(Card card, UUID controllerId, List<CardEffect> effects, UUID targetId) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(),
                effects, 0, targetId, null);
    }

    protected StackEntry createEntryWithXValue(Card card, UUID controllerId, List<CardEffect> effects, int xValue) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(), effects, xValue);
    }

    protected StackEntry createEntryWithXValueAndTarget(Card card, UUID controllerId, List<CardEffect> effects, int xValue, UUID targetId) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(),
                effects, xValue, targetId, null);
    }

    protected StackEntry createTriggeredEntry(Card card, UUID controllerId, List<CardEffect> effects, UUID sourcePermanentId) {
        return TestStackDoor.triggered(card, controllerId, card.getName(), effects, null, sourcePermanentId);
    }

    protected StackEntry createTriggeredEntryWithTarget(Card card, UUID controllerId, List<CardEffect> effects, UUID targetId, UUID sourcePermanentId) {
        return TestStackDoor.triggered(card, controllerId, card.getName(),
                effects, 0, targetId, sourcePermanentId, null, null, null, null);
    }
}
