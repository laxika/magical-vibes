package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Opens the colour prompt an {@link AwardAnyColorManaEffect} needs and registers whatever rider its
 * {@link ManaSpendRestriction} carries. Shared by the mana-ability path in
 * {@code ActivatedAbilityExecutionService} and the stack handler, so the spend restrictions are
 * expressed once instead of once per call site.
 */
public final class AnyColorManaChoiceSupport {

    private AnyColorManaChoiceSupport() {
    }

    /**
     * Prompts {@code playerId} for the colour(s) of {@code amount} mana a card's ability makes outside the
     * battlefield ({@code sourceCard}); see the full overload.
     */
    public static boolean beginColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                           GameQueryService gameQueryService,
                                           GameData gameData,
                                           UUID playerId,
                                           AwardAnyColorManaEffect effect,
                                           int amount,
                                           boolean fromCreature,
                                           CardSubtype chosenSubtype,
                                           Card sourceCard) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount,
                fromCreature, chosenSubtype, sourceCard, null, null, false, false, null, false, false);
    }

    /**
     * Prompts for the colour(s) of mana a triggered mana ability adds for {@code recipientPlayerId}, asked ahead of any
     * open prompt ({@link #beginTriggeredManaChoice}); see the full {@code beginColorChoice} overload.
     */
    public static boolean beginTriggeredManaColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                                        GameQueryService gameQueryService,
                                                        GameData gameData,
                                                        UUID playerId,
                                                        AwardAnyColorManaEffect effect,
                                                        int amount,
                                                        UUID recipientPlayerId,
                                                        boolean fromSnowSource) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount,
                false, null, null, null, recipientPlayerId, fromSnowSource, false, null, false, false, true);
    }

    /**
     * Prompts {@code playerId} for the colour(s) of {@code amount} mana. The colours of a card exiled or imprinted
     * with the source are read through {@code gameQueryService}, so a colour an effect gives cards outside the
     * battlefield counts (Painter's Servant, CR 613.1e).
     *
     * @param amount        the already-evaluated, multiplier-applied mana count
     * @param fromCreature  whether the producing source is a creature (creature-mana tracking)
     * @param chosenSubtype the creature type chosen as the source permanent entered, for the
     *                      {@code CHOSEN_SUBTYPE_*} restrictions; {@code null} elsewhere
     * @return {@code false} when nothing was prompted — no mana to add, or a chosen-subtype form
     *         whose source never got a type
     */
    public static boolean beginColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                           GameQueryService gameQueryService,
                                           GameData gameData, UUID playerId,
                                           AwardAnyColorManaEffect effect, int amount,
                                           boolean fromCreature, CardSubtype chosenSubtype,
                                           Card sourceCard, UUID sourcePermanentId,
                                           UUID recipientPlayerId, boolean fromSnowSource,
                                           boolean fromCaveSource, Set<CardColor> sourceColors,
                                           boolean fromTreasureSource, boolean fromDesertSource) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount,
                fromCreature, chosenSubtype, sourceCard, sourcePermanentId, recipientPlayerId, fromSnowSource,
                fromCaveSource, sourceColors, fromTreasureSource, fromDesertSource, false);
    }

    /**
     * The full {@code beginColorChoice}; {@code triggeredManaAbility} asks the prompt ahead of any open one
     * ({@link #beginTriggeredManaChoice}) instead of queueing it ({@link #beginOrQueueChoice}).
     */
    private static boolean beginColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                            GameQueryService gameQueryService,
                                            GameData gameData, UUID playerId,
                                            AwardAnyColorManaEffect effect, int amount,
                                            boolean fromCreature, CardSubtype chosenSubtype,
                                            Card sourceCard, UUID sourcePermanentId,
                                            UUID recipientPlayerId, boolean fromSnowSource,
                                            boolean fromCaveSource, Set<CardColor> sourceColors,
                                            boolean fromTreasureSource, boolean fromDesertSource,
                                            boolean triggeredManaAbility) {
        if (amount <= 0) {
            return false;
        }
        ChoiceContext choiceContext =
                choiceContext(gameQueryService, gameData, playerId, effect, amount, fromCreature, chosenSubtype,
                        sourceCard, sourcePermanentId, sourceColors);
        if (choiceContext == null) {
            return false;
        }
        if (isNonTreasureArtifactSource(sourceCard)
                && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withArtifactSource(true);
        }
        if (sourcePermanentId != null) {
            if (choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
                choiceContext = manaColorChoice.withSourcePermanentId(sourcePermanentId);
            } else if (choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
                choiceContext = subtypeChoice.withSourcePermanentId(sourcePermanentId);
            }
        }
        if (effect.sourceBecomesProducedColorUntilEndOfTurn()) {
            if (choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
                choiceContext = manaColorChoice.withSourcePermanentId(sourcePermanentId);
            } else if (choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
                choiceContext = subtypeChoice.withSourcePermanentId(sourcePermanentId);
            }
        }
        if (recipientPlayerId != null) {
            if (choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
                choiceContext = manaColorChoice.withRecipientPlayerId(recipientPlayerId);
            } else if (choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
                choiceContext = subtypeChoice.withRecipientPlayerId(recipientPlayerId);
            } else if (choiceContext instanceof ChoiceContext.CreatureAbilityManaColorChoice creatureAbilityChoice) {
                choiceContext = creatureAbilityChoice.withRecipientPlayerId(recipientPlayerId);
            } else if (choiceContext instanceof ChoiceContext.SpellOnlyManaColorChoice spellOnlyChoice) {
                choiceContext = spellOnlyChoice.withRecipientPlayerId(recipientPlayerId);
            } else if (choiceContext instanceof ChoiceContext.MulticoloredSpellManaColorChoice multicoloredChoice) {
                choiceContext = multicoloredChoice.withRecipientPlayerId(recipientPlayerId);
            } else if (choiceContext instanceof ChoiceContext.CommanderCounterManaColorChoice commanderChoice) {
                choiceContext = commanderChoice.withRecipientPlayerId(recipientPlayerId);
            }
        }
        if (fromSnowSource && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withSnowSource(true);
        } else if (fromSnowSource
                && choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
            choiceContext = subtypeChoice.withSnowSource(true);
        } else if (fromSnowSource
                && choiceContext instanceof ChoiceContext.MulticoloredSpellManaColorChoice multicoloredChoice) {
            choiceContext = multicoloredChoice.withSnowSource(true);
        }
        if (fromTreasureSource && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withTreasureSource(true);
        }
        if (fromCaveSource && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withCaveSource(true);
        } else if (fromCaveSource
                && choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
            choiceContext = subtypeChoice.withCaveSource(true);
        } else if (fromCaveSource
                    && choiceContext instanceof ChoiceContext.MulticoloredSpellManaColorChoice multicoloredChoice) {
            choiceContext = multicoloredChoice.withCaveSource(true);
        }
        ManaProvenance sourceProvenance = ManaProvenance.NONE
                .withIf(fromSnowSource, ManaSourceTrait.SNOW)
                .withIf(fromCaveSource, ManaSourceTrait.CAVE)
                .withIf(fromDesertSource, ManaSourceTrait.DESERT)
                .withIf(fromCreature, ManaSourceTrait.CREATURE)
                .withIf(isNonTreasureArtifactSource(sourceCard), ManaSourceTrait.ARTIFACT)
                .withIf(fromTreasureSource, ManaSourceTrait.TREASURE);
        if (choiceContext instanceof ChoiceContext.KickedSpellManaColorChoice kickedChoice) {
            choiceContext = new ChoiceContext.KickedSpellManaColorChoice(kickedChoice.playerId(),
                    kickedChoice.amount(), sourceProvenance);
        } else if (choiceContext instanceof ChoiceContext.CreatureAbilityManaColorChoice creatureAbilityChoice) {
            choiceContext = creatureAbilityChoice.withProvenance(sourceProvenance);
        }
        if (fromDesertSource && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withDesertSource(true);
        } else if (fromDesertSource
                && choiceContext instanceof ChoiceContext.SubtypeSpellOrAbilityManaChoice subtypeChoice) {
            choiceContext = subtypeChoice.withDesertSource(true);
        } else if (fromDesertSource
                && choiceContext instanceof ChoiceContext.MulticoloredSpellManaColorChoice multicoloredChoice) {
            choiceContext = multicoloredChoice.withDesertSource(true);
        }
        if (effect.tracksProducingSourceForSpellCastTriggers()
                && choiceContext instanceof ChoiceContext.ManaColorChoice manaColorChoice) {
            choiceContext = manaColorChoice.withSourceTracking();
        }
        List<ManaColor> allowedColors = switch (effect.restriction()) {
            case IMPRINTED_CARD_COLORS, EXILED_CARD_COLORS, SOURCE_PERMANENT_COLORS, GRAVEYARD_CARD_COLORS ->
                    objectColors(gameQueryService, gameData, playerId, effect.restriction(), sourceCard,
                            sourcePermanentId, sourceColors);
            case CREATURE_COLORS_ABILITIES -> sourcePermanentColors(sourceColors);
            case CHOSEN_COLORS -> chosenPermanentColors(gameData, sourcePermanentId);
            case COMMANDER_COLOR_IDENTITY, COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS ->
                    ManaProductionSupport.commanderColorIdentity(gameData, playerId);
            default -> effect.allowedColors();
        };
        if (allowedColors.isEmpty()) {
            return false;
        }
        if (allowedColors.size() == 1
                && (effect.restriction().readsObjectColors()
                || effect.restriction() == ManaSpendRestriction.CHOSEN_COLORS
                || effect.restriction() == ManaSpendRestriction.CREATURE_COLORS_ABILITIES
                || effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY
                || effect.restriction() == ManaSpendRestriction.KICKED_SPELLS
                || effect.restriction() == ManaSpendRestriction.CREATURE_ABILITIES
                || effect.usesCommanderColorIdentity())) {
            UUID manaRecipientId = recipientPlayerId != null ? recipientPlayerId : playerId;
            ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
            ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, playerId, allowedColors.get(0));
            ManaProvenance provenance = ManaProvenance.NONE
                    .withIf(fromSnowSource, ManaSourceTrait.SNOW)
                    .withIf(fromCaveSource, ManaSourceTrait.CAVE)
                    .withIf(fromDesertSource, ManaSourceTrait.DESERT)
                    .withIf(fromCreature, ManaSourceTrait.CREATURE)
                    .withIf(isNonTreasureArtifactSource(sourceCard), ManaSourceTrait.ARTIFACT)
                    .withIf(fromTreasureSource, ManaSourceTrait.TREASURE);
            if (effect.tracksProducingSourceForSpellCastTriggers() && sourcePermanentId != null) {
                provenance = provenance.withSpellCastTriggerSource(sourcePermanentId);
            }
            if (effect.restriction() == ManaSpendRestriction.CREATURE_COLORS_ABILITIES
                    || effect.restriction() == ManaSpendRestriction.CREATURE_ABILITIES) {
                new ManaRestriction.CreatureAbilities(effect.restriction() == ManaSpendRestriction.CREATURE_ABILITIES)
                        .applyTo(manaPool, effectiveColor, amount, provenance);
            } else if (effect.restriction() == ManaSpendRestriction.KICKED_SPELLS) {
                new ManaRestriction.KickedCosts().applyTo(manaPool, effectiveColor, amount, provenance);
            } else if (effect.restriction() == ManaSpendRestriction.COMMANDER_ONLY) {
                new ManaRestriction.CommanderSpells().applyTo(manaPool, effectiveColor, amount, provenance);
            } else if (effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS) {
                manaPool.add(effectiveColor, amount, provenance);
                manaPool.addRider(effectiveColor, amount, new ManaRider.CommanderCounters());
            } else {
                manaPool.add(effectiveColor, amount, provenance);
                if (effect.grantsCommanderCounter()) {
                    manaPool.addRider(effectiveColor, amount, new ManaRider.CommanderCounters());
                }
            }
            return false;
        }
        PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(
                playerId, null, null, choiceContext,
                allowedColors.stream().map(Enum::name).toList(), prompt(effect.restriction()));
        if (effect.restriction() == ManaSpendRestriction.INSTANT_SORCERY_COPY) {
            // Every unit of the chosen mana carries the instant/sorcery copy rider (CR 106.6a).
            gameData.markPendingCopyRiderManaChoice(sourcePermanentId, ManaCopyRider.INSTANT_OR_SORCERY_SPELL, amount);
        }
        if (triggeredManaAbility) {
            beginTriggeredManaChoice(interactionHandlerRegistry, gameData, choice);
        } else {
            beginOrQueueChoice(interactionHandlerRegistry, gameData, choice);
        }
        return true;
    }

    private static boolean isNonTreasureArtifactSource(Card sourceCard) {
        return sourceCard != null
                && sourceCard.hasType(CardType.ARTIFACT)
                && !sourceCard.getSubtypes().contains(CardSubtype.TREASURE);
    }

    /**
     * Opens the colour prompt now, or queues it behind the active interaction. A prompt opened by
     * a mana ability activated while that interaction asks for mana nests instead (CR 605.3a).
     */
    public static void beginOrQueueChoice(InteractionHandlerRegistry registry, GameData gameData,
                                           PendingInteraction.ColorChoice choice) {
        if (gameData.interaction.isAwaitingInput() && !gameData.interaction.nestsNewPrompt()) {
            gameData.pendingInteractions.addLast(choice);
        } else {
            registry.begin(gameData, choice);
        }
    }

    /**
     * Opens the colour prompt of a triggered mana ability at once, ahead of any open prompt, which waits for it: the
     * ability resolves immediately after the mana ability that triggered it, so its mana can pay for the spell or
     * cost that mana ability was activated for (CR 605.4a). A prompt queued behind the payment would add the mana only
     * after the payment was over.
     */
    public static void beginTriggeredManaChoice(InteractionHandlerRegistry registry, GameData gameData,
                                                PendingInteraction.ColorChoice choice) {
        registry.beginAhead(gameData, choice);
    }

    private static ChoiceContext choiceContext(GameQueryService gameQueryService,
                                               GameData gameData,
                                               UUID playerId,
                                               AwardAnyColorManaEffect effect,
                                               int amount,
                                               boolean fromCreature,
                                               CardSubtype chosenSubtype,
                                               Card sourceCard,
                                               UUID sourcePermanentId,
                                               Set<CardColor> sourceColors) {
        if (effect.grantsAdditionalPlusOneCounterToCreature()) {
            return new ChoiceContext.CreatureCounterManaColorChoice(playerId, fromCreature, amount);
        }
        if (effect.grantsAdditionalPlusOneCounterToNonHuman()) {
            return new ChoiceContext.NonHumanCreatureCounterManaColorChoice(playerId, fromCreature, amount);
        }
        if (effect.grantsCommanderCounter()) {
            return new ChoiceContext.CommanderCounterManaColorChoice(playerId, amount);
        }
        if (effect.differentColors()) {
            ChoiceContext.ManaColorChoice choice = ChoiceContext.ManaColorChoice.differentColors(
                    playerId, fromCreature, amount, effect.allowedColors());
            if (effect.restriction() == ManaSpendRestriction.PLANESWALKER_SPELLS) {
                choice = choice.withPlaneswalkerSpellOnly();
            }
            return effect.grantsAdditionalPlusOneCounter() ? choice.withAdditionalPlusOneCounter() : choice;
        }
        if (effect.anyColorCombination()) {
            if (effect.restriction() == ManaSpendRestriction.SUBTYPE_SPELL
                    && !effect.spellOnlySubtypes().isEmpty()) {
                return ChoiceContext.ManaColorSpellChoice.anyColorCombination(
                        playerId, amount, effect.spellOnlySubtypes());
            }
            if (effect.restriction() == ManaSpendRestriction.SUBTYPE_SPELL_OR_ABILITY) {
                return ChoiceContext.SubtypeSpellOrAbilityManaChoice.anyCombination(playerId, amount,
                        subtypeSpellOrAbilityRestriction(effect, effect.subtype()), fromCreature);
            }
            if (effect.restriction() == ManaSpendRestriction.CREATURE_SPELL_ONLY) {
                return ChoiceContext.ManaColorChoice.creatureSpellOnlyColorCombination(
                        playerId, fromCreature, amount, effect.allowedColors());
            }
            if (effect.restriction() == ManaSpendRestriction.SPELL_ONLY) {
                return new ChoiceContext.SpellOnlyManaColorChoice(
                        playerId, fromCreature, amount, true);
            }
            if (effect.restriction() == ManaSpendRestriction.OUTSIDE_STARTING_DECK_SPELL_ONLY) {
                return new ChoiceContext.OutsideStartingDeckSpellManaColorChoice(
                        playerId, fromCreature, amount, true);
            }
            if (effect.restriction() == ManaSpendRestriction.MULTICOLORED_SPELLS) {
                return new ChoiceContext.MulticoloredSpellManaColorChoice(
                        playerId, fromCreature, amount, true);
            }
            ChoiceContext.ManaColorChoice choice = ChoiceContext.ManaColorChoice.fixedColorCombination(
                    playerId, fromCreature, amount, effect.allowedColors());
            if (effect.restriction() == ManaSpendRestriction.PLANESWALKER_SPELLS) {
                choice = choice.withPlaneswalkerSpellOnly();
            }
            return effect.grantsAdditionalPlusOneCounter() ? choice.withAdditionalPlusOneCounter() : choice;
        }

        if (effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS) {
            return new ChoiceContext.CommanderIdentityManaColorChoice(
                    playerId, amount, ManaProductionSupport.commanderColorIdentity(gameData, playerId));
        }

        ChoiceContext choice = switch (effect.restriction()) {
            case NONE, INSTANT_SORCERY_COPY -> effect.restriction() == ManaSpendRestriction.NONE
                    && sourceCard != null
                    && sourceCard.getSubtypes().contains(CardSubtype.TREASURE)
                    ? new ChoiceContext.TreasureManaColorChoice(playerId, amount)
                    : new ChoiceContext.ManaColorChoice(playerId, fromCreature, amount);
            case COMMANDER_ONLY -> new ChoiceContext.CommanderManaColorChoice(playerId, fromCreature, amount);
            case COMMANDER_COLOR_IDENTITY -> ChoiceContext.ManaColorChoice.fixedColorCombination(
                    playerId, fromCreature, amount,
                    ManaProductionSupport.commanderColorIdentity(gameData, playerId));
            case COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS ->
                    new ChoiceContext.CommanderIdentityManaColorChoice(
                            playerId, amount, ManaProductionSupport.commanderColorIdentity(gameData, playerId));
            case SPELL_ONLY ->
                    new ChoiceContext.SpellOnlyManaColorChoice(playerId, fromCreature, amount, false);
            case OUTSIDE_STARTING_DECK_SPELL_ONLY ->
                    new ChoiceContext.OutsideStartingDeckSpellManaColorChoice(
                            playerId, fromCreature, amount, false);
            case MULTICOLORED_SPELLS ->
                    new ChoiceContext.MulticoloredSpellManaColorChoice(playerId, fromCreature, amount, false);
            case ABILITIES -> ChoiceContext.ManaColorChoice.abilityOnly(playerId, amount);
            case IMPRINTED_CARD_COLORS, EXILED_CARD_COLORS, SOURCE_PERMANENT_COLORS, GRAVEYARD_CARD_COLORS -> {
                List<ManaColor> colors = objectColors(gameQueryService, gameData, playerId, effect.restriction(),
                        sourceCard, sourcePermanentId, sourceColors);
                yield colors.isEmpty()
                        ? null
                        : ChoiceContext.ManaColorChoice.fixedColorCombination(
                                playerId, fromCreature, amount, colors);
            }
            case CHOSEN_COLORS -> {
                List<ManaColor> colors = chosenPermanentColors(gameData, sourcePermanentId);
                yield colors.isEmpty()
                        ? null
                        : ChoiceContext.ManaColorChoice.fixedColorCombination(
                                playerId, fromCreature, amount, colors);
            }
            case LEGENDARY_SPELLS ->
                    new ChoiceContext.RestrictedManaColorChoice(playerId, amount, fromCreature,
                            effect.allowedColors(), new ManaRestriction.LegendarySpells());
            case LEGENDARY_SPELLS_UNCOUNTERABLE ->
                    new ChoiceContext.RestrictedManaColorChoice(playerId, amount, fromCreature,
                            effect.allowedColors(), new ManaRestriction.LegendarySpellsUncounterable());
            case INSTANT_SORCERY_ONLY -> ChoiceContext.ManaColorChoice.instantSorceryOnly(playerId, amount);
            case INSTANT_SORCERY_OR_SUBTYPES ->
                    new ChoiceContext.RestrictedManaColorChoice(playerId, amount, fromCreature,
                            effect.allowedColors(), new ManaRestriction.InstantSorceryOrSubtypes(
                            Set.of(CardSubtype.DEMON, CardSubtype.SPIRIT)), true);
            case ARTIFACT_SPELLS_OR_ABILITIES ->
                    ChoiceContext.ManaColorChoice.artifactSpellOrAbilityOnly(playerId, amount);
            case FLASHBACK_ONLY ->
                    new ChoiceContext.ManaColorChoice(playerId, fromCreature, amount, null, true);
            case EXILED_SPELL_ONLY ->
                    new ChoiceContext.ExiledSpellManaColorChoice(playerId, fromCreature, amount);
            case GRAVEYARD_SPELL_ONLY ->
                    new ChoiceContext.GraveyardManaColorChoice(playerId, fromCreature, amount);
            case DEVOID_SPELL ->
                    new ChoiceContext.RestrictedManaColorChoice(playerId, amount, fromCreature,
                            effect.allowedColors(), new ManaRestriction.DevoidSpells());
            case CREATURE_SPELL_ONLY -> ChoiceContext.ManaColorChoice.creatureSpellOnly(playerId, fromCreature, amount);
            case CREATURE_OR_ENCHANTMENT_SPELL_ONLY ->
                    throw new IllegalArgumentException("Use the two-color mana effect for this restriction");
            case SUBTYPE_CREATURE_SPELL ->
                    new ChoiceContext.ManaColorChoice(playerId, fromCreature, amount, effect.subtype());
            case CREATURE_SPELLS_OR_ABILITIES ->
                    ChoiceContext.ManaColorChoice.creatureSpellOrAbilityOnly(playerId, amount);
            case CREATURE_COLORS_ABILITIES ->
                    ChoiceContext.ManaColorChoice.creatureAbilityOnly(
                            playerId, fromCreature, amount, sourcePermanentColors(sourceColors));
            case CREATURE_ABILITIES ->
                    new ChoiceContext.CreatureAbilityManaColorChoice(playerId, amount, effect.allowedColors());
            case MOUNT_OR_VEHICLE_SPELL ->
                    new ChoiceContext.ManaColorSpellChoice(
                            playerId, amount, Set.of(CardSubtype.MOUNT, CardSubtype.VEHICLE));
            case PLANESWALKER_SPELLS ->
                    ChoiceContext.ManaColorChoice.planeswalkerSpellOnly(playerId, amount);
            case SUBTYPE_SPELL -> effect.spellOnlySubtypes().isEmpty()
                    ? new ChoiceContext.ManaColorSpellChoice(playerId, amount, Set.of(effect.subtype()))
                    : new ChoiceContext.ManaColorSpellChoice(playerId, amount, effect.spellOnlySubtypes());
            case CHOSEN_SUBTYPE_CREATURE -> chosenSubtype == null
                    ? null
                    : new ChoiceContext.ManaColorChoice(playerId, fromCreature, amount, chosenSubtype);
            case CHOSEN_SUBTYPE_SPELL -> chosenSubtype == null
                    ? null
                    : new ChoiceContext.ManaColorSpellChoice(playerId, amount, Set.of(chosenSubtype));
            case CHOSEN_SUBTYPE_CREATURE_UNCOUNTERABLE -> chosenSubtype == null
                    ? null
                    : ChoiceContext.ManaColorChoice.chosenSubtypeCreatureUncounterable(playerId, amount, chosenSubtype);
            case CHOSEN_SUBTYPE_SPELL_OR_ABILITY -> chosenSubtype == null
                    ? null
                    : ChoiceContext.SubtypeSpellOrAbilityManaChoice.anyCombination(playerId, amount,
                            subtypeSpellOrAbilityRestriction(effect, chosenSubtype), fromCreature);
            case CHOSEN_SUBTYPE_CREATURE_SOURCE_SPELL_OR_ABILITY -> chosenSubtype == null
                    ? null
                    : ChoiceContext.SubtypeSpellOrAbilityManaChoice.anyCombination(playerId, amount,
                            new ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities(chosenSubtype), fromCreature);
            case SUBTYPE_SPELL_OR_ABILITY ->
                    effect.spellOnlySubtypes().isEmpty()
                            ? ChoiceContext.SubtypeSpellOrAbilityManaChoice.oneColor(playerId, amount,
                            subtypeSpellOrAbilityRestriction(effect, effect.subtype()), fromCreature)
                            : ChoiceContext.SubtypeSpellOrAbilityManaChoice.anyCombination(playerId, amount,
                            subtypeSpellOrAbilityRestriction(effect, effect.subtype()), fromCreature);
            case MANA_VALUE_AT_LEAST_FOUR ->
                    ChoiceContext.ManaColorChoice.manaValueAtLeastFour(playerId, amount);
            case CREATURE_SPELL_MANA_VALUE_AT_LEAST_FOUR_OR_X ->
                    ChoiceContext.ManaColorChoice.creatureSpellManaValueAtLeastFourOrXOnly(playerId, amount);
            case PARTY_SPELL_OR_ABILITY -> ChoiceContext.SubtypeSpellOrAbilityManaChoice.anyCombination(playerId,
                    amount, new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE,
                            CardSubtype.WARRIOR, CardSubtype.WIZARD), false), fromCreature);
            case KICKED_SPELLS -> new ChoiceContext.KickedSpellManaColorChoice(playerId, amount);
        };
        return effect.grantsAdditionalPlusOneCounter() && choice instanceof ChoiceContext.ManaColorChoice manaChoice
                ? manaChoice.withAdditionalPlusOneCounter() : choice;
    }

    /**
     * The "spells or abilities of" restriction of {@code effect}'s mana: for its listed subtypes, else for {@code
     * subtype}, judging abilities of sources in any zone when the effect's wording names a "source".
     */
    private static ManaRestriction subtypeSpellOrAbilityRestriction(AwardAnyColorManaEffect effect,
                                                                    CardSubtype subtype) {
        return new ManaRestriction.SubtypeSpellsOrAbilities(
                effect.spellOnlySubtypes().isEmpty() ? Set.of(subtype) : effect.spellOnlySubtypes(),
                effect.abilitiesOfSourcesInAnyZone());
    }

    /**
     * The colours {@code effect}, an "add one mana of any of [these objects'] colors" ({@link
     * ManaSpendRestriction#readsObjectColors()}), could add now from {@code source}, which {@code playerId} controls:
     * none when the objects have no colour, so the ability adds no mana (CR 106.5); {@code null} for an effect whose
     * colour isn't read off objects. Read by the potential-mana model and the land-mana replacement count, so they
     * see the colours the ability resolves with.
     */
    public static List<ManaColor> objectColors(GameQueryService gameQueryService, GameData gameData, UUID playerId,
                                               AwardAnyColorManaEffect effect, Permanent source) {
        if (!effect.restriction().readsObjectColors()) {
            return null;
        }
        return objectColors(gameQueryService, gameData, playerId, effect.restriction(), source.getCard(),
                source.getId(), gameQueryService.getEffectiveColors(gameData, source));
    }

    private static List<ManaColor> objectColors(GameQueryService gameQueryService, GameData gameData, UUID playerId,
                                                ManaSpendRestriction restriction, Card sourceCard,
                                                UUID sourcePermanentId, Set<CardColor> sourceColors) {
        return switch (restriction) {
            case IMPRINTED_CARD_COLORS -> imprintedCardColors(gameQueryService, gameData, sourceCard);
            case EXILED_CARD_COLORS -> exiledCardColors(gameQueryService, gameData, sourcePermanentId, sourceCard);
            case SOURCE_PERMANENT_COLORS -> sourcePermanentColors(sourceColors);
            case GRAVEYARD_CARD_COLORS -> graveyardCardColors(gameQueryService, gameData, playerId);
            default -> List.of();
        };
    }

    /** The colours among the cards in {@code playerId}'s graveyard, as effects make them there (CR 613.1e). */
    private static List<ManaColor> graveyardCardColors(GameQueryService gameQueryService, GameData gameData,
                                                       UUID playerId) {
        List<Set<CardColor>> cardColors = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .map(card -> gameQueryService.getEffectiveCardColors(gameData, card))
                .toList();
        return ManaColor.COLORS.stream()
                .filter(color -> cardColors.stream().anyMatch(colors -> colors.contains(CardColor.valueOf(color.name()))))
                .toList();
    }

    private static List<ManaColor> imprintedCardColors(GameQueryService gameQueryService, GameData gameData,
                                                       Card sourceCard) {
        if (sourceCard == null) {
            return List.of();
        }
        Card imprintedCard = gameData.getImprintedCard(sourceCard);
        if (imprintedCard == null || gameData.findExiledCard(imprintedCard.getId()) == null) {
            return List.of();
        }
        Set<CardColor> colors = gameQueryService.getEffectiveCardColors(gameData, imprintedCard);
        return ManaColor.COLORS.stream()
                .filter(color -> colors.contains(CardColor.valueOf(color.name())))
                .toList();
    }

    /**
     * The colors among the cards exiled with {@code sourcePermanentId} by an ability of the copy effect supplying
     * {@code sourceCard}'s abilities (CR 607.1, 707.7).
     */
    private static List<ManaColor> exiledCardColors(GameQueryService gameQueryService, GameData gameData,
                                                    UUID sourcePermanentId, Card sourceCard) {
        if (sourcePermanentId == null) {
            return List.of();
        }
        List<Set<CardColor>> exiledColors = gameData.getCardsExiledWith(sourcePermanentId, sourceCard).stream()
                .map(card -> gameQueryService.getEffectiveCardColors(gameData, card))
                .toList();
        return ManaColor.COLORS.stream()
                .filter(color -> exiledColors.stream().anyMatch(colors -> colors.contains(CardColor.valueOf(color.name()))))
                .toList();
    }

    private static List<ManaColor> sourcePermanentColors(Set<CardColor> sourceColors) {
        if (sourceColors == null || sourceColors.isEmpty()) {
            return List.of();
        }
        return ManaColor.COLORS.stream()
                .filter(color -> sourceColors.contains(CardColor.valueOf(color.name())))
                .toList();
    }

    private static List<ManaColor> chosenPermanentColors(GameData gameData, UUID sourcePermanentId) {
        if (sourcePermanentId == null) {
            return List.of();
        }
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getId().equals(sourcePermanentId))
                .findFirst()
                .map(permanent -> ManaColor.COLORS.stream()
                        .filter(color -> permanent.getChosenColors().contains(CardColor.valueOf(color.name())))
                        .toList())
                .orElseGet(List::of);
    }

    private static List<ManaColor> commanderColorIdentity(GameData gameData, UUID playerId) {
        List<Card> commandZone = gameData.playerCommandZones.getOrDefault(playerId, List.of());
        return ManaColor.COLORS.stream()
                .filter(color -> commandZone.stream().anyMatch(card -> card.getColorIdentity()
                        .contains(CardColor.valueOf(color.name()))))
                .toList();
    }

    private static String prompt(ManaSpendRestriction restriction) {
        return switch (restriction) {
            case COMMANDER_COLOR_IDENTITY -> "Choose a color in your commander's color identity.";
            case LEGENDARY_SPELLS -> "Choose a color of mana to add (legendary spells only).";
            case LEGENDARY_SPELLS_UNCOUNTERABLE ->
                    "Choose a color of mana to add (legendary spells only, and that spell can't be countered).";
            case SPELL_ONLY -> "Choose a color of mana to add (spells only).";
            case MULTICOLORED_SPELLS -> "Choose a color of mana to add (multicolored spells only).";
            case ABILITIES -> "Choose a color of mana to add (activated abilities only).";
            case EXILED_CARD_COLORS -> "Choose a color among the exiled cards' colors.";
            case INSTANT_SORCERY_ONLY -> "Choose a color of mana to add (instant and sorcery spells only).";
            case INSTANT_SORCERY_OR_SUBTYPES ->
                    "Choose a color of mana to add (instant, sorcery, Demon, and Spirit spells only).";
            case ARTIFACT_SPELLS_OR_ABILITIES -> "Choose a color of mana to add (artifact spells or artifact abilities only).";
            case CREATURE_SPELLS_OR_ABILITIES -> "Choose a color of mana to add (creature spells or creature abilities only).";
            case CREATURE_COLORS_ABILITIES -> "Choose a color of mana to add (creature abilities only).";
            case CREATURE_ABILITIES -> "Choose a color of mana to add (creature abilities only).";
            case FLASHBACK_ONLY -> "Choose a color of mana to add (flashback only).";
            case EXILED_SPELL_ONLY -> "Choose a color of mana to add (spells from exile only).";
            case GRAVEYARD_SPELL_ONLY -> "Choose a color of mana to add (graveyard spells only).";
            case OUTSIDE_STARTING_DECK_SPELL_ONLY ->
                    "Choose a color of mana to add (spells not from your starting deck only).";
            case DEVOID_SPELL -> "Choose a color of mana to add (spells with devoid only).";
            case CHOSEN_SUBTYPE_SPELL -> "Choose a color of mana to add (spells of the chosen type only).";
            case MANA_VALUE_AT_LEAST_FOUR -> "Choose a color of mana to add (spells with mana value 4 or greater only).";
            case CREATURE_SPELL_MANA_VALUE_AT_LEAST_FOUR_OR_X ->
                    "Choose a color of mana to add (qualifying creature spells only).";
            case SOURCE_PERMANENT_COLORS -> "Choose a color of mana to add from this creature's colors.";
            case GRAVEYARD_CARD_COLORS -> "Choose a color of a card in your graveyard.";
            case CHOSEN_COLORS -> "Choose a color of mana to add from this land's chosen colors.";
            case PLANESWALKER_SPELLS -> "Choose a color of mana to add (planeswalker spells only).";
            case KICKED_SPELLS -> "Choose a color of mana to add (kicked spells only).";
            default -> "Choose a color of mana to add.";
        };
    }
}
