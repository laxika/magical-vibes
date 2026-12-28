package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * How far an AI goes with "as many times as you choose, you may exile the top card of your library" when it gets the
 * exiled cards only while their total mana value stays within a bound (Dance with Calamity): it exiles another one as
 * long as the total mana value it can expect to have afterwards, nothing if the bound is passed, is more than it has. It
 * knows which cards are left in its library, but not their order.
 */
public final class PushYourLuck {

    /** An AI exiles no card of a library this small: it would lose the game soon after by drawing from it. */
    private static final int FEWEST_CARDS_LEFT = 10;

    private PushYourLuck() {
    }

    /** Whether the player asked to exile another card does, or empty when {@code gameData} asks something else. */
    public static Optional<Boolean> exilesAnother(GameData gameData) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (resolving == null || gameData.pendingMayAbilities.isEmpty() || gameData.pendingMayAbilities.getFirst()
                .effects().stream().noneMatch(ExileTopCardOfOwnLibraryEffect.class::isInstance)) {
            return Optional.empty();
        }
        StepOutcome exiled = null;
        Integer bound = null;
        List<CardEffect> steps = resolving.getEffectsToResolve();
        for (CardEffect step : steps.subList(Math.min(gameData.pendingEffectResolutionIndex, steps.size()), steps.size())) {
            if (step instanceof RepeatEffect repeat && exiled == null
                    && repeat.loop() instanceof RepeatEffect.UntilNoOneAgain again && again.kind() == StepKind.EXILE) {
                exiled = again.soFar();
            } else if (step instanceof ConditionalEffect gated && gated.condition() instanceof AmountComparison limit
                    && limit.comparison() == Comparison.AT_MOST
                    && limit.amount().equals(AmountThisWay.exiledManaValue()) && limit.other() instanceof Fixed fixed) {
                bound = fixed.value();
            }
        }
        if (exiled == null || bound == null) {
            return Optional.empty();
        }
        int total = exiled.objectIds().stream().map(gameData::findExiledCard).filter(Objects::nonNull)
                .map(ExiledCardEntry::card).mapToInt(gameData::manaValueOf).sum();
        List<Card> library = gameData.playerDecks.get(resolving.getControllerId());
        return Optional.of(library.size() > FEWEST_CARDS_LEFT && expectedTotal(gameData, library, total, bound) > total);
    }

    private static double expectedTotal(GameData gameData, List<Card> library, int total, int bound) {
        return library.stream().mapToInt(card -> total + gameData.manaValueOf(card))
                .map(after -> after <= bound ? after : 0).average().orElse(0);
    }
}
