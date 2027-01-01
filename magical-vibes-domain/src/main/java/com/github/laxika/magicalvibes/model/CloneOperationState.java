package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The one "enter as a copy" choice that is open. It keeps the prepared permanent, with its identity, the zone it
 * comes from and its owner, while the copy choices are answered. An entry paused in battlefield placement keeps
 * its {@link #entryRequest} and re-enters placement with it once answered; a member of a simultaneous batch
 * returns to {@link #battlefieldEntryBatch} instead of entering alone. {@link #copyablePermanentIds} limits the
 * choice to the permanents that were on the battlefield as the entry began, so a copy can't pick a permanent
 * entering with it or after it. Entries that reach their choice while this one is open wait in
 * {@code GameData.pendingEntryCopyChoices}.
 */
@InCopies(InCopies.Treatment.COPIED)
public class CloneOperationState {

    public Card card;
    public Permanent preparedPermanent;
    public PermanentChoiceContext.AuraEntryBatchChoice battlefieldEntryBatch;
    // An effect-driven entry paused in battlefield placement; the answered copy resumes this request.
    public BattlefieldEntryRequest entryRequest;
    // Permanents on the battlefield as an effect-driven entry reached its copy choice; null when unrestricted.
    public Set<UUID> copyablePermanentIds;
    public UUID controllerId;
    public UUID etbTargetId;
    public int xValue;
    // Exactly one of these is the copy effect whose choice is open.
    public CopyPermanentOnEnterEffect copyEffect;
    public CopyCreatureCardInGraveyardOnEnterEffect graveyardCopyEffect;
    /**
     * The reflexive abilities ("when you do, exile that card") of the copy effects the entry already used, made once
     * it has entered: a permanent that enters as a copy of one with a copy effect of its own may use that one too.
     */
    public List<OwedReflexiveAbility> owedReflexiveAbilities = List.of();
    // The Mimeoplasm: the two cards chosen to exile, and the power of the one it doesn't copy once they are exiled.
    public List<UUID> selectedGraveyardCopyCardIds = List.of();
    public int otherExiledCardPower;

    /** No choice is open any more. */
    public void clear() {
        card = null;
        preparedPermanent = null;
        battlefieldEntryBatch = null;
        entryRequest = null;
        copyablePermanentIds = null;
        controllerId = null;
        etbTargetId = null;
        xValue = 0;
        copyEffect = null;
        graveyardCopyEffect = null;
        owedReflexiveAbilities = List.of();
        selectedGraveyardCopyCardIds = List.of();
        otherExiledCardPower = 0;
    }

    /**
     * A reflexive ability a used copy effect of {@code sourceName} owes: about the permanent it copied, with {@code
     * effects}, or, when {@code exiledGraveyardCard} is set, exiling the card in a graveyard it copied.
     */
    public record OwedReflexiveAbility(String sourceName, UUID copiedPermanentId, List<CardEffect> effects,
                                       Card exiledGraveyardCard) {
    }
}
