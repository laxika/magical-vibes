package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaActivation;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The permanents a player tapped for the mana of an activation before sending it. The rules have the targets chosen
 * first and the mana abilities activated after that (CR 601.2c, 601.2g via 602.2b), but the client and the AI send an
 * activation only once the pool pays for it. So a target is legal, too, when it was before those taps: Vintara Snapper
 * has shroud only once the last land is tapped to equip it.
 */
public final class PaymentTaps {

    private PaymentTaps() {
    }

    /**
     * Why {@code check} finds a target illegal, both on the game as it is and as it was before {@code playerId}'s taps;
     * the reason is that of the game as it is. Empty when either finds it legal.
     */
    static Optional<GameText> check(GameData gameData, UUID playerId, Supplier<Optional<GameText>> check) {
        Optional<GameText> refusal = check.get();
        return refusal.isPresent() && before(gameData, playerId, () -> check.get().isEmpty()).orElse(false)
                ? Optional.empty() : refusal;
    }

    /**
     * What {@code query} answers with the permanents {@code playerId} tapped for mana untapped, as they were before; they
     * are tapped again afterwards. Empty when there are none. Only taps that could still be reversed (CR 734.1) count:
     * nothing else has happened since, and their mana is unspent. Not for use inside a query scope, as it changes the
     * board while {@code query} runs.
     */
    public static <T> Optional<T> before(GameData gameData, UUID playerId, Supplier<T> query) {
        List<Permanent> tapped = tappedForUnspentMana(gameData, playerId);
        if (tapped.isEmpty()) {
            return Optional.empty();
        }
        tapped.forEach(Permanent::reverseTap);
        try {
            return Optional.of(query.get());
        } finally {
            tapped.forEach(Permanent::restoreReversedTap);
        }
    }

    private static List<Permanent> tappedForUnspentMana(GameData gameData, UUID playerId) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null || gameData.revertableManaActivations.isEmpty()) {
            return List.of();
        }
        Map<ManaColor, Integer> unspent = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            unspent.put(color, pool.get(color));
        }
        List<Permanent> tapped = new ArrayList<>();
        for (ManaActivation activation : List.copyOf(gameData.revertableManaActivations).reversed()) {
            if (!playerId.equals(activation.playerId()) || activation.manaAdded().entrySet().stream()
                    .anyMatch(added -> unspent.get(added.getKey()) < added.getValue())) {
                continue;
            }
            gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> permanent.getId().equals(activation.permanentId()) && permanent.isTapped())
                    .findFirst()
                    .ifPresent(source -> {
                        tapped.add(source);
                        activation.manaAdded().forEach((color, amount) -> unspent.merge(color, -amount, Integer::sum));
                    });
        }
        return tapped;
    }
}
