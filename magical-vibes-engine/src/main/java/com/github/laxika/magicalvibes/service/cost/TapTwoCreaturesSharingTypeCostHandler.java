package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapTwoCreaturesSharingTypeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link TapTwoCreaturesSharingTypeCost}: tap two of the payer's untapped creatures that share a creature type
 * with each other (Weight of Conscience; a changeling shares every one, CR 702.73a), as one batch of taps. Chosen one
 * at a time, the first must have a partner among the others, the second must share a type with the first.
 */
@Component
public class TapTwoCreaturesSharingTypeCostHandler
        implements ChosenPermanentsCostHandler<TapTwoCreaturesSharingTypeCost> {

    private final PermanentTapPaymentSupport support;
    private final GameQueryService gameQueryService;

    public TapTwoCreaturesSharingTypeCostHandler(PermanentTapPaymentSupport support,
                                                 @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<TapTwoCreaturesSharingTypeCost> costType() {
        return TapTwoCreaturesSharingTypeCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.TAPS;
    }

    @Override
    public int count(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue) {
        return 2;
    }

    private List<Permanent> creatures(CostContext context) {
        return support.candidates(context, permanent -> gameQueryService.isCreature(context.gameData(), permanent),
                false);
    }

    @Override
    public boolean canPay(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue) {
        return candidates(context, cost, xValue).permanentIds().size() >= 2;
    }

    /** The creatures that share a creature type with another of the payer's untapped creatures. */
    @Override
    public CostObjects candidates(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue) {
        GameData gameData = context.gameData();
        List<Permanent> creatures = creatures(context);
        return CostObjects.permanents(creatures.stream()
                .filter(creature -> creatures.stream().anyMatch(other -> other != creature
                        && gameQueryService.shareCreatureType(gameData, creature, other)))
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public List<UUID> choosableNext(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue,
                                    List<UUID> chosenSoFar) {
        if (chosenSoFar.isEmpty()) {
            return candidates(context, cost, xValue).permanentIds();
        }
        GameData gameData = context.gameData();
        Permanent first = gameQueryService.findPermanentById(gameData, chosenSoFar.getFirst());
        if (first == null) {
            return List.of();
        }
        return creatures(context).stream()
                .filter(creature -> !chosenSoFar.contains(creature.getId()))
                .filter(creature -> gameQueryService.shareCreatureType(gameData, first, creature))
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue,
                                        List<UUID> chosenSoFar, Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Creature was already chosen for this cost"));
        }
        Optional<GameText> refusal = support.checkOne(context, chosen.getId(),
                permanent -> gameQueryService.isCreature(context.gameData(), permanent), false,
                "Must tap a creature");
        if (refusal.isPresent()) {
            return refusal;
        }
        if (!choosableNext(context, cost, xValue, chosenSoFar).contains(chosen.getId())) {
            return Optional.of(GameText.plain("The two creatures must share a creature type"));
        }
        return Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.size() != 2) {
            return Optional.of(GameText.plain("Must tap two creatures that share a creature type"));
        }
        Optional<GameText> refusal = support.checkOne(context, ids.getFirst(), permanent -> true, false, "");
        if (refusal.isPresent()) {
            return refusal;
        }
        Permanent first = gameQueryService.findPermanentById(context.gameData(), ids.getFirst());
        refusal = checkNext(context, cost, xValue, List.of(), first);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = support.checkOne(context, ids.getLast(), permanent -> true, false, "");
        if (refusal.isPresent()) {
            return refusal;
        }
        Permanent second = gameQueryService.findPermanentById(context.gameData(), ids.getLast());
        return checkNext(context, cost, xValue, List.of(first.getId()), second);
    }

    @Override
    public PaidCost pay(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue, CostObjects objects) {
        return support.tap(context, support.permanents(context.gameData(), objects.permanentIds()),
                PermanentTapPaymentSupport.TapStep.PLAIN);
    }

    @Override
    public String cannotPayMessage(CostContext context, TapTwoCreaturesSharingTypeCost cost, int xValue) {
        return "Need two untapped creatures you control that share a creature type";
    }

    @Override
    public String prompt(TapTwoCreaturesSharingTypeCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose an untapped creature to tap that shares a creature type (" + remaining + " remaining).";
    }
}
