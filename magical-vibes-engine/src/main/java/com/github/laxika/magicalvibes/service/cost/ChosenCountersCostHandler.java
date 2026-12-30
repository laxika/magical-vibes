package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A cost that removes counters from permanents the payer controls and chooses: from among them, one permanent named
 * for each counter (a permanent named twice gives two), or, {@link #fromOnePermanent}, all of them from the one
 * permanent chosen. The payer may choose the kind of each counter ({@link CostObjects#counterKinds}); a kind left
 * unchosen is a -1/-1 counter, then a +1/+1 counter, then any other the cost allows. Every counter of the payment comes
 * off together through {@link CounterPaymentSupport#remove}. The payment of an X cost gives the
 * number of counters removed as the X.
 *
 * @param <C> the cost record
 */
public abstract class ChosenCountersCostHandler<C extends CostEffect> implements ChosenPermanentsCostHandler<C> {

    protected final CounterPaymentSupport support;
    protected final GameQueryService gameQueryService;

    protected ChosenCountersCostHandler(CounterPaymentSupport support, GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    /** How many counters the cost removes with the X {@code xValue}. */
    protected abstract int counters(C cost, int xValue);

    /** Which kinds of counter the cost may remove. */
    protected abstract Predicate<CounterType> allows(C cost);

    /** Whether {@code permanent}, one the payer controls, may pay the cost, its counters aside. */
    protected abstract boolean eligible(CostContext context, C cost, Permanent permanent);

    /** Whether every counter comes from the one permanent chosen. */
    protected boolean fromOnePermanent(C cost) {
        return false;
    }

    /** Whether the cost may remove no counter at all (an X of 0). */
    protected boolean allowsZero(C cost) {
        return false;
    }

    /** The one kind of counter the cost removes, for its messages, or {@code null} when it may remove several. */
    protected abstract CounterType namedKind(C cost);

    protected String counterNoun(C cost) {
        String label = namedKind(cost) == null ? "" : CounterPaymentSupport.label(namedKind(cost));
        return (label.isEmpty() ? "" : label + " ") + "counter";
    }

    /** How many counters each pick removes: all of them from the one permanent, else one. */
    public int kindsPerPick(C cost, int xValue) {
        return fromOnePermanent(cost) ? counters(cost, xValue) : 1;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.KEEPS;
    }

    @Override
    public int count(CostContext context, C cost, int xValue) {
        int counters = counters(cost, xValue);
        return fromOnePermanent(cost) ? (counters > 0 ? 1 : 0) : counters;
    }

    private int available(CostContext context, C cost, Permanent permanent, List<UUID> chosenSoFar) {
        int removable = support.removableCount(context.gameData(), permanent, allows(cost));
        return fromOnePermanent(cost) ? removable : removable - Collections.frequency(chosenSoFar, permanent.getId());
    }

    private int perPick(C cost, int xValue) {
        return fromOnePermanent(cost) ? Math.max(1, counters(cost, xValue)) : 1;
    }

    private List<Permanent> controlled(CostContext context, C cost) {
        GameData gameData = context.gameData();
        return gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                .filter(permanent -> eligible(context, cost, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        return CostObjects.permanents(controlled(context, cost).stream()
                .filter(permanent -> available(context, cost, permanent, List.of()) >= perPick(cost, xValue))
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public List<UUID> choosableNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar) {
        return controlled(context, cost).stream()
                .filter(permanent -> !fromOnePermanent(cost) || !chosenSoFar.contains(permanent.getId()))
                .filter(permanent -> available(context, cost, permanent, chosenSoFar) >= perPick(cost, xValue))
                .map(Permanent::getId)
                .toList();
    }

    /** How many counters the cost could still take from each permanent that has any left after {@code chosenSoFar}. */
    public Map<UUID, Integer> countersLeft(CostContext context, C cost, List<UUID> chosenSoFar) {
        Map<UUID, Integer> left = new LinkedHashMap<>();
        for (Permanent permanent : controlled(context, cost)) {
            int available = available(context, cost, permanent, chosenSoFar);
            if (available > 0) {
                left.put(permanent.getId(), available);
            }
        }
        return left;
    }

    private int total(CostContext context, C cost, List<UUID> chosenSoFar) {
        return countersLeft(context, cost, chosenSoFar).values().stream().mapToInt(Integer::intValue).sum();
    }

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        int counters = counters(cost, xValue);
        if (counters <= 0) {
            return counters == 0 && allowsZero(cost);
        }
        return fromOnePermanent(cost) ? !candidates(context, cost, xValue).permanentIds().isEmpty()
                : total(context, cost, List.of()) >= counters;
    }

    /** A cost that must remove at least one counter can't be paid with an X of 0. */
    @Override
    public boolean canPayWithSomeX(CostContext context, C cost) {
        return canPay(context, cost, allowsZero(cost) ? 0 : 1);
    }

    @Override
    public boolean canFinish(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return fromOnePermanent(cost) ? !choosableNext(context, cost, xValue, chosenSoFar).isEmpty()
                : total(context, cost, chosenSoFar) >= remaining;
    }

    /**
     * Whether nothing is left to choose: a single permanent offered pays the rest (with one kind of counter, or with
     * exactly as many counters as are left to remove), or every counter left on the permanents offered is needed.
     */
    @Override
    public boolean forced(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        List<UUID> next = choosableNext(context, cost, xValue, chosenSoFar);
        if (next.isEmpty()) {
            return true;
        }
        if (next.size() == 1) {
            Permanent only = gameQueryService.findPermanentById(context.gameData(), next.getFirst());
            int available = available(context, cost, only, chosenSoFar);
            int needed = fromOnePermanent(cost) ? counters(cost, xValue) : remaining;
            return available >= needed && (available == needed
                    || kindsLeft(context, cost, only, chosenSoFar, List.of()).size() == 1);
        }
        return !fromOnePermanent(cost) && total(context, cost, chosenSoFar) == remaining;
    }

    @Override
    public List<UUID> forcedPicks(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        List<UUID> next = choosableNext(context, cost, xValue, chosenSoFar);
        if (fromOnePermanent(cost)) {
            return next;
        }
        List<UUID> picks = new ArrayList<>();
        for (UUID id : next) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), id);
            int take = Math.min(available(context, cost, permanent, chosenSoFar), remaining - picks.size());
            for (int i = 0; i < take; i++) {
                picks.add(id);
            }
        }
        return picks;
    }

    /**
     * The kinds of counter still on {@code permanent} for the cost to remove, once the {@code kindsSoFar} chosen for
     * the earlier picks {@code chosenSoFar} of it are taken, in a fixed order. More than one means the payer chooses.
     */
    public List<CounterType> kindsLeft(CostContext context, C cost, Permanent permanent, List<UUID> chosenSoFar,
                                       List<CounterType> kindsSoFar) {
        List<CounterType> taken = new ArrayList<>();
        for (int i = 0; i < chosenSoFar.size() && i < kindsSoFar.size(); i++) {
            if (chosenSoFar.get(i).equals(permanent.getId()) && kindsSoFar.get(i) != null) {
                taken.add(kindsSoFar.get(i));
            }
        }
        return support.removableKinds(context.gameData(), permanent, allows(cost)).stream()
                .filter(kind -> gameQueryService.counterReplacements()
                        .removableCounterCount(context.gameData(), permanent, kind)
                        > Collections.frequency(taken, kind))
                .toList();
    }

    /**
     * Whether choosing {@code permanent} next leaves its payer a choice of the kinds of counter removed: it has several
     * kinds left and more counters than the pick removes.
     */
    public boolean needsKindChoice(CostContext context, C cost, int xValue, List<UUID> chosenSoFar,
                                   List<CounterType> kindsSoFar, Permanent permanent) {
        return kindsLeft(context, cost, permanent, chosenSoFar, kindsSoFar).size() > 1
                && available(context, cost, permanent, chosenSoFar) > kindsPerPick(cost, xValue);
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, Permanent chosen) {
        GameData gameData = context.gameData();
        if (!gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).contains(chosen)) {
            return Optional.of(GameText.plain("Must choose a permanent you control"));
        }
        if (!eligible(context, cost, chosen)) {
            return Optional.of(GameText.plain("That permanent can't pay this cost"));
        }
        if (gameQueryService.cantBeChosen(gameData, chosen)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, chosen), " can't be chosen"));
        }
        if (fromOnePermanent(cost) && chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Permanent was already chosen for this cost"));
        }
        if (available(context, cost, chosen, chosenSoFar) < perPick(cost, xValue)) {
            return Optional.of(GameText.builder().text("Not enough " + counterNoun(cost) + "s on ")
                    .ref(FaceDownVisibility.ref(gameData, chosen)).build());
        }
        return Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        int counters = counters(cost, xValue);
        if (counters <= 0) {
            if (counters < 0 || !allowsZero(cost) || !objects.permanentIds().isEmpty()) {
                return Optional.of(GameText.plain("Must remove at least one " + counterNoun(cost)));
            }
            return Optional.empty();
        }
        int expected = fromOnePermanent(cost) ? 1 : counters;
        if (objects.permanentIds().size() != expected) {
            return Optional.of(GameText.plain("Must remove " + counters + " " + counterNoun(cost)
                    + (counters == 1 ? "" : "s") + PermanentTapPaymentSupport.forWhat(context)));
        }
        List<UUID> chosenSoFar = new ArrayList<>();
        for (UUID id : objects.permanentIds()) {
            Permanent permanent = id == null ? null : gameQueryService.findPermanentById(context.gameData(), id);
            if (permanent == null) {
                return Optional.of(GameText.plain("Chosen permanent not found on battlefield"));
            }
            Optional<GameText> refusal = checkNext(context, cost, xValue, chosenSoFar, permanent);
            if (refusal.isPresent()) {
                return refusal;
            }
            chosenSoFar.add(id);
        }
        for (CounterType kind : objects.counterKinds()) {
            if (kind != null && !allows(cost).test(kind)) {
                return Optional.of(GameText.plain("This cost can't remove " + CounterPaymentSupport.label(kind)
                        + " counters"));
            }
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        int counters = counters(cost, xValue);
        List<UUID> ids = objects.permanentIds();
        List<CounterType> kinds = objects.counterKinds();
        int removed = 0;
        if (!fromOnePermanent(cost)) {
            removed = support.removeNamed(context, ids, kinds, allows(cost));
        } else if (counters > 0 && !ids.isEmpty()) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), ids.getFirst());
            List<CounterType> chosen = kinds.size() == counters && !kinds.contains(null) ? kinds
                    : support.defaultKinds(context.gameData(), permanent, allows(cost), counters, List.of());
            support.remove(context, List.of(new CounterPaymentSupport.Removal(permanent, chosen)));
            removed = counters;
        }
        return new PaidCost(List.of(), ids.stream().filter(Objects::nonNull).distinct().toList(),
                cost.paidWith().includesX() ? removed : null);
    }

    @Override
    public String cannotPayMessage(CostContext context, C cost, int xValue) {
        int counters = counters(cost, xValue);
        if (counters <= 0) {
            return "Must remove at least one " + counterNoun(cost);
        }
        if (fromOnePermanent(cost)) {
            return "No permanent you control has " + counters + " " + counterNoun(cost) + (counters == 1 ? "" : "s");
        }
        int total = total(context, cost, List.of());
        return total == 0 ? "No permanent you control has a counter to remove"
                : "Not enough " + counterNoun(cost) + "s to remove (need " + counters + ", have " + total + ")";
    }

    @Override
    public String prompt(C cost, List<UUID> chosenSoFar, int remaining) {
        if (fromOnePermanent(cost)) {
            return "Choose a permanent to remove the " + counterNoun(cost) + "s from.";
        }
        return "Choose a permanent to remove " + CounterPaymentSupport.counterWords(1, namedKind(cost)) + " from ("
                + remaining + " remaining).";
    }
}
