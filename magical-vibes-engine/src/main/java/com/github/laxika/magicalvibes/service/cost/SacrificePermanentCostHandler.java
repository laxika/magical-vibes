package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pays {@link SacrificePermanentCost} in every form: exactly N chosen permanents, any number of them up to a maximum,
 * an announced X of them, all matching ones, or half of them rounded up. The chosen permanents are sacrificed together
 * ({@link PermanentSacrificePaymentSupport#sacrifice}); a spell's single sacrifice may be optional.
 *
 * <p>The cost may give an X ({@link #xValueOf}): the one sacrificed permanent's mana value, power, toughness or number
 * of mana symbols of one color, the number of permanents sacrificed any number of, their total power or their distinct
 * card types, and the total power of all of them. A resolving effect's cost is exactly N permanents.
 */
@Component
public class SacrificePermanentCostHandler implements SacrificeCostHandler<SacrificePermanentCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificePermanentCostHandler(PermanentSacrificePaymentSupport support,
                                         @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificePermanentCost> costType() {
        return SacrificePermanentCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificePermanentCost cost, int xValue) {
        requirePayableForm(context, cost);
        return switch (cost.form()) {
            case EXACTLY -> cost.optional() && context.purpose() == CostPurpose.SPELL_CAST
                    || candidates(context, cost, xValue).permanentIds().size() >= cost.count();
            case ANY_NUMBER -> true;
            case X -> xValue <= 0 ? !cost.requireAtLeastOne()
                    : candidates(context, cost, xValue).permanentIds().size() >= xValue;
            case ALL -> allMatching(context, cost).stream()
                    .allMatch(permanent -> support.canSacrifice(context, permanent));
            case HALF_ROUNDED_UP -> candidates(context, cost, xValue).permanentIds().size()
                    >= cost.halfOf(allMatching(context, cost).size());
        };
    }

    /**
     * The permanents the payer could choose: those matching the cost's filter they could sacrifice for it
     * ({@link PermanentSacrificePaymentSupport#candidates}); for the all form every matching permanent that could be
     * sacrificed, none of them chosen.
     */
    @Override
    public CostObjects candidates(CostContext context, SacrificePermanentCost cost, int xValue) {
        requirePayableForm(context, cost);
        if (cost.allForm()) {
            return CostObjects.permanents(allMatching(context, cost).stream()
                    .filter(permanent -> support.canSacrifice(context, permanent))
                    .map(Permanent::getId)
                    .toList());
        }
        return CostObjects.permanents(support.candidates(context, cost.filter(), cost.excludeSource()).stream()
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, SacrificePermanentCost cost, int xValue) {
        CostObjects candidates = candidates(context, cost, xValue);
        String use = "to sacrifice";
        if (cost.anyNumberForm()) {
            return Optional.of(CostQuestion.between(0, cost.count(), candidates,
                    cost.description() == null ? "permanents" : cost.description(), use));
        }
        int count = count(context, cost, xValue);
        return Optional.of(CostQuestion.between(cost.optional() ? 0 : count, count, candidates,
                cost.phrase(count), use));
    }

    /** An X as large as the permanents that could be sacrificed. */
    @Override
    public Optional<XBounds> xBounds(CostContext context, SacrificePermanentCost cost, CostObjects free) {
        return cost.xForm() ? Optional.of(new XBounds(cost.requireAtLeastOne() ? 1 : 0, free.permanentIds().size()))
                : Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, SacrificePermanentCost cost, int xValue, CostObjects objects) {
        if (context.purpose() == CostPurpose.SPELL_CAST) {
            return checkForSpell(context, cost, xValue, objects.permanentIds());
        }
        requirePayableForm(context, cost);
        if (cost.allForm()) {
            if (!canPay(context, cost, xValue)) {
                return Optional.of(GameText.plain(cannotPayMessage(context, cost, xValue)));
            }
            return Optional.empty();
        }
        List<UUID> ids = objects.permanentIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            return Optional.of(GameText.plain("Duplicate permanent IDs in selection"));
        }
        int required = count(context, cost, xValue);
        if (cost.anyNumberForm() ? ids.size() > cost.count() : ids.size() != required) {
            return Optional.of(GameText.plain(cost.anyNumberForm()
                    ? "Too many permanents selected for the sacrifice cost"
                    : "Must select exactly " + required + " permanents"));
        }
        if (!candidates(context, cost, xValue).permanentIds().containsAll(ids)) {
            return Optional.of(GameText.plain("A selected permanent can't be sacrificed for this cost"));
        }
        return Optional.empty();
    }

    @Override
    public List<UUID> sacrificed(CostContext context, SacrificePermanentCost cost, CostObjects objects) {
        return cost.allForm() ? candidates(context, cost, 0).permanentIds() : objects.permanentIds();
    }

    @Override
    public PaidCost pay(CostContext context, SacrificePermanentCost cost, int xValue, CostObjects objects) {
        List<Permanent> permanents = cost.allForm() ? allMatching(context, cost)
                : objects.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull)
                .toList();
        Integer x = xValueOf(context, cost, permanents);
        // An activation reads the X of any number of permanents before it pays, to check its targets with, and adds the
        // power of its source when that is sacrificed with them.
        return support.sacrifice(context, permanents).withXValue(
                cost.anyNumberForm() && context.purpose() == CostPurpose.ACTIVATION ? null : x);
    }

    /**
     * The X sacrificing {@code permanents} for {@code cost} gives, read from them as they are now, or {@code null} when
     * the cost gives none: the one permanent's mana value, power, toughness or {@code trackSacrificedColorSymbols}
     * mana symbols (power may be negative, CR 107.1b, for its reader to judge); for any number of permanents their
     * distinct card types, total power (at least 0) or number; for all of them their total power (at least 0).
     */
    public Integer xValueOf(CostContext context, SacrificePermanentCost cost, List<Permanent> permanents) {
        GameData gameData = context.gameData();
        return switch (cost.form()) {
            case EXACTLY -> cost.tracksSacrificedValue() && !permanents.isEmpty()
                    ? trackedValue(gameData, cost, permanents.getFirst()) : null;
            case ANY_NUMBER -> {
                if (cost.trackDistinctCardTypes()) {
                    Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
                    permanents.forEach(permanent ->
                            cardTypes.addAll(gameQueryService.getEffectiveCardTypes(gameData, permanent)));
                    yield cardTypes.size();
                }
                yield cost.trackSacrificedPower() ? Math.max(0, totalPower(gameData, permanents)) : permanents.size();
            }
            case ALL -> cost.trackSacrificedPower() ? Math.max(0, totalPower(gameData, permanents)) : null;
            case X, HALF_ROUNDED_UP -> null;
        };
    }

    private int trackedValue(GameData gameData, SacrificePermanentCost cost, Permanent sacrificed) {
        int value = 0;
        if (cost.trackSacrificedManaValue()) {
            value = gameQueryService.getPermanentManaValue(gameData, sacrificed);
        }
        if (cost.trackSacrificedPower()) {
            value = gameQueryService.getEffectivePower(gameData, sacrificed);
        }
        if (cost.trackSacrificedToughness()) {
            value = gameQueryService.getEffectiveToughness(gameData, sacrificed);
        }
        if (cost.trackSacrificedColorSymbols() != null) {
            ManaCost manaCost = gameQueryService.getPermanentManaCost(gameData, sacrificed);
            value = manaCost != null ? manaCost.countColorSymbols(cost.trackSacrificedColorSymbols()) : 0;
        }
        return value;
    }

    private int totalPower(GameData gameData, List<Permanent> permanents) {
        return permanents.stream().mapToInt(permanent -> gameQueryService.getEffectivePower(gameData, permanent)).sum();
    }

    @Override
    public int count(CostContext context, SacrificePermanentCost cost, int xValue) {
        return switch (cost.form()) {
            case EXACTLY, ANY_NUMBER -> cost.count();
            case X -> xValue;
            case ALL -> candidates(context, cost, xValue).permanentIds().size();
            case HALF_ROUNDED_UP -> cost.halfOf(allMatching(context, cost).size());
        };
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, SacrificePermanentCost cost, int xValue, List<UUID> chosenSoFar,
                                        Permanent chosen) {
        if (cost.filter() != null && !support.matches(context, chosen, cost.filter())) {
            return Optional.of(GameText.plain(!cost.exactCount() ? "Permanent does not match the required predicate"
                    : cost.multiple() || cost.description() == null ? "Must sacrifice a matching permanent"
                    : "Must sacrifice a permanent matching: " + cost.description()));
        }
        if (cost.excludeSource() && chosen.getId().equals(context.sourcePermanentId())) {
            return Optional.of(GameText.plain("Cannot sacrifice this permanent to its own ability"));
        }
        if (!choosableNext(context, cost, xValue, chosenSoFar).contains(chosen.getId())) {
            return Optional.of(GameText.plain("This permanent cannot be sacrificed as a cost"));
        }
        return Optional.empty();
    }

    /** All of them are chosen unasked, as the all form has no choice. */
    @Override
    public boolean forced(CostContext context, SacrificePermanentCost cost, int xValue, List<UUID> chosenSoFar,
                          int remaining) {
        return cost.allForm() || SacrificeCostHandler.super.forced(context, cost, xValue, chosenSoFar, remaining);
    }

    @Override
    public boolean oneByOne(SacrificePermanentCost cost) {
        return !cost.anyNumberForm();
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, SacrificePermanentCost cost, int xValue) {
        if (cost.halfForm()) {
            return Optional.of(GameText.plain(
                    "Sacrificing half the matching permanents is a spell's additional cost only"));
        }
        if (cost.sacrificesChosenCreature() && !gameQueryService.canSacrificeCreaturesForCosts(context.gameData())) {
            return Optional.of(GameText.plain("Players can't sacrifice creatures to activate abilities"));
        }
        return SacrificeCostHandler.super.cannotPay(context, cost, xValue);
    }

    @Override
    public String cannotPayMessage(CostContext context, SacrificePermanentCost cost, int xValue) {
        if (cost.allForm()) {
            return "A matching permanent cannot be sacrificed as a cost";
        }
        if (cost.xForm() && xValue <= 0) {
            return "Must sacrifice at least one permanent";
        }
        if (cost.exactCount() && !cost.multiple() && cost.description() != null) {
            return "No permanent to sacrifice matching: " + cost.description();
        }
        return "Not enough permanents to sacrifice (need " + count(context, cost, xValue) + ", have "
                + candidates(context, cost, xValue).permanentIds().size() + ")";
    }

    @Override
    public String prompt(SacrificePermanentCost cost, List<UUID> chosenSoFar, int remaining) {
        if (cost.allForm()) {
            return "All matching permanents are sacrificed automatically.";
        }
        if (cost.exactCount() && !cost.multiple() && cost.description() != null) {
            return "Choose a permanent to sacrifice (" + cost.description() + ").";
        }
        return "Choose a permanent to sacrifice (" + remaining + " remaining).";
    }

    /**
     * Checks the permanents a spell names for {@code cost} before anything is paid (CR 601.2h), with the messages a
     * caster reads: the count the cost takes, no permanent twice, and each one a permanent of the cost's kind the
     * caster could sacrifice to cast the spell ({@link PermanentSacrificePaymentSupport#checkChosenForSpell}).
     */
    private Optional<GameText> checkForSpell(CostContext context, SacrificePermanentCost cost, int xValue, List<UUID> ids) {
        String spell = context.source().getName();
        switch (cost.form()) {
            case ALL -> {
                if (!canPay(context, cost, 0)) {
                    return Optional.of(GameText.plain("A permanent " + spell
                            + " would sacrifice can't be sacrificed to cast it"));
                }
                return Optional.empty();
            }
            case EXACTLY, X -> {
                if (cost.exactCount() && cost.count() == 1) {
                    if (cost.optional() && ids.isEmpty()) {
                        return Optional.empty();
                    }
                    return checkChosenForSpell(context, cost, ids.isEmpty() ? null : ids.getFirst(), cost.description());
                }
                if (cost.xForm() && cost.requireAtLeastOne() && xValue <= 0) {
                    return Optional.of(GameText.plain(cannotPayMessage(context, cost, xValue)));
                }
                int required = count(context, cost, xValue);
                if (ids.size() != required) {
                    return Optional.of(GameText.plain("Must sacrifice " + required + " permanents to cast " + spell));
                }
                if (new HashSet<>(ids).size() != ids.size()) {
                    return Optional.of(GameText.plain("Duplicate sacrifice targets for " + spell));
                }
            }
            case HALF_ROUNDED_UP -> {
                int required = cost.halfOf(allMatching(context, cost).size());
                if (ids.size() != required) {
                    return Optional.of(GameText.plain("Must sacrifice " + required + " permanents to cast " + spell));
                }
                if (new HashSet<>(ids).size() != ids.size()) {
                    return Optional.of(GameText.plain("Duplicate sacrifice targets for " + spell));
                }
            }
            case ANY_NUMBER -> {
                if (ids.size() > cost.count()) {
                    return Optional.of(GameText.plain("Too many permanents chosen to sacrifice for " + spell));
                }
                if (new HashSet<>(ids).size() != ids.size()) {
                    return Optional.of(GameText.plain("Duplicate permanents chosen to sacrifice for " + spell));
                }
            }
        }
        for (UUID id : ids) {
            Optional<GameText> refusal = checkChosenForSpell(context, cost, id, "a matching permanent");
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkChosenForSpell(CostContext context, SacrificePermanentCost cost, UUID id,
                                                   String description) {
        GameData gameData = context.gameData();
        Optional<GameText> refusal = PermanentSacrificePaymentSupport.checkChosenForSpell(gameData, gameQueryService,
                context.payer(), context.source(), id, description,
                p -> cost.filter() == null || support.matches(context, p, cost.filter()));
        if (refusal.isPresent()) {
            return refusal;
        }
        if (gameQueryService.isCreature(gameData, gameQueryService.findPermanentById(gameData, id))
                && !gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
            return Optional.of(GameText.plain("Players can't sacrifice creatures to cast " + context.source().getName()));
        }
        return Optional.empty();
    }

    /** Every permanent the payer controls matching the cost's filter, whether or not it could be sacrificed. */
    private List<Permanent> allMatching(CostContext context, SacrificePermanentCost cost) {
        return context.gameData().playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                .filter(permanent -> cost.filter() == null || support.matches(context, permanent, cost.filter()))
                .toList();
    }

    private static void requirePayableForm(CostContext context, SacrificePermanentCost cost) {
        if (context.purpose() == CostPurpose.RESOLUTION && !cost.exactCount()) {
            throw new IllegalStateException(
                    "A sacrifice count form is paid as a spell or activation cost only: " + cost.form());
        }
    }
}
