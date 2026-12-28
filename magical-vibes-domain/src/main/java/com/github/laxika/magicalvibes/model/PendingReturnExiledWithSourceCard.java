package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;

import java.util.UUID;

/**
 * Marks that the active {@code LibraryRevealChoice} is the controller choosing one card exiled "with" a source permanent
 * to return to the battlefield (Purgatory's upkeep). Only the selected card leaves exile; the rest stay exiled. It enters
 * under {@code controllerId}'s control per CR 110.2a, which may differ from its owner. An optional as-enters replacement
 * is used by effects that first exile a group and then choose from those cards.
 */
public record PendingReturnExiledWithSourceCard(UUID controllerId, CardSubtype grantedSubtype, boolean enterTapped,
                                                boolean enterAttacking, boolean grantHaste,
                                                EnterWithCountersEffect battlefieldEntryReplacement)
        implements PendingInteraction {
}
