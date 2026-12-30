package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cost.BeholdAndExileCostHandler;
import com.github.laxika.magicalvibes.service.cost.BeholdCostHandler;
import com.github.laxika.magicalvibes.service.cost.CollectEvidenceCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PutCounterOnControlledCreatureCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutCounterOnOpponentCreatureCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutCounterOnSourceCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveCounterFromControlledCreatureCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveCounterFromControlledPermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveCounterFromGrantingPermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveCounterFromSourceCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveOneOrMoreCountersFromControlledPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveOneOrMoreCountersFromSourceCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveTimeCounterFromPermanentOrSuspendedCardCostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveXCountersFromSourceCostHandler;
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
import com.github.laxika.magicalvibes.service.cost.ChooseCreatureOrRevealCreatureCardCostHandler;
import com.github.laxika.magicalvibes.service.cost.ChooseCreatureOrWarpedCardCostHandler;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.RevealCardFromHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeCreaturesWithTotalPowerCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeDistinctNamePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificePermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificePermanentsSequenceCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeSelfCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapMultiplePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapAnyNumberOfPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.WaterbendCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapCreaturesForManaCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapTwoCreaturesSharingTypeCostHandler;
import com.github.laxika.magicalvibes.service.cost.UntapMultiplePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CrewCostHandler;
import com.github.laxika.magicalvibes.service.cost.DelveCostHandler;
import com.github.laxika.magicalvibes.service.cost.SaddleCostHandler;
import com.github.laxika.magicalvibes.service.cost.TeamworkCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapEnchantedPermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.TapGrantingEquipmentCostHandler;
import com.github.laxika.magicalvibes.service.cost.PermanentTapPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PermanentMovePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.ReturnPermanentToHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExilePermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.ReturnSelfToHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileSelfCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutSelfOnBottomOfOwnersLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileSourceEquipmentCostHandler;
import com.github.laxika.magicalvibes.service.cost.UnattachEquipmentFromSourceCostHandler;
import com.github.laxika.magicalvibes.service.cost.UnattachSourceEquipmentCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutCardFromHandOnTopOfLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutCardsFromGraveyardOnBottomOfLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.PutOpponentOwnedExiledCardIntoGraveyardCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileTopCardOfLibraryCostHandler;
import com.github.laxika.magicalvibes.service.cost.ForageCostHandler;
import com.github.laxika.magicalvibes.service.cost.LandDropCostHandler;
import com.github.laxika.magicalvibes.service.cost.MillControllerCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExertSelfCostHandler;
import com.github.laxika.magicalvibes.service.cost.CraftMaterialCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileArtifactsWithTotalManaValueCostHandler;
import com.github.laxika.magicalvibes.service.cost.ExileInstantOrSorcerySpellCostHandler;
import com.github.laxika.magicalvibes.service.cost.PayMulticoloredSourceManaCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealChosenPlayerCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealSourceChosenSubtypeCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealTwoCardsSharingColorCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealXCardsFromHandCostHandler;
import com.github.laxika.magicalvibes.service.cost.PayEnergyCostHandler;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.service.cost.SacrificeSourceEquipmentCostHandler;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;

import java.util.List;

/**
 * A {@link CostHandlerRegistry} over every real cost handler, for service tests that build their services outside
 * Spring: the handlers pay through the zone services the test gives (usually mocks); the tap handlers judge through
 * the given queries but log nothing and untap with no untap support, and the move handlers move with the removal
 * service a test gives ({@link #registry(HandCardPaymentSupport, GraveyardCardPaymentSupport,
 * PredicateEvaluationService, GameQueryService, PermanentSacrificePaymentSupport, PermanentMovePaymentSupport)}), or
 * with none. The counter handlers judge through the given queries but have no counter action to pay with; the life,
 * mill, library-exile and land-drop handlers pay through the zone services and life support a test gives, or none.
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
        return registry(hand, graveyard, predicateEvaluationService, gameQueryService, sacrifice,
                new PermanentMovePaymentSupport(gameQueryService, predicateEvaluationService, null, null, null));
    }

    /**
     * The registry over every handler, built on {@code hand}, {@code graveyard}, {@code sacrifice} and {@code move}.
     */
    public static CostHandlerRegistry registry(HandCardPaymentSupport hand, GraveyardCardPaymentSupport graveyard,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice,
                                               PermanentMovePaymentSupport move) {
        return build(hand, graveyard, predicateEvaluationService, gameQueryService, sacrifice, move, null, null, null,
                null);
    }

    private static CostHandlerRegistry build(HandCardPaymentSupport hand, GraveyardCardPaymentSupport graveyard,
                                             PredicateEvaluationService predicateEvaluationService,
                                             GameQueryService gameQueryService,
                                             PermanentSacrificePaymentSupport sacrifice,
                                             PermanentMovePaymentSupport move, LifeSupport lifeSupport,
                                             GraveyardService graveyardService, ExileService exileService,
                                             GameLogService gameLogService) {
        PermanentTapPaymentSupport tap = new PermanentTapPaymentSupport(gameQueryService, predicateEvaluationService,
                null, null);
        CounterPaymentSupport counters = new CounterPaymentSupport(gameQueryService, null, null, null);
        SacrificePermanentCostHandler sacrificeHandler = new SacrificePermanentCostHandler(sacrifice, gameQueryService);
        ExileCardsFromGraveyardCostHandler graveyardExileHandler =
                new ExileCardsFromGraveyardCostHandler(graveyard, gameQueryService);
        AmountEvaluationService amounts = gameQueryService == null || predicateEvaluationService == null ? null
                : new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        return new CostHandlerRegistry(List.of(new DiscardCardTypeCostHandler(hand),
                new DiscardXCardsCostHandler(hand), new ExileCardFromHandCostHandler(hand),
                new PutCardFromHandOnTopOfLibraryCostHandler(hand), new DiscardLastDrawnCardCostHandler(hand),
                new DiscardRandomCardCostHandler(hand), new DiscardHandCostHandler(hand),
                graveyardExileHandler,
                new CollectEvidenceCostHandler(graveyard),
                new PutCardsFromGraveyardOnBottomOfLibraryCostHandler(graveyard),
                new ExileTopCardOfGraveyardCostHandler(graveyard, gameQueryService),
                new ExileSelfFromGraveyardCostHandler(graveyard),
                new PutOpponentOwnedExiledCardIntoGraveyardCostHandler(graveyard),
                new PutCardExiledWithSourceIntoGraveyardCostHandler(graveyard, predicateEvaluationService),
                sacrificeHandler,
                new SacrificeSelfCostHandler(sacrifice, gameQueryService),
                new SacrificeDistinctNamePermanentsCostHandler(sacrifice, gameQueryService),
                new SacrificePermanentsSequenceCostHandler(sacrifice, gameQueryService),
                new SacrificeCreaturesWithTotalPowerCostHandler(sacrifice, gameQueryService),
                new CasualtyCostHandler(sacrifice, gameQueryService),
                new TapMultiplePermanentsCostHandler(tap, gameQueryService),
                new TapAnyNumberOfPermanentsCostHandler(tap),
                new WaterbendCostHandler(tap),
                new TapCreaturesForManaCostHandler(tap, gameQueryService),
                new TapTwoCreaturesSharingTypeCostHandler(tap, gameQueryService),
                new UntapMultiplePermanentsCostHandler(gameQueryService, predicateEvaluationService, null, null),
                new CrewCostHandler(tap, gameQueryService),
                new SaddleCostHandler(tap, gameQueryService),
                new TeamworkCostHandler(tap, gameQueryService),
                new TapEnchantedPermanentCostHandler(tap, gameQueryService),
                new TapGrantingEquipmentCostHandler(tap, gameQueryService),
                new ReturnPermanentToHandCostHandler(move),
                new ExilePermanentCostHandler(move, gameQueryService),
                new ReturnSelfToHandCostHandler(move, gameQueryService),
                new ExileSelfCostHandler(move, gameQueryService),
                new PutSelfOnBottomOfOwnersLibraryCostHandler(move, gameQueryService),
                new ExileSourceEquipmentCostHandler(move, gameQueryService),
                new UnattachEquipmentFromSourceCostHandler(move, gameQueryService),
                new UnattachSourceEquipmentCostHandler(move, gameQueryService),
                new PutCounterOnControlledCreatureCostHandler(counters, gameQueryService, null),
                new PutCounterOnSourceCostHandler(counters, gameQueryService),
                new PutCounterOnOpponentCreatureCostHandler(counters, gameQueryService),
                new RemoveCounterFromControlledCreatureCostHandler(counters, gameQueryService),
                new RemoveCounterFromControlledPermanentCostHandler(counters, gameQueryService,
                        predicateEvaluationService),
                new RemoveOneOrMoreCountersFromControlledPermanentsCostHandler(counters, gameQueryService,
                        predicateEvaluationService),
                new RemoveCounterFromSourceCostHandler(counters),
                new RemoveCounterFromGrantingPermanentCostHandler(counters),
                new RemoveXCountersFromSourceCostHandler(counters),
                new RemoveOneOrMoreCountersFromSourceCostHandler(counters),
                new RemoveTimeCounterFromPermanentOrSuspendedCardCostHandler(counters, gameQueryService, null),
                new PayLifeCostHandler(lifeSupport, gameQueryService, amounts),
                new PayEnergyCostHandler(gameQueryService, amounts, gameLogService),
                new SacrificeSourceEquipmentCostHandler(sacrifice, gameQueryService),
                new ExertSelfCostHandler(gameQueryService, gameLogService),
                new ExileArtifactsWithTotalManaValueCostHandler(move, gameQueryService, predicateEvaluationService),
                new CraftMaterialCostHandler(gameQueryService, predicateEvaluationService, null, null,
                        graveyardService, exileService, gameLogService),
                new ExileInstantOrSorcerySpellCostHandler(gameLogService),
                new RevealHandCostHandler(null),
                new RevealCardFromHandCostHandler(hand, gameQueryService, null, gameLogService),
                new RevealXCardsFromHandCostHandler(predicateEvaluationService, null, gameLogService),
                new RevealTwoCardsSharingColorCostHandler(gameLogService),
                new RevealChosenPlayerCostHandler(gameQueryService, gameLogService),
                new RevealSourceChosenSubtypeCostHandler(gameQueryService, gameLogService),
                new PayMulticoloredSourceManaCostHandler(),
                new LandDropCostHandler(gameQueryService, gameLogService),
                new MillControllerCostHandler(graveyardService),
                new ExileTopCardOfLibraryCostHandler(exileService, gameLogService),
                new ForageCostHandler(sacrificeHandler, graveyardExileHandler),
                new BeholdCostHandler(move, hand, null, gameLogService), new BeholdAndExileCostHandler(move, hand),
                new ChooseCreatureOrRevealCreatureCardCostHandler(move, hand, gameQueryService, null,
                        gameLogService),
                new ChooseCreatureOrWarpedCardCostHandler(move, gameQueryService),
                new DelveCostHandler(graveyard)));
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

    /** The registry over every handler, each support built on the given zone services, paying life with {@code lifeSupport}. */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService, LifeSupport lifeSupport) {
        return registry(graveyardService, exileService, gameLogService, predicateEvaluationService, gameQueryService,
                new PermanentSacrificePaymentSupport(gameQueryService, predicateEvaluationService, null, null,
                        gameLogService),
                new PermanentMovePaymentSupport(gameQueryService, predicateEvaluationService, null, null, null),
                lifeSupport);
    }

    /** The registry over every handler, each support built on the given zone services, sacrificing with {@code sacrifice}. */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice) {
        return registry(graveyardService, exileService, gameLogService, predicateEvaluationService, gameQueryService,
                sacrifice, new PermanentMovePaymentSupport(gameQueryService, predicateEvaluationService, null, null, null));
    }

    /**
     * The registry over every handler, each support built on the given zone services, sacrificing with
     * {@code sacrifice} and moving with {@code move}.
     */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice,
                                               PermanentMovePaymentSupport move) {
        return registry(graveyardService, exileService, gameLogService, predicateEvaluationService, gameQueryService,
                sacrifice, move, null);
    }

    /**
     * The registry over every handler, each support built on the given zone services, sacrificing with
     * {@code sacrifice}, moving with {@code move} and paying life with {@code lifeSupport}.
     */
    public static CostHandlerRegistry registry(GraveyardService graveyardService, ExileService exileService,
                                               GameLogService gameLogService,
                                               PredicateEvaluationService predicateEvaluationService,
                                               GameQueryService gameQueryService,
                                               PermanentSacrificePaymentSupport sacrifice,
                                               PermanentMovePaymentSupport move, LifeSupport lifeSupport) {
        return build(new HandCardPaymentSupport(graveyardService, exileService, gameLogService,
                        predicateEvaluationService, gameQueryService, null),
                new GraveyardCardPaymentSupport(graveyardService, exileService, gameLogService,
                        predicateEvaluationService),
                predicateEvaluationService, gameQueryService, sacrifice, move, lifeSupport, graveyardService,
                exileService, gameLogService);
    }
}
