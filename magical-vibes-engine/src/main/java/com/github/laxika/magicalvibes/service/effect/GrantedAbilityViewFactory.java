package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CantBeEnchantedByOtherAurasEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeSacrificedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBecomeSuspectedEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CantHaveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromChosenPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetColorMode;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingSourceKind;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.model.GrantedAbilityView;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Projects final engine ability state into stable, human-readable wire views. Raw
 * {@link CardEffect} implementations deliberately stay inside the engine. {@link #create} works out the abilities
 * once for every viewer; {@link #render} names their sources for one viewer.
 */
@Component
public class GrantedAbilityViewFactory {

    /**
     * One ability added to a permanent beyond its printed rules text, before its source is rendered for a viewer.
     *
     * @param text   display-ready rules text for the granted ability
     * @param source the source that granted it, a face-down one named only to the players who may look at it
     *               (CR 708.5), or {@code null} when the runtime state does not retain source attribution
     */
    public record GrantedAbilityText(String text, GameText source) {

        /** Whether every viewer reads this ability alike. */
        public boolean isSameForEveryone() {
            return source == null || source.isSameForEveryone();
        }
    }

    /**
     * {@code abilities} as {@code viewerId}, or nobody in particular when null, reads them. Several sources may grant
     * the same ability; their separate rows are kept, but rows that read exactly alike to this viewer, such as those
     * of repeated query paths, collapse into one.
     */
    public static List<GrantedAbilityView> render(List<GrantedAbilityText> abilities, UUID viewerId) {
        Map<String, GrantedAbilityView> distinct = new LinkedHashMap<>();
        for (GrantedAbilityText ability : abilities) {
            String source = ability.source() == null ? null : ability.source().renderFor(viewerId);
            distinct.putIfAbsent(ability.text() + "\u0000" + source, new GrantedAbilityView(ability.text(), source));
        }
        return List.copyOf(distinct.values());
    }

    public List<GrantedAbilityText> create(
            GameData gameData,
            Permanent permanent,
            GameQueryService.StaticBonus bonus,
            List<GrantedEffectAttribution> attributions,
            boolean cantBeBlockedThisTurn) {
        List<GrantedAbilityText> result = new ArrayList<>();
        Set<CardColor> protectionCoveredByAttributedEffects = EnumSet.noneOf(CardColor.class);

        Map<CardEffect, List<GameText>> sourcesByEffect = new IdentityHashMap<>();
        for (GrantedEffectAttribution attribution : attributions) {
            sourcesByEffect.computeIfAbsent(attribution.effect(), ignored -> new ArrayList<>())
                    .add(attribution.source());
        }

        Set<CardEffect> finalGrantedEffects =
                Collections.newSetFromMap(new IdentityHashMap<>());
        finalGrantedEffects.addAll(bonus.grantedEffects());
        for (CardEffect effect : bonus.grantedEffects()) {
            String text = format(effect);
            if (text == null) {
                continue;
            }
            if (effect instanceof ProtectionGrantingEffect protection) {
                protectionCoveredByAttributedEffects.addAll(protection.protectionFromColors());
            }
            List<GameText> sources = sourcesByEffect.get(effect);
            if (sources == null || sources.isEmpty()) {
                result.add(new GrantedAbilityText(text, null));
            } else {
                for (GameText source : sources) {
                    result.add(new GrantedAbilityText(text, source));
                }
            }
        }

        for (GrantedEffectAttribution attribution : attributions) {
            if (finalGrantedEffects.contains(attribution.effect())) {
                continue;
            }
            String text = format(attribution.effect());
            if (text == null) {
                continue;
            }
            if (attribution.effect() instanceof ProtectionGrantingEffect protection) {
                protectionCoveredByAttributedEffects.addAll(protection.protectionFromColors());
            }
            result.add(new GrantedAbilityText(text, attribution.source()));
        }

        Set<CardColor> printedProtection = printedProtectionColors(gameData, permanent);
        Set<CardColor> remainingProtection = EnumSet.noneOf(CardColor.class);
        remainingProtection.addAll(bonus.protectionColors());
        remainingProtection.removeAll(printedProtection);
        remainingProtection.removeAll(protectionCoveredByAttributedEffects);

        CardColor chosenProtection = chosenProtectionColor(permanent);
        if (chosenProtection != null && remainingProtection.remove(chosenProtection)) {
            result.add(new GrantedAbilityText(
                    formatProtectionColors(Set.of(chosenProtection)),
                    GameText.of(FaceDownVisibility.ref(gameData, permanent))));
        }
        if (!remainingProtection.isEmpty()) {
            result.add(new GrantedAbilityText(formatProtectionColors(remainingProtection), null));
        }
        if (cantBeBlockedThisTurn) {
            result.add(new GrantedAbilityText("Can't be blocked", null));
        }
        // A face-down permanent has no text (CR 708.2a), and this line would tell which card it is.
        if (!permanent.isFaceDown() && permanent.getCard().getStaticEffects().stream()
                .anyMatch(ProtectionFromChosenPlayerEffect.class::isInstance)
                && !gameData.removesOwnStaticAbility(permanent.getId(), ProtectionFromChosenPlayerEffect.class)
                && !bonus.losesAllAbilities()) {
            result.add(new GrantedAbilityText("Protection from the chosen player", null));
        }
        return List.copyOf(result);
    }

    private Set<CardColor> printedProtectionColors(GameData gameData, Permanent permanent) {
        Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
        for (CardEffect effect : permanent.getCard().getStaticEffects()) {
            if (effect instanceof ProtectionFromColorsEffect protection && protection.subject() == null) {
                ProtectionFromColorsEffect rewritten = (ProtectionFromColorsEffect)
                        TextChangeTransformer.transform(protection, gameData.textReplacements(permanent.getId()));
                colors.addAll(rewritten.colors());
            }
        }
        return colors;
    }

    private CardColor chosenProtectionColor(Permanent permanent) {
        if (permanent.getChosenColor() == null) {
            return null;
        }
        boolean grantsChosenProtection = permanent.getCard().getStaticEffects().stream()
                .anyMatch(effect -> effect instanceof ProtectionFromColorsEffect protection
                        && protection.colorSet() == ProtectionFromColorsEffect.ColorSet.CHOSEN
                        && protection.subject() == null);
        return grantsChosenProtection ? permanent.getChosenColor() : null;
    }

    /** What {@code effect} reads as an ability of a permanent, or {@code null} when it has no short text here. */
    public String format(CardEffect effect) {
        if (effect instanceof ProtectionGrantingEffect protection) {
            return formatProtection(protection);
        }
        return switch (effect) {
            case CantBeBlockedEffect ignored -> "Can't be blocked";
            case TargetingRestrictionEffect restriction -> formatTargetingRestriction(restriction);
            case CantBeEnchantedByOtherAurasEffect restriction -> restriction.auraSpellsOnly()
                    ? "Can't be the target of Aura spells" : "Can't be enchanted by other Auras";
            case CantHaveCountersEffect restriction when restriction.counterType() == CounterType.MINUS_ONE_MINUS_ONE ->
                    "Can't have \u22121/\u22121 counters put on it";
            case CantHaveCountersEffect restriction when restriction.counterType() == CounterType.PLUS_ONE_PLUS_ONE ->
                    "Can't have +1/+1 counters put on it";
            case CantBeSacrificedEffect ignored -> "Can't be sacrificed";
            case CantBecomeSuspectedEffect ignored -> "Can't become suspected";
            case ProtectionFromPermanentsMatchingEffect protection -> formatPermanentQuality(protection);
            default -> null;
        };
    }

    private String formatProtection(ProtectionGrantingEffect protection) {
        if (protection.protectsFromEverything()) {
            return "Protection from everything";
        }
        if (protection.protectionFromMulticolored()) {
            return "Protection from multicolored";
        }
        if (protection.protectionFromColorless()) {
            return "Protection from colorless";
        }
        if (!protection.protectionFromPlayers().isEmpty()) {
            return protection instanceof ProtectionFromPlayersEffect players && players.eachOpponent()
                    ? "Protection from each opponent" : "Protection from a player";
        }
        if (protection.protectionFromMonocolored()) {
            return "Protection from monocolored";
        }
        if (!protection.protectionFromColors().isEmpty()) {
            return formatProtectionColors(protection.protectionFromColors());
        }
        if (!protection.protectionFromCardTypes().isEmpty()) {
            return "Protection from " + enumPhrase(protection.protectionFromCardTypes());
        }
        if (!protection.protectionFromSubtypes().isEmpty()) {
            String subtypes = enumPhrase(protection.protectionFromSubtypes());
            return protection.subtypeProtectionRequiresCreatureSource()
                    ? "Protection from " + subtypes + " creatures"
                    : "Protection from " + subtypes;
        }
        if (protection.protectionFromManaValueParity()) {
            return protection.protectionFromFixedManaValueParity() == null
                    ? "Protection from mana values of the chosen quality"
                    : "Protection from " + protection.protectionFromFixedManaValueParity().name().toLowerCase()
                            + " mana values";
        }
        if (protection.protectionFromManaValueAtLeast().isPresent()) {
            return "Protection from mana value "
                    + protection.protectionFromManaValueAtLeast().getAsInt() + " or greater";
        }
        if (protection.protectionFromManaValueAtMost().isPresent()) {
            return "Protection from mana value " + protection.protectionFromManaValueAtMost().getAsInt()
                    + " or less";
        }
        return null;
    }

    private String formatProtectionColors(Set<CardColor> colors) {
        if (colors.size() == CardColor.values().length) {
            return "Protection from each color";
        }
        return "Protection from " + enumPhrase(colors);
    }

    private String formatTargetingRestriction(TargetingRestrictionEffect restriction) {
        if (!restriction.sourceCardTypes().isEmpty()) {
            String types = enumPhrase(restriction.sourceCardTypes());
            return (restriction.opponentOnly() ? "Hexproof from " : "Can't be the target of ")
                    + types + (restriction.opponentOnly() ? "s" : " spells");
        }
        if (restriction.mode() == TargetColorMode.ANY) {
            if (restriction.kind() == TargetingSourceKind.SPELLS) {
                return "Can't be the target of spells";
            }
            if (restriction.kind() == TargetingSourceKind.ABILITIES && restriction.opponentOnly()) {
                return "Abilities your opponents control can't target this permanent";
            }
            return "Can't be targeted by spells or abilities";
        }
        if (restriction.mode() == TargetColorMode.MONOCOLORED) {
            return restriction.opponentOnly() && restriction.kind() == TargetingSourceKind.SPELLS_AND_ABILITIES
                    ? "Hexproof from monocolored"
                    : "Can't be the target of monocolored spells or abilities";
        }
        if (restriction.mode() == TargetColorMode.MULTICOLORED) {
            return restriction.opponentOnly() && restriction.kind() == TargetingSourceKind.SPELLS_AND_ABILITIES
                    ? "Hexproof from multicolored"
                    : "Can't be the target of multicolored spells or abilities";
        }
        String colors = enumPhrase(restriction.colors());
        if (restriction.mode() == TargetColorMode.BLOCKED_COLORS) {
            if (restriction.opponentOnly()) {
                return restriction.kind() == TargetingSourceKind.SPELLS
                        ? "Can't be the target of " + colors + " spells your opponents control"
                        : "Hexproof from " + colors;
            }
            return "Can't be the target of " + colors + " "
                    + (restriction.kind() == TargetingSourceKind.SPELLS
                    ? "spells" : "spells or abilities");
        }
        return "Can't be the target of spells or abilities from non-" + colors + " sources";
    }

    private String enumPhrase(Iterable<? extends Enum<?>> values) {
        List<Enum<?>> ordered = new ArrayList<>();
        for (Enum<?> value : values) {
            ordered.add(value);
        }
        ordered.sort(Comparator.comparingInt(value -> value.ordinal()));
        List<String> words = ordered.stream()
                .map(value -> value.name().toLowerCase(Locale.ROOT).replace('_', ' '))
                .toList();
        if (words.size() <= 1) {
            return words.isEmpty() ? "" : words.getFirst();
        }
        if (words.size() == 2) {
            return words.get(0) + " and " + words.get(1);
        }
        return String.join(", ", words.subList(0, words.size() - 1))
                + ", and " + words.getLast();
    }

    /**
     * "Protection from [quality]" for a quality of supertypes, or of creatures with or without subtype and supertype
     * words ("creatures", "non-Human creatures", "legendary creatures"); {@code null} for any other quality, which has no text here.
     */
    private String formatPermanentQuality(ProtectionFromPermanentsMatchingEffect protection) {
        PermanentPredicate quality = protection.predicate();
        String controlled = protection.opponentsOnly() ? " your opponents control" : "";
        if (quality instanceof PermanentIsCreaturePredicate) {
            return "Protection from creatures" + controlled;
        }
        if (quality instanceof PermanentHasSupertypePredicate supertype) {
            return "Protection from " + supertype.supertype().name().toLowerCase(Locale.ROOT)
                    + (protection.opponentsOnly() ? " permanents" + controlled : "");
        }
        if (!(quality instanceof PermanentAllOfPredicate allOf)
                || allOf.predicates().stream().filter(PermanentIsCreaturePredicate.class::isInstance).count() != 1) {
            return null;
        }
        List<String> words = new ArrayList<>();
        for (PermanentPredicate part : allOf.predicates()) {
            if (part instanceof PermanentIsCreaturePredicate) {
                continue;
            }
            String word = switch (part) {
                case PermanentHasSupertypePredicate p -> p.supertype().name().toLowerCase(Locale.ROOT);
                case PermanentHasSubtypePredicate p -> formatSubtype(p.subtype());
                case PermanentNotPredicate(PermanentHasSubtypePredicate p) -> "non-" + formatSubtype(p.subtype());
                default -> null;
            };
            if (word == null) {
                return null;
            }
            words.add(word);
        }
        words.add("creatures");
        return "Protection from " + String.join(" ", words) + controlled;
    }

    private String formatSubtype(CardSubtype subtype) {
        String[] words = subtype.name().toLowerCase(Locale.ROOT).split("_");
        for (int i = 0; i < words.length; i++) {
            words[i] = Character.toUpperCase(words[i].charAt(0)) + words[i].substring(1);
        }
        return String.join(" ", words);
    }
}
