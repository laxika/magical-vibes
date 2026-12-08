package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantProtectionFromOpponentCreaturesUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromNonSubtypeCreaturesEffect;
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

/**
 * Projects final engine ability state into stable, human-readable wire views. Raw
 * {@link CardEffect} implementations deliberately stay inside the engine.
 */
@Component
public class GrantedAbilityViewFactory {

    public List<GrantedAbilityView> create(
            GameData gameData,
            Permanent permanent,
            GameQueryService.StaticBonus bonus,
            List<GrantedEffectAttribution> attributions,
            boolean cantBeBlockedThisTurn) {
        List<GrantedAbilityView> result = new ArrayList<>();
        Set<CardColor> protectionCoveredByAttributedEffects = EnumSet.noneOf(CardColor.class);

        Map<CardEffect, List<String>> sourcesByEffect = new IdentityHashMap<>();
        for (GrantedEffectAttribution attribution : attributions) {
            sourcesByEffect.computeIfAbsent(attribution.effect(), ignored -> new ArrayList<>())
                    .add(attribution.sourceName());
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
            List<String> sources = sourcesByEffect.get(effect);
            if (sources == null || sources.isEmpty()) {
                result.add(new GrantedAbilityView(text, null));
            } else {
                for (String source : sources) {
                    result.add(new GrantedAbilityView(text, source));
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
            result.add(new GrantedAbilityView(text, attribution.sourceName()));
        }

        Set<CardColor> printedProtection = printedProtectionColors(gameData, permanent);
        Set<CardColor> remainingProtection = EnumSet.noneOf(CardColor.class);
        remainingProtection.addAll(bonus.protectionColors());
        remainingProtection.removeAll(printedProtection);
        remainingProtection.removeAll(protectionCoveredByAttributedEffects);

        CardColor chosenProtection = chosenProtectionColor(permanent);
        if (chosenProtection != null && remainingProtection.remove(chosenProtection)) {
            result.add(new GrantedAbilityView(
                    formatProtectionColors(Set.of(chosenProtection)),
                    FaceDownVisibility.ref(gameData, permanent).renderPublic()));
        }
        if (!remainingProtection.isEmpty()) {
            result.add(new GrantedAbilityView(formatProtectionColors(remainingProtection), null));
        }
        if (cantBeBlockedThisTurn) {
            result.add(new GrantedAbilityView("Can't be blocked", null));
        }
        if (permanent.getCard().getStaticEffects().stream()
                .anyMatch(ProtectionFromChosenPlayerEffect.class::isInstance)
                && !gameData.removesOwnStaticAbility(permanent.getId(), ProtectionFromChosenPlayerEffect.class)
                && !bonus.losesAllAbilities()) {
            result.add(new GrantedAbilityView("Protection from the chosen player", null));
        }

        // Multiple sources may grant the same final ability. Keep their separate source rows,
        // but collapse exact duplicates caused by repeated query paths.
        Map<String, GrantedAbilityView> distinct = new LinkedHashMap<>();
        for (GrantedAbilityView view : result) {
            distinct.putIfAbsent(view.text() + "\u0000" + view.sourceName(), view);
        }
        return List.copyOf(distinct.values());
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

    String format(CardEffect effect) {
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
            case ProtectionFromNonSubtypeCreaturesEffect protection ->
                    "Protection from non-" + formatSubtype(protection.subtype()) + " creatures";
            case GrantProtectionFromOpponentCreaturesUntilEndOfTurnEffect ignored ->
                    "Protection from creatures your opponents control";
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
            if (restriction.kind() == TargetingSourceKind.SPELLS_AND_ABILITIES
                    && restriction.opponentOnly() && restriction.hexproofLike()) {
                return "Hexproof";
            }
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

    private String formatSubtype(CardSubtype subtype) {
        String[] words = subtype.name().toLowerCase(Locale.ROOT).split("_");
        for (int i = 0; i < words.length; i++) {
            words[i] = Character.toUpperCase(words[i].charAt(0)) + words[i].substring(1);
        }
        return String.join(" ", words);
    }
}
