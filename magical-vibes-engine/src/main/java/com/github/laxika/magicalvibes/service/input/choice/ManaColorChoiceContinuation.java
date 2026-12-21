package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A player picks the colour of mana a mana ability or effect adds ("add one mana of any color", a filter land's fixed
 * combinations, restricted mana such as flashback-only or creature-spell-only mana, mana with riders). Mana chosen
 * one at a time ("any combination of colors", a fixed combination) asks again until every mana is added; the last
 * pick completes the parked mana ability and resolves the triggered mana abilities that waited for the colour.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ManaColorChoiceContinuation implements ListChoiceContinuation<ChoiceContext.ManaColorChoice> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaAbilityManaSupport manaAbilityManaSupport;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext.ManaColorChoice>> contextTypes() {
        return Set.of(ChoiceContext.ManaColorChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.ManaColorChoice choice, ListAnswer answer) {
        checkChosenColor(gameData, choice, answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ManaColorChoice choice, ListAnswer answer) {
        return addChosenMana(gameData, player, choice, answer.key());
    }

    /**
     * What the source of the mana of {@code ctx} is (CR 106.3): what {@code ManaAbilityManaSupport.provenanceOf} says
     * of the permanent {@code ctx} names, or what {@code ctx} noted of its source as it was built when it names none or
     * that permanent has left the battlefield.
     */
    private ManaProvenance manaColorChoiceProvenance(GameData gameData, ChoiceContext.ManaColorChoice ctx) {
        ManaProvenance source = manaAbilityManaSupport.provenanceOf(gameData, ctx.sourcePermanentId());
        return source != null ? source : ctx.provenance();
    }

    /**
     * The multiplier a "tap a permanent for mana" replacement (Mana Reflection) applies to each mana
     * of a fixed-color combination: the combination is chosen once and every chosen mana is
     * produced that many times.
     */
    private int fixedColorPickMultiplier(GameData gameData, ChoiceContext.ManaColorChoice ctx) {
        if (ctx.sourcePermanentId() == null) {
            return 1;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (source == null || !source.isTapped()) {
            return 1;
        }
        return gameQueryService.manaProductionMultiplier(gameData, ctx.playerId(), source);
    }

    /**
     * Refuses {@code colorName} for {@code ctx} when it isn't a mana type, isn't one of a fixed combination's colours,
     * or (after the colour-changing replacements) repeats a colour a "different colors" pick already took. Changes
     * nothing.
     */
    public void checkChosenColor(GameData gameData, ChoiceContext.ManaColorChoice ctx, String colorName) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        if (ctx.fixedColorOptions() != null && !ctx.fixedColorOptions().contains(chosenColor)) {
            throw new IllegalArgumentException("Invalid mana color choice: " + colorName);
        }
        ManaColor manaColor = ctx.replacementsApplied()
                ? chosenColor : ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosenColor);

        if (ctx.differentColors() && !ctx.fixedColorOptions().contains(manaColor)) {
            throw new IllegalArgumentException("The chosen mana color must differ from previous choices");
        }
    }

    /**
     * Adds the mana {@code ctx} describes in the checked colour {@code colorName} to its recipient's pool, with the
     * restriction, riders and provenance {@code ctx} names, and asks for the next colour while picks remain (the
     * prompt is published) or ends the answer.
     */
    public Epilogue addChosenMana(GameData gameData, Player player, ChoiceContext.ManaColorChoice ctx,
                                  String colorName) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        ManaColor manaColor = ctx.replacementsApplied()
                ? chosenColor : ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosenColor);

        // Consumed unconditionally so a park can never outlive the prompt it was made for; only the
        // ordinary-pool branch below can actually complete it (see PendingManaActivation).
        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
        int amount = ctx.amount();
        if (ctx.abilityOnly() && ctx.fixedColorOptions() != null) {
            new ManaRestriction.CreatureAbilities().applyTo(manaPool, manaColor, 1, manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase()
                    + " mana (creature abilities only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds one {} creature-ability-only mana", gameData.id,
                    player.getUsername(), colorName.toLowerCase());

            int remaining = amount - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder().amount(remaining).build();
                List<String> colors = ctx.fixedColorOptions().stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors,
                        "Choose a color of mana to add (creature abilities only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else if (ctx.creatureSpellOrAbilityOnly()) {
            // "Any combination of colors" means each mana gets its own color choice.
            new ManaRestriction.CreatureSpellsOrAbilities(true).applyTo(manaPool, manaColor, 1,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase()
                    + " mana (creature spells or creature abilities only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds one {} creature-spell-or-ability mana", gameData.id,
                    player.getUsername(), colorName.toLowerCase());

            int remaining = amount - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder().amount(remaining).build();
                List<String> colors = List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN");
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors,
                        "Choose a color of mana to add (creature spells or creature abilities only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else if (ctx.flashbackOnly()) {
            // "Any combination of colors" — add 1 mana of the chosen color per choice
            new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(manaPool, manaColor, 1,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase() + " mana (flashback only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds one {} flashback-only mana", gameData.id, player.getUsername(), colorName.toLowerCase());

            // If more mana to choose, prompt again for the next color
            int remaining = amount - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder().amount(remaining).build();
                List<String> colors = List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN");
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors, "Choose a color of mana to add (flashback only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else if (ctx.grantsRiot()) {
            manaPool.add(ManaUnit.of(manaColor, manaColorChoiceProvenance(gameData, ctx))
                    .withRider(new ManaRider.Riot()), 1);
            if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
                manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), 1);
            }

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase()
                    + " mana (grants riot if spent on a creature spell).";
            gameLogService.append(gameData, GameLog.text(logEntry));

            int remaining = amount - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder().amount(remaining).build();
                List<String> colors = ctx.fixedColorOptions().stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors, "Choose a color of mana to add."));
                return Epilogue.PUBLISH_STATE;
            }
        } else if (ctx.creatureSpellOnly() && ctx.fixedColorOptions() != null) {
            new ManaRestriction.CreatureSpells().applyTo(manaPool, manaColor, 1, manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase()
                    + " mana (creature spells only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds one {} creature-spell-only mana (color combination)",
                    gameData.id, player.getUsername(), colorName.toLowerCase());

            int remaining = amount - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder().amount(remaining).build();
                List<String> colors = ctx.fixedColorOptions().stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors,
                        "Choose a color of mana to add (creature spells only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else if (ctx.fixedColorOptions() != null) {
            // Filter lands ("Add {R}{R}, {R}{G}, or {G}{G}") — each mana is chosen individually from
            // the fixed color list; add one and re-prompt until all picks have been made.
            int pick = fixedColorPickMultiplier(gameData, ctx);
            if (ctx.planeswalkerSpellOnly()) {
                new ManaRestriction.SubtypeOrPlaneswalkerSpells().applyTo(manaPool, manaColor, 1,
                        manaColorChoiceProvenance(gameData, ctx));
            } else {
                manaPool.add(manaColor, pick, producedManaProvenance(gameData, ctx));
            }

            String logEntry = player.getUsername() + " adds one " + colorName.toLowerCase() + " mana.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds one {} mana (fixed color combination)", gameData.id, player.getUsername(), colorName.toLowerCase());

            int remaining = amount - 1;
            if (remaining > 0) {
                List<ManaColor> nextColors = ctx.differentColors()
                        ? ctx.fixedColorOptions().stream().filter(color -> color != manaColor).toList()
                        : ctx.fixedColorOptions();
                ChoiceContext.ManaColorChoice nextCtx = ctx.toBuilder()
                        .amount(remaining).fixedColorOptions(nextColors).build();
                List<String> colors = nextColors.stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextCtx, colors, "Choose a color of mana to add."));
                return Epilogue.PUBLISH_STATE;
            }
            if (!ctx.planeswalkerSpellOnly()) {
                manaChoiceSupport.resolveProducedManaTriggers(gameData, manaColor);
            }
        } else if (ctx.creatureSpellManaValueAtLeastFourOrXOnly()) {
            new ManaRestriction.CreatureSpellsManaValueAtLeastFourOrX().applyTo(manaPool, manaColor, amount,
                    manaColorChoiceProvenance(gameData, ctx));
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                    + (amount == 1 ? "one" : String.valueOf(amount)) + " "
                    + colorName.toLowerCase() + " mana (qualifying creature spells only)."));
        } else if (ctx.manaValueAtLeastFour()) {
            new ManaRestriction.ManaValueAtLeastFourSpells().applyTo(manaPool, manaColor, amount,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase() + " mana (spells with mana value 4 or greater only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} mana (mana value 4 or greater only)",
                    gameData.id, player.getUsername(), amount, colorName.toLowerCase());
        } else if (ctx.planeswalkerSpellOnly()) {
            new ManaRestriction.SubtypeOrPlaneswalkerSpells().applyTo(manaPool, manaColor, amount,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase() + " mana (planeswalker spells only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} planeswalker-spell-only mana", gameData.id,
                    player.getUsername(), amount, colorName.toLowerCase());
        } else if (ctx.restrictedToCreatureSubtype() != null) {
            manaPool.add(new ManaUnit(manaColor, new ManaRestriction.SubtypeCreatureSpells(
                            ctx.restrictedToCreatureSubtype()),
                    ctx.grantsUncounterable() ? Set.of(new ManaRider.CantBeCountered(false)) : Set.of(),
                    manaColorChoiceProvenance(gameData, ctx), ManaExpiry.STEP), amount);
        } else if (ctx.creatureSpellOnly()) {
            new ManaRestriction.CreatureSpells().applyTo(manaPool, manaColor, amount,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase() + " mana (creature spells only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} creature-spell-only mana", gameData.id, player.getUsername(), amount, colorName.toLowerCase());
        } else if (ctx.grantsAdditionalPlusOneCounter()) {
            manaPool.add(ManaUnit.of(manaColor, manaColorChoiceProvenance(gameData, ctx))
                    .withRider(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.MULTICOLORED_CREATURE)), amount);
            if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
                manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), amount);
            }

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase()
                    + " mana (gives a multicolored creature spell an additional +1/+1 counter).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} counter-granting mana", gameData.id, player.getUsername(), amount, colorName.toLowerCase());
        } else if (ctx.instantSorceryOnly()) {
            new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY)).applyTo(manaPool, manaColor,
                    amount, manaColorChoiceProvenance(gameData, ctx));
        } else if (ctx.abilityOnly()) {
            new ManaRestriction.Abilities().applyTo(manaPool, manaColor, amount, manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase() + " mana (activated abilities only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} activated-ability-only mana", gameData.id,
                    player.getUsername(), amount, colorName.toLowerCase());
        } else if (ctx.artifactSpellOrAbilityOnly()) {
            new ManaRestriction.ArtifactSpells().applyTo(manaPool, manaColor, amount,
                    manaColorChoiceProvenance(gameData, ctx));

            String logEntry = player.getUsername() + " adds " + (amount == 1 ? "one" : String.valueOf(amount))
                    + " " + colorName.toLowerCase() + " mana (artifact spells or abilities only).";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} artifact-only mana", gameData.id, player.getUsername(), amount, colorName.toLowerCase());
        } else {
            manaPool.add(ManaUnit.of(manaColor, producedManaProvenance(gameData, ctx)).withRiders(ctx.riders()),
                    amount);
            manaChoiceSupport.resolveProducedManaTriggers(gameData, manaColor);
            // The mana this activation owed has now landed, so the parked snapshot can become a
            // real revertable entry — this is what lets "cancel casting" untap a Birds of Paradise.
            if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
                manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), amount);
            }
        }

        if (ctx.sourcePermanentId() != null && chosenColor != ManaColor.COLORLESS) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source != null && ManaChoiceSupport.sourceBecomesProducedColor(source)) {
                CardColor sourceChosenColor = CardColor.valueOf(chosenColor.name());
                gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                        FaceDownVisibility.ref(gameData, source).renderPublic(), null, ctx.playerId(),
                        new BecomeColorsEffect(Set.of(sourceChosenColor)), source.getId(), null, null,
                        Duration.UNTIL_END_OF_TURN, 0));
            }
        }

        if (!ctx.flashbackOnly() && ctx.fixedColorOptions() == null
                && !ctx.creatureSpellOnly() && !ctx.creatureSpellOrAbilityOnly()
                && !ctx.grantsAdditionalPlusOneCounter()
                && !ctx.grantsRiot()
                && !ctx.abilityOnly() && !ctx.artifactSpellOrAbilityOnly()
                && !ctx.planeswalkerSpellOnly()) {
            String manaWord = amount == 1 ? "one" : String.valueOf(amount);
            String logEntry = player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase() + " mana.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} adds {} {} mana", gameData.id, player.getUsername(), manaWord, colorName.toLowerCase());
        }

        // Resume any remaining effects of the spell/ability that paused for this mana-color choice
        // (e.g. Manamorphose: "Add two mana in any combination of colors. Draw a card.").
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * The provenance of ordinary mana a mana ability adds through {@code ctx}: what its source is
     * ({@link #manaColorChoiceProvenance}) and the source a spell-cast trigger watches (the source itself when it
     * tracks one, or when it is an artifact).
     */
    private ManaProvenance producedManaProvenance(GameData gameData, ChoiceContext.ManaColorChoice ctx) {
        ManaProvenance provenance = manaColorChoiceProvenance(gameData, ctx);
        if (ctx.sourcePermanentId() == null) {
            return provenance;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (ctx.tracksSourceForSpellCastTriggers()
                || source != null && gameQueryService.isArtifact(gameData, source)) {
            provenance = provenance.withSpellCastTriggerSource(ctx.sourcePermanentId());
        }
        return provenance;
    }
}
