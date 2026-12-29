package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;

import java.util.List;
import java.util.Optional;

/**
 * An alternate way to cast a spell. Each subtype represents a specific keyword mechanic
 * (flashback, alternate hand cast, etc.) with its own fixed zone and disposition rules.
 */
public sealed interface CastingOption permits FlashbackCast, HarmonizeCast, DisturbCast, AlternateHandCast, BestowCast, GraveyardCast, ExileCast, FlashforwardCast, Retrace, JumpStartCast, MiracleCast, ReverseMiracleCast, MadnessCast, ForetellCast, OmenCast, AdventureCast, ScrycastCast, FlashSurchargeCast, PrototypeCast {

    /** The mana it is cast for, or {@code null} when it names none. */
    ManaCastingCost mana();

    /** What it is cast for besides {@link #mana}, in the order it lists them. */
    List<CostEffect> costs();

    /** The mana cost it is cast for, or {@code null} when it names none. */
    default String manaCostString() {
        ManaCastingCost mana = mana();
        return mana == null ? null : mana.manaCost();
    }

    /** The life its costs ask for as a player reads them, or 0. */
    default int life() {
        int life = 0;
        for (CostEffect cost : costs()) {
            if (cost instanceof PayLifeCost paid) {
                life += paid.fixedAmount();
            }
        }
        return life;
    }

    default <T extends CastingCost> Optional<T> getCost(Class<T> type) {
        return costs().stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst();
    }

    /** Returns every cost component of the requested type, preserving casting-cost order. */
    default <T extends CastingCost> List<T> getCosts(Class<T> type) {
        return costs().stream()
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }
}
