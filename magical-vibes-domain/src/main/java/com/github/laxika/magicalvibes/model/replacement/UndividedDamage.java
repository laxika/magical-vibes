package com.github.laxika.magicalvibes.model.replacement;

import java.util.List;
import java.util.UUID;

/**
 * Damage an effect prevents or redirects out of what several sources would deal at the same time, while the affected
 * player still chooses whose damage it is (CR 615.7).
 *
 * @param amount        how much of the event's damage is still to be taken off its sources' portions
 * @param nextPortion   the first portion no choice was made for yet
 * @param destinationId the player or permanent the damage is redirected to, or {@code null} when it is prevented
 * @param taken         what was taken off the portions already decided
 */
public record UndividedDamage(int amount, int nextPortion, UUID destinationId, List<DamagePortion> taken) {

    public UndividedDamage {
        taken = List.copyOf(taken);
    }

    public boolean isRedirected() {
        return destinationId != null;
    }
}
