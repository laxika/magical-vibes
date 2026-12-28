package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.HashSet;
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
                                           CardSubtype chosenSubtype,
                                           Card sourceCard) {
        ManaProvenance provenance = ManaProvenance.NONE
                .withIf(isNonTreasureArtifactSource(sourceCard), ManaSourceTrait.ARTIFACT);
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount, 1,
                provenance, ScopedChoices.NONE.withSubtype(chosenSubtype), sourceCard, null, null, null, false);
    }

    /**
     * Prompts for the colour(s) of mana a triggered mana ability adds for {@code recipientPlayerId}, asked ahead of any
     * open prompt ({@link #beginTriggeredManaChoice}); see the full {@code beginColorChoice} overload.
     *
     * @param provenance what the ability's source is (CR 106.3), as {@code ManaAbilityManaSupport.provenanceOf}
     *                   describes it
     */
    public static boolean beginTriggeredManaColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                                        GameQueryService gameQueryService,
                                                        GameData gameData,
                                                        UUID playerId,
                                                        AwardAnyColorManaEffect effect,
                                                        int amount,
                                                        UUID recipientPlayerId,
                                                        ManaProvenance provenance) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount, 1,
                provenance, ScopedChoices.NONE, null, null, recipientPlayerId, null, true);
    }

    /**
     * Prompts {@code playerId} for the colour(s) of {@code amount} mana. The colours of a card exiled or imprinted
     * with the source are read through {@code gameQueryService}, so a colour an effect gives cards outside the
     * battlefield counts (Painter's Servant, CR 613.1e).
     *
     * @param amount        the already-evaluated, multiplier-applied mana count
     * @param provenance    what the ability's source is (CR 106.3), as {@code ManaAbilityManaSupport.provenanceOf}
     *                      describes it; the mana records it, and a creature source makes creature mana
     * @param sourceChoices what the source permanent chose for the ability's {@link LinkedScope} (its own abilities, or
     *                      those gained with it), read by the {@code CHOSEN_SUBTYPE_*} and {@code CHOSEN_COLORS}
     *                      restrictions; {@link ScopedChoices#NONE} elsewhere, and when the choice is undefined for the
     *                      ability (CR 607.5a)
     * @return {@code false} when nothing was prompted — no mana to add, or a chosen-subtype form
     *         whose source never got a type
     */
    public static boolean beginColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                           GameQueryService gameQueryService,
                                           GameData gameData, UUID playerId,
                                           AwardAnyColorManaEffect effect, int amount,
                                           ManaProvenance provenance, ScopedChoices sourceChoices,
                                           Card sourceCard, UUID sourcePermanentId,
                                           UUID recipientPlayerId, Set<CardColor> sourceColors) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount, 1,
                provenance, sourceChoices, sourceCard, sourcePermanentId, recipientPlayerId, sourceColors, false);
    }

    /**
     * As {@code beginColorChoice} for the mana ability of {@code source}, whose mana a "tap a permanent for mana"
     * replacement makes {@code manaMultiplier} times as much (Mana Reflection): colors chosen one at a time are chosen
     * for the {@code amount} mana the ability adds, each then added that many times.
     */
    public static boolean beginManaAbilityColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                                      GameQueryService gameQueryService,
                                                      GameData gameData, UUID playerId,
                                                      AwardAnyColorManaEffect effect, int amount, int manaMultiplier,
                                                      ManaProvenance provenance, ScopedChoices sourceChoices,
                                                      Permanent source, Set<CardColor> sourceColors) {
        return beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId, effect, amount,
                manaMultiplier, provenance, sourceChoices, source.getCard(), source.getId(), null, sourceColors, false);
    }

    /**
     * The full {@code beginColorChoice}; {@code triggeredManaAbility} asks the prompt ahead of any open one
     * ({@link #beginTriggeredManaChoice}) instead of queueing it ({@link #beginOrQueueChoice}).
     */
    private static boolean beginColorChoice(InteractionHandlerRegistry interactionHandlerRegistry,
                                            GameQueryService gameQueryService,
                                            GameData gameData, UUID playerId,
                                            AwardAnyColorManaEffect effect, int unmultipliedAmount,
                                            int manaMultiplier,
                                            ManaProvenance provenance, ScopedChoices sourceChoices,
                                            Card sourceCard, UUID sourcePermanentId,
                                            UUID recipientPlayerId, Set<CardColor> sourceColors,
                                            boolean triggeredManaAbility) {
        if (unmultipliedAmount <= 0 || !typeChosenIfRead(effect, sourceChoices)) {
            return false;
        }
        List<ManaColor> colors = colorsToChoose(gameQueryService, gameData, playerId, effect, sourceChoices, sourceCard,
                sourcePermanentId, sourceColors);
        if (colors.isEmpty()) {
            return false;
        }
        ChoiceContext.ManaColorChoice choice = ChoiceContext.ManaColorChoice.builder()
                .playerId(playerId).recipientPlayerId(recipientPlayerId)
                .amount(unmultipliedAmount).manaMultiplier(manaMultiplier)
                .oneAtATime(effect.anyColorCombination() || effect.differentColors())
                .differentColors(effect.differentColors())
                .restriction(restriction(effect, sourceChoices)).riders(riders(effect))
                .provenance(provenance).sourcePermanentId(sourcePermanentId)
                .tracksSourceForSpellCastTriggers(effect.tracksProducingSourceForSpellCastTriggers())
                .build();
        if (colors.size() == 1) {
            choice.addTo(gameData.playerManaPools.get(choice.recipientPlayerId()),
                    ManaProductionSupport.effectiveColor(gameData, playerId, colors.getFirst()),
                    unmultipliedAmount * manaMultiplier,
                    choice.tracksSourceForSpellCastTriggers() && sourcePermanentId != null
                            ? provenance.withSpellCastTriggerSource(sourcePermanentId) : provenance);
            return false;
        }
        PendingInteraction.ColorChoice prompt = new PendingInteraction.ColorChoice(
                playerId, null, null, choice,
                colors.stream().map(Enum::name).toList(), prompt(effect.restriction()));
        if (triggeredManaAbility) {
            beginTriggeredManaChoice(interactionHandlerRegistry, gameData, prompt);
        } else {
            beginOrQueueChoice(interactionHandlerRegistry, gameData, prompt);
        }
        return true;
    }

    private static List<ManaColor> colorsToChoose(GameQueryService gameQueryService, GameData gameData, UUID playerId,
                                                  AwardAnyColorManaEffect effect, ScopedChoices sourceChoices,
                                                  Card sourceCard, UUID sourcePermanentId,
                                                  Set<CardColor> sourceColors) {
        return switch (effect.restriction()) {
            case IMPRINTED_CARD_COLORS, EXILED_CARD_COLORS, SOURCE_PERMANENT_COLORS, GRAVEYARD_CARD_COLORS ->
                    objectColors(gameQueryService, gameData, playerId, effect.restriction(), sourceCard,
                            sourcePermanentId, sourceColors);
            case CREATURE_COLORS_ABILITIES -> sourcePermanentColors(sourceColors);
            case CHOSEN_COLORS -> chosenColors(sourceChoices);
            case COMMANDER_COLOR_IDENTITY, COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS ->
                    ManaProductionSupport.commanderColorIdentity(gameData, playerId);
            default -> effect.allowedColors();
        };
    }

    /**
     * The colors {@code playerId} could choose from for the mana {@code effect} of {@code source}'s ability adds now,
     * {@code sourceChoices} what the source chose for the ability: none when it would add no mana. Without a game
     * ({@code gameData} and {@code source} {@code null}), those that don't depend on one.
     */
    public static List<ManaColor> colorsToChoose(GameQueryService gameQueryService, GameData gameData, UUID playerId,
                                                 AwardAnyColorManaEffect effect, ScopedChoices sourceChoices,
                                                 Permanent source) {
        if (!typeChosenIfRead(effect, sourceChoices)) {
            return List.of();
        }
        boolean readsSourceColors = effect.restriction() == ManaSpendRestriction.SOURCE_PERMANENT_COLORS
                || effect.restriction() == ManaSpendRestriction.CREATURE_COLORS_ABILITIES;
        boolean readsGame = readsSourceColors || effect.restriction().readsObjectColors()
                || effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY
                || effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS;
        if (readsGame && (gameData == null || source == null)) {
            return List.of();
        }
        return colorsToChoose(gameQueryService, gameData, playerId, effect, sourceChoices,
                source == null ? null : source.getCard(), source == null ? null : source.getId(),
                readsSourceColors ? gameQueryService.getEffectiveColors(gameData, source) : null);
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

    /** Whether the source chose the creature type {@code effect}'s restriction reads, if it reads one (CR 607.5a). */
    public static boolean typeChosenIfRead(AwardAnyColorManaEffect effect, ScopedChoices sourceChoices) {
        return switch (effect.restriction()) {
            case CHOSEN_SUBTYPE_CREATURE, CHOSEN_SUBTYPE_SPELL, CHOSEN_SUBTYPE_CREATURE_UNCOUNTERABLE,
                 CHOSEN_SUBTYPE_SPELL_OR_ABILITY, CHOSEN_SUBTYPE_CREATURE_SOURCE_SPELL_OR_ABILITY ->
                    sourceChoices.subtype() != null;
            default -> true;
        };
    }

    /**
     * What {@code effect}'s mana can be spent on, or {@code null} for anything.
     *
     * @param sourceChoices what the source chose for the ability, whose creature type the {@code CHOSEN_SUBTYPE_*}
     *                      restrictions name
     */
    public static ManaRestriction restriction(AwardAnyColorManaEffect effect, ScopedChoices sourceChoices) {
        CardSubtype chosenSubtype = sourceChoices.subtype();
        Set<CardSubtype> chosenSubtypes = chosenSubtype == null ? Set.of() : Set.of(chosenSubtype);
        return switch (effect.restriction()) {
            case NONE, INSTANT_SORCERY_COPY, COMMANDER_COLOR_IDENTITY, COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS,
                 IMPRINTED_CARD_COLORS, EXILED_CARD_COLORS, SOURCE_PERMANENT_COLORS, GRAVEYARD_CARD_COLORS,
                 CHOSEN_COLORS -> null;
            case COMMANDER_ONLY -> new ManaRestriction.CommanderSpells();
            case SPELL_ONLY -> new ManaRestriction.Spells();
            case OUTSIDE_STARTING_DECK_SPELL_ONLY -> new ManaRestriction.NonStartingDeckSpells();
            case MULTICOLORED_SPELLS -> new ManaRestriction.MulticoloredSpells();
            case ABILITIES -> new ManaRestriction.Abilities();
            case LEGENDARY_SPELLS -> new ManaRestriction.LegendarySpells();
            case LEGENDARY_SPELLS_UNCOUNTERABLE -> new ManaRestriction.LegendarySpellsUncounterable();
            case INSTANT_SORCERY_ONLY -> new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY));
            case INSTANT_SORCERY_OR_SUBTYPES -> new ManaRestriction.InstantSorceryOrSubtypes(
                    Set.of(CardSubtype.DEMON, CardSubtype.SPIRIT));
            case ARTIFACT_SPELLS_OR_ABILITIES -> new ManaRestriction.ArtifactSpells();
            case FLASHBACK_ONLY -> new ManaRestriction.FlashbackSpellsFromGraveyard();
            case EXILED_SPELL_ONLY -> new ManaRestriction.ExiledSpells();
            case GRAVEYARD_SPELL_ONLY -> new ManaRestriction.GraveyardSpells();
            case DEVOID_SPELL -> new ManaRestriction.DevoidSpells();
            case CREATURE_SPELL_ONLY -> new ManaRestriction.CreatureSpells();
            case CREATURE_SPELLS_OR_ABILITIES -> new ManaRestriction.CreatureSpellsOrAbilities(true);
            case CREATURE_COLORS_ABILITIES -> new ManaRestriction.CreatureAbilities();
            case CREATURE_ABILITIES -> new ManaRestriction.CreatureAbilities(true);
            case MOUNT_OR_VEHICLE_SPELL ->
                    new ManaRestriction.SubtypeSpellOnly(Set.of(CardSubtype.MOUNT, CardSubtype.VEHICLE));
            case PLANESWALKER_SPELLS -> new ManaRestriction.SubtypeOrPlaneswalkerSpells();
            case MANA_VALUE_AT_LEAST_FOUR -> new ManaRestriction.ManaValueAtLeastFourSpells();
            case CREATURE_SPELL_MANA_VALUE_AT_LEAST_FOUR_OR_X ->
                    new ManaRestriction.CreatureSpellsManaValueAtLeastFourOrX();
            case KICKED_SPELLS -> new ManaRestriction.KickedCosts();
            case SUBTYPE_CREATURE_SPELL -> new ManaRestriction.SubtypeCreatureSpells(effect.subtype());
            case CHOSEN_SUBTYPE_CREATURE, CHOSEN_SUBTYPE_CREATURE_UNCOUNTERABLE ->
                    new ManaRestriction.SubtypeCreatureSpells(chosenSubtype);
            case SUBTYPE_SPELL -> new ManaRestriction.SubtypeSpellOnly(printedSubtypes(effect));
            case CHOSEN_SUBTYPE_SPELL -> new ManaRestriction.SubtypeSpellOnly(chosenSubtypes);
            case SUBTYPE_SPELL_OR_ABILITY -> new ManaRestriction.SubtypeSpellsOrAbilities(printedSubtypes(effect),
                    effect.abilitiesOfSourcesInAnyZone());
            case CHOSEN_SUBTYPE_SPELL_OR_ABILITY -> new ManaRestriction.SubtypeSpellsOrAbilities(
                    chosenSubtypes, effect.abilitiesOfSourcesInAnyZone());
            case CHOSEN_SUBTYPE_CREATURE_SOURCE_SPELL_OR_ABILITY ->
                    new ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities(chosenSubtype);
            case PARTY_SPELL_OR_ABILITY -> new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC,
                    CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false);
        };
    }

    private static Set<CardSubtype> printedSubtypes(AwardAnyColorManaEffect effect) {
        return effect.spellOnlySubtypes().isEmpty() ? Set.of(effect.subtype()) : effect.spellOnlySubtypes();
    }

    /** What every unit of {@code effect}'s mana does for the spell it is spent on (CR 106.6). */
    public static Set<ManaRider> riders(AwardAnyColorManaEffect effect) {
        Set<ManaRider> riders = new HashSet<>();
        if (effect.restriction() == ManaSpendRestriction.INSTANT_SORCERY_COPY) {
            riders.add(new ManaRider.Copy(ManaCopyRider.INSTANT_OR_SORCERY_SPELL));
        }
        if (effect.restriction() == ManaSpendRestriction.CHOSEN_SUBTYPE_CREATURE_UNCOUNTERABLE) {
            riders.add(new ManaRider.CantBeCountered(false));
        }
        if (effect.grantsCommanderCounter()
                || effect.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY_WITH_ENTRY_COUNTERS) {
            riders.add(new ManaRider.CommanderCounters());
        }
        if (effect.grantsAdditionalPlusOneCounter()) {
            riders.add(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.MULTICOLORED_CREATURE));
        }
        if (effect.grantsAdditionalPlusOneCounterToNonHuman()) {
            riders.add(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.NON_HUMAN_CREATURE));
        }
        if (effect.grantsAdditionalPlusOneCounterToCreature()) {
            riders.add(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.CREATURE));
        }
        return riders;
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

    /** The mana colors of the colors the source chose for the ability's scope (CR 607.5a: none when undefined). */
    private static List<ManaColor> chosenColors(ScopedChoices sourceChoices) {
        return ManaColor.COLORS.stream()
                .filter(color -> sourceChoices.colors().contains(CardColor.valueOf(color.name())))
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
