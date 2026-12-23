package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record PermanentView(
        UUID id, CardView card,
        boolean tapped, boolean attacking, boolean blocking,
        List<Integer> blockingTargets, boolean summoningSick,
        int powerModifier, int toughnessModifier,
        Set<Keyword> grantedKeywords,
        List<GrantedAbilityView> grantedAbilities,
        Set<Keyword> removedKeywords,
        int effectivePower, int effectiveToughness,
        UUID attachedTo,
        CardColor chosenColor,
        String chosenName,
        int regenerationShield,
        boolean animatedCreature,
        /** All counters on the permanent, keyed by counter type. Only present (non-zero) counters are included. */
        Map<CounterType, Integer> counters,
        UUID attackTargetId,
        int markedDamage,
        boolean transformed,
        /** Secrets of Strixhaven "Prepared": true while this permanent is prepared (a castable copy of
         *  its prepare spell sits in exile). Not a transform — the front face stays visible; the prepare
         *  spell is shown inset on the card. */
        boolean prepared,
        /** Per-source attribution of the continuous effects modifying this permanent, for the
         *  client's hover breakdown. Display-only; the aggregate fields above stay authoritative. */
        List<ModifierLineView> modifierLines,
        /** Face-up cards imprinted on / exiled with this permanent (Mimic Vat, Oblivion Ring,
         *  Myr Welder, ...), shown tucked under it on the battlefield. */
        List<CardView> exiledWithCards,
        /** Cards exiled face down with this permanent (hideaway lands, Grimoire Thief, ...);
         *  rendered as card backs so hidden information is not leaked. Zero in a permitted
         *  player's copy of the view — they receive the cards in {@link #faceDownExiledCards} instead. */
        int faceDownExiledCount,
        /** The face-down exiled cards themselves — populated only in the copy of the view sent
         *  to a player allowed to see them (see {@link #withFaceDownRevealed}); empty for everyone
         *  else, who only get {@link #faceDownExiledCount} card backs. */
        List<CardView> faceDownExiledCards,
        /** The card of a face-down permanent, under the permanent's id, in the copy of the view sent to a player
         *  who may look at it; null for everyone else and for a face-up permanent. {@link #card} stays the
         *  face-down view, which is what the permanent is (CR 708.2, 708.5). */
        CardView hiddenCard
) {
    public PermanentView withGrantedAbilities(List<GrantedAbilityView> abilities) {
        return new PermanentView(id, card, tapped, attacking, blocking, blockingTargets, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, abilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                modifierLines, exiledWithCards, faceDownExiledCount, faceDownExiledCards, hiddenCard);
    }

    /** This view with the attackers it blocks given as their current positions on their controller's battlefield. */
    public PermanentView withBlockingTargets(List<Integer> positions) {
        return new PermanentView(id, card, tapped, attacking, blocking, positions, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, grantedAbilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                modifierLines, exiledWithCards, faceDownExiledCount, faceDownExiledCards, hiddenCard);
    }

    /** This view with {@code lines} as its per-source attribution, such as the lines as one viewer reads them. */
    public PermanentView withModifierLines(List<ModifierLineView> lines) {
        return new PermanentView(id, card, tapped, attacking, blocking, blockingTargets, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, grantedAbilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                lines, exiledWithCards, faceDownExiledCount, faceDownExiledCards, hiddenCard);
    }

    /** A permitted player's copy of this view: visible face-down cards replace part of the
     *  anonymous card-back count. */
    public PermanentView withFaceDownRevealed(List<CardView> cards) {
        return withFaceDownRevealed(cards, 0);
    }

    public PermanentView withFaceDownRevealed(List<CardView> cards, int remainingHiddenCount) {
        return new PermanentView(id, card, tapped, attacking, blocking, blockingTargets, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, grantedAbilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                modifierLines, exiledWithCards, remainingHiddenCount, cards, hiddenCard);
    }

    /** This view with {@code card} as the permanent's card. */
    public PermanentView withCard(CardView card) {
        return new PermanentView(id, card, tapped, attacking, blocking, blockingTargets, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, grantedAbilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                modifierLines, exiledWithCards, faceDownExiledCount, faceDownExiledCards, hiddenCard);
    }

    /** The copy of a face-down permanent's view for a player who may look at it: {@code hiddenCard} is its card. */
    public PermanentView withHiddenCard(CardView hiddenCard) {
        return new PermanentView(id, card, tapped, attacking, blocking, blockingTargets, summoningSick,
                powerModifier, toughnessModifier, grantedKeywords, grantedAbilities, removedKeywords, effectivePower,
                effectiveToughness, attachedTo, chosenColor, chosenName, regenerationShield,
                animatedCreature, counters, attackTargetId, markedDamage, transformed, prepared,
                modifierLines, exiledWithCards, faceDownExiledCount, faceDownExiledCards, hiddenCard);
    }
}
