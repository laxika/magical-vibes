package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.PlayerComparison;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.condition.WayBehind;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A part of the game that changes often and that few conditional static abilities ask about. A computed layered board
 * depends on it only while a permanent has such an ability, so that for every other board a payment doesn't call for a
 * new one.
 */
public enum RareBoardInput {

    /** The mana in each player's pool. */
    UNSPENT_MANA {
        @Override
        public long hash(GameData gameData) {
            long h = 0;
            for (UUID playerId : gameData.orderedPlayerIds) {
                ManaPool pool = gameData.playerManaPools.get(playerId);
                h = h * 31 + (pool == null ? 0 : pool.getTotalAllMana());
                h = h * 31 + (pool == null ? 0 : pool.getColoredManaTotals().hashCode());
            }
            return h;
        }
    },

    /** Which players were way behind earlier in the turn. */
    WAY_BEHIND_THIS_TURN {
        @Override
        public long hash(GameData gameData) {
            return gameData.turnRecords.playersWhoWereWayBehind.hashCode();
        }
    };

    /** A hash of the current state of this input. */
    public abstract long hash(GameData gameData);

    /** What the conditions of the static effects read. */
    public static Set<RareBoardInput> readBy(List<? extends CardEffect> effects) {
        Set<RareBoardInput> inputs = EnumSet.noneOf(RareBoardInput.class);
        for (CardEffect effect : effects) {
            if (effect instanceof ConditionalEffect conditional) {
                addReadBy(conditional.condition(), inputs);
            }
        }
        return inputs.isEmpty() ? Set.of() : Collections.unmodifiableSet(inputs);
    }

    /** What {@code amount} reads. */
    public static Set<RareBoardInput> readBy(DynamicAmount amount) {
        Set<RareBoardInput> inputs = EnumSet.noneOf(RareBoardInput.class);
        addReadBy(amount, inputs);
        return inputs;
    }

    private static void addReadBy(Condition condition, Set<RareBoardInput> inputs) {
        switch (condition) {
            case NotCondition c -> addReadBy(c.inner(), inputs);
            case AllConditions c -> c.conditions().forEach(part -> addReadBy(part, inputs));
            case AllOf c -> c.conditions().forEach(part -> addReadBy(part, inputs));
            case AnyOf c -> c.conditions().forEach(part -> addReadBy(part, inputs));
            case PlayerMeets c -> addReadBy(c.condition(), inputs);
            case AmountComparison c -> {
                addReadBy(c.amount(), inputs);
                addReadBy(c.other(), inputs);
            }
            case PlayerComparison c -> addReadBy(c.amount(), inputs);
            case WayBehind ignored -> inputs.add(WAY_BEHIND_THIS_TURN);
            default -> {
            }
        }
    }

    private static void addReadBy(DynamicAmount amount, Set<RareBoardInput> inputs) {
        switch (amount) {
            case HalvedRoundedUp a -> addReadBy(a.amount(), inputs);
            case Sum a -> a.amounts().forEach(part -> addReadBy(part, inputs));
            case UnspentMana ignored -> inputs.add(UNSPENT_MANA);
            default -> {
            }
        }
    }
}
