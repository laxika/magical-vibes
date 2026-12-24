package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolution-time effect that creates a single copy of a spell for its controller.
 * The copy's controller may choose new targets.
 *
 * <p>Built by the engine as a spell is cast ({@code SpellTriggers}): the copies conspire and casualty make, and those
 * the mana that copies the spell it is spent on makes. The snapshot preserves the spell's state at cast time.</p>
 *
 * @param spellSnapshot snapshot of the spell on the stack at trigger time
 * @param castingPlayerId the player who cast the spell (and controls the copy)
 * @param additionalTypes types added to the copied card
 * @param removedSupertypes supertypes removed from the copied card
 * @param tokenCopy whether the copied creature spell becomes a token as it resolves
 * @param mayChooseNewTargets whether the copy gets a choose-new-targets prompt
 * @param grantHasteToPermanentSpell whether the copy of a permanent spell gains haste
 * @param startingLoyaltyFromX whether a copied planeswalker enters with loyalty equal to X
 * @param permanentSpellToken whether a copy of a permanent spell becomes a token
 * @param sacrificeAtEndStep whether a permanent-spell token copy is sacrificed at the next end step
 * @param copies how many copies this single copy event creates (Jaya, Fiery Negotiator's emblem copies twice)
 * @param dynamicCopies when set, the number of copies is evaluated as this effect resolves rather than
 *                      fixed when it was put on the stack, and no copy is made if it is zero or less
 * @param color the copy's only colour ("except that the copy is red", Fork), or {@code null} to keep the spell's
 */
@InCopies(InCopies.Treatment.COPIED)
public record CopyControllerCastSpellEffect(
        StackEntry spellSnapshot,
        UUID castingPlayerId,
        Set<Keyword> grantedKeywords,
        Set<CardType> additionalTypes,
        Set<CardSupertype> removedSupertypes,
        boolean tokenCopy,
        boolean mayChooseNewTargets,
        boolean grantHasteToPermanentSpell,
        boolean startingLoyaltyFromX,
        boolean permanentSpellToken,
        boolean sacrificeAtEndStep,
        List<CardSubtype> additionalSubtypes,
        Integer powerOverride,
        Integer toughnessOverride,
        int copies,
        DynamicAmount dynamicCopies,
        CardColor color
) implements CardEffect {

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId,
            DynamicAmount dynamicCopies) {
        this(spellSnapshot, castingPlayerId, Set.of(), Set.of(), Set.of(), false, true, false, false, false,
                false, List.of(), null, null, 1, dynamicCopies, null);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId) {
        this(spellSnapshot, castingPlayerId, 1);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId, int copies) {
        this(spellSnapshot, castingPlayerId, Set.of(), Set.of(), Set.of(), false, true, false, false, false,
                false, List.of(), null, null, copies, null, null);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId,
            Set<Keyword> grantedKeywords) {
        this(spellSnapshot, castingPlayerId, grantedKeywords, Set.of(), Set.of(), false, true);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId,
            Set<Keyword> grantedKeywords, Set<CardType> additionalTypes, boolean tokenCopy) {
        this(spellSnapshot, castingPlayerId, grantedKeywords, additionalTypes, Set.of(), tokenCopy, true);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId,
            Set<Keyword> grantedKeywords, Set<CardType> additionalTypes, boolean tokenCopy,
            boolean mayChooseNewTargets) {
        this(spellSnapshot, castingPlayerId, grantedKeywords, additionalTypes, Set.of(), tokenCopy,
                mayChooseNewTargets);
    }

    public CopyControllerCastSpellEffect(StackEntry spellSnapshot, UUID castingPlayerId,
            Set<Keyword> grantedKeywords, Set<CardType> additionalTypes,
            Set<CardSupertype> removedSupertypes, boolean tokenCopy, boolean mayChooseNewTargets) {
        this(spellSnapshot, castingPlayerId, grantedKeywords, additionalTypes, removedSupertypes,
                tokenCopy, mayChooseNewTargets, false, false, false, false, List.of(), null, null, 1, null, null);
    }

    public CopyControllerCastSpellEffect {
        grantedKeywords = grantedKeywords == null ? Set.of() : Set.copyOf(grantedKeywords);
        additionalTypes = additionalTypes == null ? Set.of() : Set.copyOf(additionalTypes);
        removedSupertypes = removedSupertypes == null ? Set.of() : Set.copyOf(removedSupertypes);
        additionalSubtypes = additionalSubtypes == null ? List.of() : List.copyOf(additionalSubtypes);
    }
}
