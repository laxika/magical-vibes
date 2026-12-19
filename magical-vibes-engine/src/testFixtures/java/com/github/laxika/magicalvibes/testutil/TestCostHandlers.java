package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cost.CollectEvidenceCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.DiscardCardTypeCostHandler;
import com.github.laxika.magicalvibes.service.cost.DiscardHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.DiscardLastDrawnCardCostHandler;
import com.github.laxika.magicalvibes.service.cost.DiscardRandomCardCostHandler;
import com.github.laxika.magicalvibes.service.cost.DiscardXCardsCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileCardFromHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileCardsFromGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileSelfFromGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileTopCardOfGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.cost.GraveyardCardPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.HandCardPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PutCardExiledWithSourceIntoGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.cost.CasualtyCostHandler;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.SacrificeCreaturesWithTotalPowerCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeDistinctNamePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificePermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificePermanentsSequenceCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeSelfCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapMultiplePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapAnyNumberOfPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapCreaturesForManaCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapTwoCreaturesSharingTypeCostHandler;
import com.github.laxika.magicalvibes.service.cost.UntapMultiplePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CrewCostHandler;
import com.github.laxika.magicalvibes.service.cost.SaddleCostHandler;
import com.github.laxika.magicalvibes.service.cost.TeamworkCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapEnchantedPermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapGrantingEquipmentCostHandler;
import com.github.laxika.magicalvibes.service.cost.PermanentTapPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PutCardFromHandOnTopOfLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutCardsFromGraveyardOnBottomOfLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutOpponentOwnedExiledCardIntoGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;

import java.util.List;

/**
 * A {@link CostHandlerRegistry} over every real cost handler, for service tests that build their services outside
 * Spring: the handlers pay through the zone services the test gives (usually mocks); the tap handlers judge through
 * the given queries but log nothing and untap with no untap support.
 */
public final class TestCostHandlers {

    private TestCostHandlers() {
    }

    /**
     * The registry over every handler, built on {@code hand} and {@code graveyard}; the sacrifice handlers judge
     * candidates through the given queries but have no departure service to sacrifice with.
     */
    public static CostHandlerRegistry registry(HandCardPaymentSupport hand, GraveyardCardPaymentSupport graveyard,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService) {
        return registry(hand, graveyard, predicateEvaluationService, gameQueryService,
                new PermanentSacrificePaymentSupport(gameQueryService, predicateEvaluationService, null, null, null));
    }

    /** The registry over every handler, built on {@code hand}, {@code graveyard} and {@code sacrifice}. */
    public static CostHandlerRegistry registry(HandCardPaymentSupport hand, GraveyardCardPaymentSupport graveyard,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice) {
        PermanentTapPaymentSupport tap = new PermanentTapPaymentSupport(gameQueryService, predicateEvaluationService,
                null, null);
        return new CostHandlerRegistry(List.of(new DiscardCardTypeCostHandler(hand),
                new DiscardXCardsCostHandler(hand), new ExileCardFromHandCostHandler(hand),
                new PutCardFromHandOnTopOfLibraryCostHandler(hand), new DiscardLastDrawnCardCostHandler(hand),
                new DiscardRandomCardCostHandler(hand), new DiscardHandCostHandler(hand),
                new ExileCardsFromGraveyardCostHandler(graveyard, gameQueryService),
                new CollectEvidenceCostHandler(graveyard),
                new PutCardsFromGraveyardOnBottomOfLibraryCostHandler(graveyard),
                new ExileTopCardOfGraveyardCostHandler(graveyard),
                new ExileSelfFromGraveyardCostHandler(graveyard),
                new PutOpponentOwnedExiledCardIntoGraveyardCostHandler(graveyard),
                new PutCardExiledWithSourceIntoGraveyardCostHandler(graveyard, predicateEvaluationService),
                new SacrificePermanentCostHandler(sacrifice, gameQueryService),
                new SacrificeSelfCostHandler(sacrifice, gameQueryService),
                new SacrificeDistinctNamePermanentsCostHandler(sacrifice, gameQueryService),
                new SacrificePermanentsSequenceCostHandler(sacrifice, gameQueryService),
                new SacrificeCreaturesWithTotalPowerCostHandler(sacrifice, gameQueryService),
                new CasualtyCostHandler(sacrifice, gameQueryService),
                new TapMultiplePermanentsCostHandler(tap, gameQueryService),
                new TapAnyNumberOfPermanentsCostHandler(tap),
                new TapCreaturesForManaCostHandler(tap, gameQueryService),
                new TapTwoCreaturesSharingTypeCostHandler(tap, gameQueryService),
                new UntapMultiplePermanentsCostHandler(gameQueryService, predicateEvaluationService, null, null),
                new CrewCostHandler(tap, gameQueryService),
                new SaddleCostHandler(tap, gameQueryService),
                new TeamworkCostHandler(tap, gameQueryService),
                new TapEnchantedPermanentCostHandler(tap, gameQueryService),
                new TapGrantingEquipmentCostHandler(tap, gameQueryService)));
    }

    /** The registry over every handler, each support built on the given zone services. */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService) {
        return registry(graveyardService, exileService, gameLogService, predicateEvaluationService, gameQueryService,
                new PermanentSacrificePaymentSupport(gameQueryService, predicateEvaluationService, null, null,
                        gameLogService));
    }

    /** The registry over every handler, each support built on the given zone services, sacrificing with {@code sacrifice}. */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice) {
        return registry(new HandCardPaymentSupport(graveyardService, exileService, gameLogService,
                        predicateEvaluationService, gameQueryService, null),
                new GraveyardCardPaymentSupport(graveyardService, exileService, gameLogService,
                        predicateEvaluationService),
                predicateEvaluationService, gameQueryService, sacrifice);
    }
}
