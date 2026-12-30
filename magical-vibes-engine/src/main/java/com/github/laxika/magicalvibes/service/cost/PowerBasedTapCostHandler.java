package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PowerBasedTapCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays a {@link PowerBasedTapCost}: tap any number of the payer's other untapped creatures whose total power is the
 * cost's or more, as one batch of taps. A choice counts the power down, each creature chosen paying its power, which
 * can be negative and lower the total (CR 107.1b); the most the creatures can pay is the sum of the positive powers.
 * Each cost names how a creature's power counts for it and what tapping it for the cost does beyond tapping it.
 *
 * @param <C> the cost
 */
public abstract class PowerBasedTapCostHandler<C extends PowerBasedTapCost> implements ChosenPermanentsCostHandler<C> {

    protected final PermanentTapPaymentSupport support;
    protected final GameQueryService gameQueryService;

    protected PowerBasedTapCostHandler(PermanentTapPaymentSupport support, GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    /** How much power {@code creature} gives the cost. */
    protected abstract int power(CostContext context, C cost, Permanent creature);

    /** Whether {@code creature}, an untapped creature of the payer's, may be tapped for the cost at all. */
    protected boolean mayTap(CostContext context, C cost, Permanent creature) {
        return true;
    }

    /** What tapping each creature does for {@code cost} beyond tapping it, and how its log line ends. */
    protected abstract PermanentTapPaymentSupport.TapStep step(CostContext context, C cost);

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.TAPS;
    }

    @Override
    public boolean mayTakeMore(C cost) {
        return true;
    }

    @Override
    public int count(CostContext context, C cost, int xValue) {
        return cost.requiredPower();
    }

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        return available(context, cost, List.of()) >= cost.requiredPower();
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        GameData gameData = context.gameData();
        return CostObjects.permanents(support.candidateIds(context,
                creature -> gameQueryService.isCreature(gameData, creature) && mayTap(context, cost, creature),
                true));
    }

    /**
     * The creatures not chosen yet, without those whose negative power (CR 107.1b) would take the total further down
     * than the others can bring it back up to the cost's.
     */
    @Override
    public List<UUID> choosableNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar) {
        int chosenPower = support.permanents(context.gameData(), chosenSoFar).stream()
                .mapToInt(creature -> power(context, cost, creature))
                .sum();
        int reachable = chosenPower + available(context, cost, chosenSoFar);
        return unchosen(context, cost, chosenSoFar).stream()
                .filter(creature -> reachable + Math.min(0, power(context, cost, creature)) >= cost.requiredPower())
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public int weight(CostContext context, C cost, Permanent chosen) {
        return power(context, cost, chosen);
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Creature was already chosen for this cost"));
        }
        return checkCreature(context, cost, chosen.getId());
    }

    private Optional<GameText> checkCreature(CostContext context, C cost, UUID id) {
        GameData gameData = context.gameData();
        Optional<GameText> refusal =
                support.checkOne(context, id, permanent -> gameQueryService.isCreature(gameData, permanent), true,
                "Permanent is not a creature");
        if (refusal.isPresent()) {
            return refusal;
        }
        if (!mayTap(context, cost, gameQueryService.findPermanentById(gameData, id))) {
            return Optional.of(GameText.plain("Creature can't " + cost.paymentNoun() + " Vehicles"));
        }
        return Optional.empty();
    }

    /** Checks that {@code objects} name distinct creatures that may pay, with total power the cost's or more. */
    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.stream().distinct().count() != ids.size()) {
            return Optional.of(GameText.plain("Duplicate creatures chosen to " + cost.paymentNoun()
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        int total = 0;
        for (UUID id : ids) {
            Optional<GameText> refusal = checkCreature(context, cost, id);
            if (refusal.isPresent()) {
                return refusal;
            }
            total += power(context, cost, gameQueryService.findPermanentById(context.gameData(), id));
        }
        if (total < cost.requiredPower()) {
            return Optional.of(GameText.plain("The creatures tapped to " + cost.paymentNoun()
                    + " must have total power at least " + cost.requiredPower()
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        return support.tap(context, support.permanents(context.gameData(), objects.permanentIds()),
                step(context, cost));
    }

    /** Whether no choice is left: every creature offered must be tapped to reach the power still needed. */
    @Override
    public boolean forced(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        List<Permanent> offered = offered(context, cost, chosenSoFar);
        if (offered.size() <= 1) {
            return true;
        }
        int minimum = offered.stream().mapToInt(creature -> Math.max(0, power(context, cost, creature)))
                .min().orElse(0);
        return available(context, cost, chosenSoFar) - minimum < remaining;
    }

    @Override
    public boolean canFinish(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return available(context, cost, chosenSoFar) >= remaining;
    }

    @Override
    public String cannotPayMessage(CostContext context, C cost, int xValue) {
        return "Not enough creature power to " + cost.paymentNoun() + " (need " + cost.requiredPower() + ", have "
                + available(context, cost, List.of()) + ")";
    }

    @Override
    public String prompt(C cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose a creature to tap for " + cost.paymentNoun() + " (power " + remaining + " more needed).";
    }

    /** Ends a line "[payer] taps [creature]" with its power and the cost's name. */
    protected GameLog.Builder poweredLine(CostContext context, C cost, Permanent tapped, GameLog.Builder line) {
        return line.text(" (power " + power(context, cost, tapped) + ") to " + cost.paymentNoun() + ".");
    }

    /** The source permanent of an activation's cost, or {@code null}. */
    protected Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }

    private List<Permanent> offered(CostContext context, C cost, List<UUID> chosenSoFar) {
        return support.permanents(context.gameData(), choosableNext(context, cost, 0, chosenSoFar));
    }

    /** Every creature that may be tapped for the cost and isn't chosen yet, whatever its power. */
    private List<Permanent> unchosen(CostContext context, C cost, List<UUID> chosenSoFar) {
        return support.permanents(context.gameData(), candidates(context, cost, 0).permanentIds().stream()
                .filter(id -> !chosenSoFar.contains(id))
                .toList());
    }

    /** The most power the creatures not chosen yet can pay. */
    private int available(CostContext context, C cost, List<UUID> chosenSoFar) {
        return unchosen(context, cost, chosenSoFar).stream()
                .mapToInt(creature -> Math.max(0, power(context, cost, creature)))
                .sum();
    }
}
