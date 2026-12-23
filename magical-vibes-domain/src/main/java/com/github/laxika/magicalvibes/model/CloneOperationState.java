package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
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
public class CloneOperationState {

    public Card card;
    public Card physicalCard;
    public Permanent preparedPermanent;
    public PermanentChoiceContext.AuraEntryBatchChoice battlefieldEntryBatch;
    // An effect-driven entry paused in battlefield placement; the answered copy resumes this request.
    public BattlefieldEntryRequest entryRequest;
    // Permanents on the battlefield as an effect-driven entry reached its copy choice; null when unrestricted.
    public Set<UUID> copyablePermanentIds;
    public boolean transformed;
    public UUID controllerId;
    public UUID etbTargetId;
    public Integer powerOverride;
    public Integer toughnessOverride;
    public boolean copyPowerToughnessFromSource;
    public Set<CardType> additionalTypesOverride = Set.of();
    public Set<CardType> cardTypesOverride = Set.of();
    public List<ActivatedAbility> additionalActivatedAbilities = List.of();
    public String nameOverride;
    public Set<CardSupertype> additionalSupertypesOverride = Set.of();
    public Set<CardSupertype> removedSupertypesOverride = Set.of();
    public boolean addTypeAppropriateCounters;
    // Vizier-of-Many-Faces embalm exception: applied to the final copy only when the entering permanent is a token.
    public CardColor embalmColorOverride;
    public CardSubtype embalmAddedSubtype;
    public boolean embalmRemoveManaCost;
    // Altered Ego: "except it enters with X additional +1/+1 counters" — only when copying.
    public DynamicAmount additionalPlusOnePlusOneCounters;
    public Set<Keyword> additionalKeywordsOverride = Set.of();
    // The Fourteenth Doctor: a copy from a graveyard that "gains haste until end of turn" on entry.
    public boolean grantHasteUntilEndOfTurn;
    public Set<CardColor> additionalColorsOverride = Set.of();
    public boolean additionalCreatureOnlyCharacteristics;
    // Phantasmal Image: "except it's an Illusion in addition to its other types and it has ..." — only when copying.
    public Set<CardSubtype> additionalSubtypesOverride = Set.of();
    public List<Ability> additionalAbilities = List.of();
    public List<CardEffect> reflexiveEffects = List.of();
    // Undercover Operative: a shield counter when the copied permanent is controlled by its controller.
    public boolean shieldCounterIfControllerControlsCopiedPermanent;
    public boolean copyColor = true;
    // Cursed Mirror: the copy replacement expires during cleanup rather than persisting.
    public boolean copyUntilEndOfTurn;
    // Flesh Duplicate: add vanishing 3 only when the copied permanent lacks vanishing.
    public boolean addVanishingIfCopiedPermanentLacksIt;
    // Vesuva: applied only to the chosen copy entry, not retained by the resulting copy.
    public boolean entersTapped;
    public boolean ninjutsuEntry;
    public UUID ninjutsuAttackTargetId;
    public boolean landPlay;
    public int xValue;
    public CardPredicate copyCardFilter;
    public boolean graveyardCopyChoicePending;
    public CopyCreatureCardInGraveyardOnEnterEffect graveyardCopyEffect;
    public boolean exileCopiedGraveyardCardAfterEntry;
    /**
     * The reflexive abilities ("when you do, exile that card") of the copy effects the entry already used, made once
     * it has entered: a permanent that enters as a copy of one with a copy effect of its own may use that one too.
     */
    public List<OwedReflexiveAbility> owedReflexiveAbilities = List.of();
    public boolean exileTwoAndAddOtherPowerCounters;
    public List<UUID> selectedGraveyardCopyCardIds = List.of();

    /**
     * A reflexive ability a used copy effect of {@code sourceName} owes: about the permanent it copied, with {@code
     * effects}, or, when {@code exiledGraveyardCard} is set, exiling the card in a graveyard it copied.
     */
    public record OwedReflexiveAbility(String sourceName, UUID copiedPermanentId, List<CardEffect> effects,
                                       Card exiledGraveyardCard) {
    }
}
