package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;

import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * What an AI gives up for a payment besides tapping its mana sources: the one place that weighs what is bought against
 * what the other mana abilities take ({@link ManaPaymentPlanner#plans}).
 *
 * <ul>
 *   <li>{@link #ONLY_TAPS}, an X as large as the AI likes: nothing else.</li>
 *   <li>{@link #ABILITY}, an activated ability, an attack or a block, and any effect it may pay for: mana, counters, and
 *       an artifact or noncreature token made to be given up for mana. No creature or land, and no life but what tapping
 *       a source takes.</li>
 *   <li>{@link #ofSpell}, a spell, and a payment that keeps a spell from being countered or a permanent on the
 *       battlefield: life as well, but never the last, creature tokens, and any other permanent of lesser mana
 *       value.</li>
 * </ul>
 *
 * @param otherAbilities whether mana abilities are used that do more than tap their source
 * @param likeSpell      whether life and creature tokens are given up
 * @param manaValue      the mana value a permanent given up must be below
 */
public record PaymentWorth(boolean otherAbilities, boolean likeSpell, int manaValue) {

    public static final PaymentWorth ONLY_TAPS = new PaymentWorth(false, false, 0);
    public static final PaymentWorth ABILITY = new PaymentWorth(true, false, 0);

    /** A spell of {@code manaValue}, or what keeps an object of that mana value. */
    public static PaymentWorth ofSpell(int manaValue) {
        return new PaymentWorth(true, true, manaValue);
    }

    /** What accepting {@code question}, with a mana cost, is worth to {@code playerId}. */
    static PaymentWorth ofQuestion(GameData gameData, GameQueryService gameQueryService, UUID playerId,
                                   PendingMayAbility question) {
        if (MayAbilityHandlerService.paidFor(gameData, playerId, question) instanceof ManaPaidFor.Spell spell) {
            return ofSpell(gameData.manaValueOf(spell.card()));
        }
        for (CardEffect effect : question.effects()) {
            if (!(effect instanceof UnlessPaysEffect unless)) {
                continue;
            }
            if (unless.counters()) {
                StackEntry spell = spellAskedAbout(gameData, playerId, question);
                return spell == null ? ABILITY : ofSpell(gameData.spellManaValueOf(spell));
            }
            UUID keptId = unless.forEach() != null ? question.targetCardId()
                    : unless.ifNotPaid() != null && SpellEvaluator.removesSource(unless.ifNotPaid())
                    ? question.sourcePermanentId() : null;
            Permanent kept = keptId == null ? null : gameQueryService.findPermanentById(gameData, keptId);
            if (kept != null && playerId.equals(gameQueryService.findPermanentController(gameData, keptId))) {
                return ofSpell(gameQueryService.getPermanentManaValue(gameData, kept));
            }
        }
        return ABILITY;
    }

    /** The spell of {@code playerId}'s that is countered unless they pay, {@code null} when it is an ability. */
    private static StackEntry spellAskedAbout(GameData gameData, UUID playerId, PendingMayAbility question) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        return Stream.of(question.targetCardId(), question.triggeringCardId(),
                        resolving == null ? null : resolving.getTargetId())
                .filter(Objects::nonNull)
                .flatMap(id -> gameData.stack.stream().filter(entry -> playerId.equals(entry.getControllerId())
                        && !entry.getEntryType().isAbility() && entry.isIdentifiedBy(id)))
                .findFirst().orElse(null);
    }
}
