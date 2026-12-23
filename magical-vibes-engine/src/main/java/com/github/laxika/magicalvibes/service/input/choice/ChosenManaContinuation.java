package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProduction;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.amount.DevotionToColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ReplaceLandManaWithColorEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A player picks the colour of mana a mana ability or effect adds, for the mana colour choices that need no more than
 * the colour: restricted mana (spells only, graveyard or exiled spells only, commander only, kicked costs only, a
 * subtype's spells only), mana with riders (extra +1/+1 counters, commander counters), persistent mana, devotion,
 * Treasure and chosen-player mana, an enchanted land's mana cost, and Hall of Gemstone's "lands produce the chosen
 * color". Each answer adds its mana as its record describes and either asks for the next colour (the prompt is
 * published) or ends the answer, resuming what paused for the mana. One continuation serves them all; the records
 * stay distinct.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenManaContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(
                ChoiceContext.DevotionManaColorChoice.class,
                ChoiceContext.ExiledSpellManaColorChoice.class,
                ChoiceContext.GraveyardManaColorChoice.class,
                ChoiceContext.SpellOnlyManaColorChoice.class,
                ChoiceContext.OutsideStartingDeckSpellManaColorChoice.class,
                ChoiceContext.MulticoloredSpellManaColorChoice.class,
                ChoiceContext.NonHumanCreatureCounterManaColorChoice.class,
                ChoiceContext.CreatureCounterManaColorChoice.class,
                ChoiceContext.CommanderCounterManaColorChoice.class,
                ChoiceContext.SubtypeSpellOrAbilityManaChoice.class,
                ChoiceContext.TreasureManaColorChoice.class,
                ChoiceContext.CommanderManaColorChoice.class,
                ChoiceContext.CommanderIdentityManaColorChoice.class,
                ChoiceContext.EnchantedManaCostChoice.class,
                ChoiceContext.RestrictedManaColorChoice.class,
                ChoiceContext.KickedSpellManaColorChoice.class,
                ChoiceContext.ChosenPlayerManaColorChoice.class,
                ChoiceContext.CreatureAbilityManaColorChoice.class,
                ChoiceContext.PersistentManaDistributionChoice.class,
                ChoiceContext.ManaColorSpellChoice.class,
                ChoiceContext.AllLandsProduceChosenColorChoice.class,
                ChoiceContext.PersistentManaColorChoice.class,
                ChoiceContext.PersistentSpellOnlyManaColorChoice.class);
    }

    /**
     * Refuses an answer that isn't a mana type, or a colour the record's own options exclude: a commander-identity
     * colour outside the commander's colours, an enchanted land's colour its mana cost's next symbol doesn't allow,
     * a distributed colour the distribution doesn't offer.
     */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        ManaColor chosen = ManaColor.valueOf(answer.key());
        boolean offered = switch (context) {
            case ChoiceContext.CommanderIdentityManaColorChoice ctx -> ctx.fixedColorOptions().contains(chosen);
            case ChoiceContext.EnchantedManaCostChoice ctx ->
                    ctx.choices().getFirst().stream().anyMatch(option -> option.color() == chosen);
            case ChoiceContext.PersistentManaDistributionChoice ctx -> ctx.colors().contains(chosen);
            default -> true;
        };
        if (!offered) {
            throw new IllegalArgumentException("Invalid mana color choice: " + answer.key());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return manaChoiceSupport.addingProducedMana(gameData, () -> addChosenMana(gameData, player, context, answer));
    }

    private Epilogue addChosenMana(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String colorName = answer.key();
        return switch (context) {
            case ChoiceContext.DevotionManaColorChoice ctx -> addDevotionMana(gameData, player, colorName, ctx);
            case ChoiceContext.ExiledSpellManaColorChoice ctx -> addExiledSpellMana(gameData, player, colorName, ctx);
            case ChoiceContext.GraveyardManaColorChoice ctx -> addGraveyardMana(gameData, player, colorName, ctx);
            case ChoiceContext.SpellOnlyManaColorChoice ctx -> addSpellOnlyMana(gameData, player, colorName, ctx);
            case ChoiceContext.OutsideStartingDeckSpellManaColorChoice ctx ->
                    addOutsideStartingDeckSpellMana(gameData, player, colorName, ctx);
            case ChoiceContext.MulticoloredSpellManaColorChoice ctx ->
                    addMulticoloredSpellMana(gameData, player, colorName, ctx);
            case ChoiceContext.NonHumanCreatureCounterManaColorChoice ctx ->
                    addNonHumanCreatureCounterMana(gameData, player, colorName, ctx);
            case ChoiceContext.CreatureCounterManaColorChoice ctx ->
                    addCreatureCounterMana(gameData, player, colorName, ctx);
            case ChoiceContext.CommanderCounterManaColorChoice ctx ->
                    addCommanderCounterMana(gameData, player, colorName, ctx);
            case ChoiceContext.SubtypeSpellOrAbilityManaChoice ctx ->
                    addSubtypeSpellOrAbilityMana(gameData, player, colorName, ctx, answer.choice().keys());
            case ChoiceContext.TreasureManaColorChoice ctx -> addTreasureMana(gameData, player, colorName, ctx);
            case ChoiceContext.CommanderManaColorChoice ctx -> addCommanderMana(gameData, player, colorName, ctx);
            case ChoiceContext.CommanderIdentityManaColorChoice ctx ->
                    addCommanderIdentityMana(gameData, player, colorName, ctx);
            case ChoiceContext.EnchantedManaCostChoice ctx ->
                    addEnchantedManaCostMana(gameData, player, colorName, ctx);
            case ChoiceContext.RestrictedManaColorChoice ctx -> addRestrictedMana(gameData, player, colorName, ctx);
            case ChoiceContext.KickedSpellManaColorChoice ctx -> addKickedSpellMana(gameData, player, colorName, ctx);
            case ChoiceContext.ChosenPlayerManaColorChoice ctx -> addChosenPlayerMana(gameData, player, colorName, ctx);
            case ChoiceContext.CreatureAbilityManaColorChoice ctx ->
                    addCreatureAbilityMana(gameData, player, colorName, ctx);
            case ChoiceContext.PersistentManaDistributionChoice ctx ->
                    addDistributedPersistentMana(gameData, player, colorName, ctx);
            case ChoiceContext.ManaColorSpellChoice ctx -> addSubtypeSpellOnlyMana(gameData, player, colorName, ctx);
            case ChoiceContext.AllLandsProduceChosenColorChoice ctx ->
                    makeLandsProduceChosenColor(gameData, colorName, ctx);
            case ChoiceContext.PersistentManaColorChoice ctx -> addPersistentMana(gameData, player, colorName, ctx);
            case ChoiceContext.PersistentSpellOnlyManaColorChoice ctx ->
                    addPersistentSpellOnlyMana(gameData, player, colorName, ctx);
            default -> throw new IllegalStateException("Not a chosen-mana choice: " + context);
        };
    }

    private Epilogue addDevotionMana(GameData gameData, Player player, String colorName,
                                     ChoiceContext.DevotionManaColorChoice ctx) {
        ManaColor manaColor = ManaColor.valueOf(colorName);

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        Permanent source = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        int amount = source == null && !ctx.sourcePlanar()
                ? 0
                : amountEvaluationService.evaluate(gameData,
                        new DevotionToColor(manaColor),
                        source == null
                                ? AmountContext.forCasting(ctx.playerId())
                                : AmountContext.forManaAbility(source, ctx.playerId())) * ctx.manaMultiplier();
        if (amount > 0) {
            ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
            manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), manaColor);
            manaPool.add(manaColor, amount, ctx.provenance());
        }

        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), amount);
        }

        String manaWord = amount == 1 ? "one" : String.valueOf(amount);
        if (source == null) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase() + " mana."));
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase() + " mana from ",
                    source.getCard(), "."));
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addExiledSpellMana(GameData gameData, Player player, String colorName,
                                        ChoiceContext.ExiledSpellManaColorChoice ctx) {
        ManaColor manaColor = ManaColor.valueOf(colorName);

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        new ManaRestriction.ExiledSpells().applyTo(manaPool, manaColor, 1, ctx.provenance());

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds one "
                + colorName.toLowerCase() + " mana (spells from exile only)."));
        log.info("Game {} - {} adds one {} exile-spell-only mana", gameData.id,
                player.getUsername(), colorName.toLowerCase());

        int remaining = ctx.amount() - 1;
        if (remaining > 0) {
            ChoiceContext.ExiledSpellManaColorChoice nextCtx =
                    new ChoiceContext.ExiledSpellManaColorChoice(ctx.playerId(), ctx.provenance(), remaining);
            List<String> colors = List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN");
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, nextCtx, colors,
                    "Choose a color of mana to add (spells from exile only)."));
            return Epilogue.PUBLISH_STATE;
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addGraveyardMana(GameData gameData, Player player, String colorName,
                                      ChoiceContext.GraveyardManaColorChoice ctx) {
        ManaColor manaColor = ManaColor.valueOf(colorName);

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        new ManaRestriction.GraveyardSpells().applyTo(manaPool, manaColor, ctx.amount(),
                ctx.provenance());

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase()
                        + " mana (graveyard spells only)."));
        log.info("Game {} - {} adds {} {} graveyard-spell-only mana", gameData.id,
                player.getUsername(), manaWord, colorName.toLowerCase());

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Adds spells-only mana of {@code colorName} as {@code ctx} describes: one at a time for "any combination of
     * colors" (asking for the next), else all of it at once, which also completes the parked mana ability of a land
     * tapped for it and resolves the triggered mana abilities that waited for its type (CR 106.12a).
     */
    public Epilogue addSpellOnlyMana(GameData gameData, Player player, String colorName,
                                     ChoiceContext.SpellOnlyManaColorChoice ctx) {
        ManaColor manaColor = ctx.replacementsApplied() ? ManaColor.valueOf(colorName)
                : ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), ManaColor.valueOf(colorName));

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
        if (ctx.anyColorCombination()) {
            new ManaRestriction.Spells().applyTo(manaPool, manaColor, 1, ctx.provenance());

            int remaining = ctx.amount() - 1;
            if (remaining > 0) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, ctx.withAmount(remaining),
                        List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"),
                        "Choose a color of mana to add (spells only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else {
            manaPool.add(new ManaUnit(manaColor, new ManaRestriction.Spells(), ctx.riders(),
                    ctx.provenance(), ManaExpiry.STEP), ctx.amount());
        }

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " "
                + colorName.toLowerCase() + " mana (spells only)."));
        if (!ctx.anyColorCombination()) {
            // A land tapped through Piracy for one of its basic land types' colors: the abilities that read the
            // type it produced waited for this choice (CR 106.12a).
            manaChoiceSupport.resolveProducedManaTriggers(gameData, manaColor);
            // A nonbasic land's own mana ability waited for this choice too: it is tapped for mana now, so the
            // land-tap watchers see it with the type it produced (CR 106.12a).
            PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
            if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
                gameData.pendingRevertableManaActivation = null;
                manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
            }
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addOutsideStartingDeckSpellMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.OutsideStartingDeckSpellManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        if (ctx.anyColorCombination()) {
            new ManaRestriction.NonStartingDeckSpells().applyTo(manaPool, manaColor, 1,
                    ctx.provenance());
            int remaining = ctx.amount() - 1;
            if (remaining > 0) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, ctx.withAmount(remaining),
                        List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"),
                        "Choose a color of mana to add (spells not from your starting deck only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else {
            new ManaRestriction.NonStartingDeckSpells().applyTo(manaPool, manaColor, ctx.amount(),
                    ctx.provenance());
        }

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " "
                + colorName.toLowerCase() + " mana (spells not from their starting deck only)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addMulticoloredSpellMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.MulticoloredSpellManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
        int amount = ctx.anyColorCombination() ? 1 : ctx.amount();
        new ManaRestriction.MulticoloredSpells().applyTo(manaPool, manaColor, amount, ctx.provenance());

        int remaining = ctx.amount() - 1;
        if (ctx.anyColorCombination() && remaining > 0) {
            ChoiceContext.MulticoloredSpellManaColorChoice nextContext = ctx.withAmount(remaining);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, nextContext,
                    List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"),
                    "Choose a color of mana to add (multicolored spells only)."));
            return Epilogue.PUBLISH_STATE;
        }

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " "
                + colorName.toLowerCase() + " mana (multicolored spells only)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addNonHumanCreatureCounterMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.NonHumanCreatureCounterManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        manaPool.add(ManaUnit.of(manaColor, ctx.provenance())
                .withRider(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.NON_HUMAN_CREATURE)), ctx.amount());
        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (gives a non-Human creature spell an additional +1/+1 counter)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addCreatureCounterMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.CreatureCounterManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        manaPool.add(ManaUnit.of(manaColor, ctx.provenance())
                .withRider(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.CREATURE)), ctx.amount());
        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (gives a creature spell an additional +1/+1 counter)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addCommanderCounterMana(GameData gameData, Player player, String colorName,
                                             ChoiceContext.CommanderCounterManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(
                gameData, ctx.playerId(), ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        UUID recipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(recipientId);
        manaPool.add(ManaUnit.of(manaColor, ctx.provenance()).withRider(new ManaRider.CommanderCounters()),
                ctx.amount());
        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " "
                + colorName.toLowerCase() + " mana (commander counter-granting mana)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addSubtypeSpellOrAbilityMana(GameData gameData, Player player, String colorName,
                                                  ChoiceContext.SubtypeSpellOrAbilityManaChoice ctx,
                                                  List<String> options) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosenColor);

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
        int added = ctx.eachManaChosen() ? 1 : ctx.amount();
        ctx.restriction().applyTo(manaPool, manaColor, added, ctx.provenance());

        if (ctx.sourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source != null && ManaChoiceSupport.sourceBecomesProducedColor(source)) {
                CardColor sourceChosenColor = CardColor.valueOf(chosenColor.name());
                gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                        FaceDownVisibility.ref(gameData, source).renderPublic(), null, ctx.playerId(),
                        new BecomeColorsEffect(Set.of(sourceChosenColor)), source.getId(), null, null,
                        Duration.UNTIL_END_OF_TURN, 0));
            }
        }

        String manaWord = added == 1 ? "one" : String.valueOf(added);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (" + ctx.restriction().description() + ")."));

        int remaining = ctx.amount() - added;
        if (remaining > 0) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, ctx.withAmount(remaining), options,
                    "Choose a color of mana to add."));
            return Epilogue.PUBLISH_STATE;
        }

        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addTreasureMana(GameData gameData, Player player, String colorName,
                                     ChoiceContext.TreasureManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        manaPool.add(manaColor, ctx.amount(), ManaProvenance.of(ManaSourceTrait.TREASURE));
        manaChoiceSupport.resolveProducedManaTriggers(gameData, manaColor);
        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana."));
        log.info("Game {} - {} adds {} {} Treasure mana", gameData.id,
                player.getUsername(), manaWord, colorName.toLowerCase());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addCommanderMana(GameData gameData, Player player, String colorName,
                                      ChoiceContext.CommanderManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(
                gameData, ctx.playerId(), ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        new ManaRestriction.CommanderSpells().applyTo(gameData.playerManaPools.get(manaRecipientId), manaColor,
                ctx.amount(), ctx.provenance());

        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (commander only)."));
        log.info("Game {} - {} adds {} {} commander-only mana", gameData.id,
                player.getUsername(), manaWord, colorName.toLowerCase());

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addCommanderIdentityMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.CommanderIdentityManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(
                gameData, ctx.playerId(), ManaColor.valueOf(colorName));

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        manaPool.add(ManaUnit.of(manaColor, ctx.provenance()).withRider(new ManaRider.CommanderCounters()),
                ctx.amount());

        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.playerId())) {
            manaChoiceSupport.completeParkedManaActivation(gameData, parkedActivation, ctx.playerId(), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana."));
        log.info("Game {} - {} adds {} {} commander-entry-counter mana", gameData.id,
                player.getUsername(), manaWord, colorName.toLowerCase());

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addEnchantedManaCostMana(GameData gameData, Player player, String colorName,
                                              ChoiceContext.EnchantedManaCostChoice ctx) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        ManaCost.ManaProductionOption chosenOption = ctx.choices().getFirst().stream()
                .filter(option -> option.color() == chosenColor)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid mana color choice: " + colorName));
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosenColor);

        ManaPool pool = gameData.playerManaPools.get(ctx.playerId());
        int amount = chosenOption.amount();
        pool.add(effectiveColor, amount, ctx.provenance());
        String amountText = amount == 1 ? "one" : String.valueOf(amount);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + amountText + " "
                + effectiveColor.getCode() + "."));

        List<List<ManaCost.ManaProductionOption>> remainingChoices =
                ctx.choices().subList(1, ctx.choices().size());
        if (!remainingChoices.isEmpty()) {
            ChoiceContext.EnchantedManaCostChoice nextContext =
                    new ChoiceContext.EnchantedManaCostChoice(
                            ctx.playerId(), remainingChoices, ctx.provenance());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, nextContext,
                    remainingChoices.getFirst().stream().map(option -> option.color().name()).toList(),
                    "Choose a color of mana to add."));
            return Epilogue.PUBLISH_STATE;
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addRestrictedMana(GameData gameData, Player player, String colorName,
                                       ChoiceContext.RestrictedManaColorChoice ctx) {
        ManaColor manaColor = ctx.replacementsApplied() ? ManaColor.valueOf(colorName)
                : ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), ManaColor.valueOf(colorName));
        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        int amount = ctx.sameColor() ? ctx.amount() : 1;
        manaPool.producing(ManaProduction.withRiders(ctx.riders()),
                () -> ctx.restriction().applyTo(manaPool, manaColor, amount, ctx.provenance()));

        int remaining = ctx.amount() - amount;
        if (remaining > 0) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, ctx.withAmount(remaining),
                    ctx.fixedColorOptions().stream().map(Enum::name).toList(),
                    "Choose a color of mana to add (" + ctx.restriction().description() + ")."));
            return Epilogue.PUBLISH_STATE;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addKickedSpellMana(GameData gameData, Player player, String colorName,
                                        ChoiceContext.KickedSpellManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));
        new ManaRestriction.KickedCosts().applyTo(gameData.playerManaPools.get(ctx.playerId()), manaColor,
                ctx.amount(), ctx.provenance());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addChosenPlayerMana(GameData gameData, Player player, String colorName,
                                         ChoiceContext.ChosenPlayerManaColorChoice ctx) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.sourceControllerId(), chosenColor);

        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;

        ManaPool manaPool = gameData.playerManaPools.get(ctx.recipientPlayerId());
        manaPool.add(manaColor, ctx.amount(), ctx.provenance());
        if (parkedActivation != null && parkedActivation.playerId().equals(ctx.sourceControllerId())) {
            AbilityActivationService.completeParkedManaActivation(gameData, parkedActivation);
        }

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " "
                + colorName.toLowerCase() + " mana."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addCreatureAbilityMana(GameData gameData, Player player, String colorName,
                                            ChoiceContext.CreatureAbilityManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));

        UUID manaRecipientId = ctx.recipientPlayerId() != null ? ctx.recipientPlayerId() : ctx.playerId();
        ManaPool manaPool = gameData.playerManaPools.get(manaRecipientId);
        new ManaRestriction.CreatureAbilities(true).applyTo(manaPool, manaColor, ctx.amount(), ctx.provenance());

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (creature abilities only)."));
        log.info("Game {} - {} adds {} {} creature-ability-only mana", gameData.id,
                player.getUsername(), ctx.amount(), colorName.toLowerCase());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addDistributedPersistentMana(GameData gameData, Player player, String colorName,
                                                  ChoiceContext.PersistentManaDistributionChoice ctx) {
        ManaColor chosen = ManaColor.valueOf(colorName);
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosen);
        // Persistent — doesn't drain at step/phase transitions until end of turn
        gameData.playerManaPools.get(ctx.playerId()).addPersistentMana(manaColor, 1);

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds one "
                + manaColor.name().toLowerCase() + " mana."));
        log.info("Game {} - {} adds one {} mana (persistent until end of turn), {} left to assign",
                gameData.id, player.getUsername(), manaColor, ctx.remaining() - 1);

        int remaining = ctx.remaining() - 1;
        if (remaining > 0) {
            interactionHandlerRegistry.begin(gameData, new ChoiceContext.PersistentManaDistributionChoice(
                    ctx.playerId(), remaining, ctx.colors()).prompt());
            return Epilogue.PUBLISH_STATE;
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addSubtypeSpellOnlyMana(GameData gameData, Player player, String colorName,
                                             ChoiceContext.ManaColorSpellChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(
                gameData, ctx.playerId(), ManaColor.valueOf(colorName));

        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        if (ctx.anyColorCombination()) {
            new ManaRestriction.SubtypeSpellOnly(ctx.subtypes()).applyTo(manaPool, manaColor, 1);

            String subtypeLabel = ctx.subtypes().stream()
                    .map(CardSubtype::getDisplayName)
                    .toList().toString();
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds one "
                    + colorName.toLowerCase() + " mana (" + subtypeLabel + " spells only)."));
            log.info("Game {} - {} adds one {} mana for {} spells only", gameData.id,
                    player.getUsername(), colorName.toLowerCase(), subtypeLabel);

            int remaining = ctx.amount() - 1;
            if (remaining > 0) {
                ChoiceContext.ManaColorSpellChoice nextContext =
                        ChoiceContext.ManaColorSpellChoice.anyColorCombination(
                                ctx.playerId(), remaining, ctx.subtypes());
                List<String> colors = List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN");
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextContext, colors,
                        "Choose a color of mana to add (" + ctx.subtypes() + " spells only)."));
                return Epilogue.PUBLISH_STATE;
            }
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        new ManaRestriction.SubtypeSpellOnly(ctx.subtypes()).applyTo(manaPool, manaColor, ctx.amount());

        String subtypeLabel = ctx.subtypes().stream()
                .map(CardSubtype::getDisplayName)
                .toList()
                .toString();
        String logEntry = player.getUsername() + " adds "
                + (ctx.amount() == 1 ? "one" : ctx.amount()) + " " + colorName.toLowerCase()
                + " mana (" + subtypeLabel + " spells only).";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} adds {} {} mana for {} spells only", gameData.id,
                player.getUsername(), ctx.amount(), colorName.toLowerCase(), subtypeLabel);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Hall of Gemstone: until end of turn, lands tapped for mana produce the chosen color instead of any other
     * color, a floating land-mana replacement on every player.
     */
    private Epilogue makeLandsProduceChosenColor(GameData gameData, String chosenValue,
            ChoiceContext.AllLandsProduceChosenColorChoice ctx) {
        ManaColor color = ManaColor.valueOf(chosenValue);

        gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(ctx.sourceCardName(), ctx.sourcePermanentId(),
                ctx.controllerId(), new ReplaceLandManaWithColorEffect(color).replacing(Set.copyOf(ManaColor.COLORS))
                        .lasting(Duration.UNTIL_END_OF_TURN), null, Duration.UNTIL_END_OF_TURN));

        String playerName = gameData.playerIdToName.get(ctx.playerId());
        gameLogService.append(gameData, GameLog.text(playerName + " chooses "
                + color.name().toLowerCase() + "; lands produce that color this turn."));
        log.info("Game {} - Hall of Gemstone: lands produce {} this turn", gameData.id, color);

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addPersistentMana(GameData gameData, Player player, String colorName,
                                       ChoiceContext.PersistentManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));
        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        manaPool.addPersistentMana(manaColor, ctx.amount());

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addPersistentSpellOnlyMana(
            GameData gameData, Player player, String colorName,
            ChoiceContext.PersistentSpellOnlyManaColorChoice ctx) {
        ManaColor manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(),
                ManaColor.valueOf(colorName));
        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        if (ctx.anyColorCombination()) {
            manaPool.add(new ManaUnit(manaColor, new ManaRestriction.Spells(), Set.of(), ManaProvenance.NONE,
                    ManaExpiry.END_OF_TURN), 1);

            int remaining = ctx.amount() - 1;
            if (remaining > 0) {
                ChoiceContext.PersistentSpellOnlyManaColorChoice nextContext =
                        new ChoiceContext.PersistentSpellOnlyManaColorChoice(
                                ctx.playerId(), remaining, true);
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, nextContext,
                        List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"),
                        "Choose a color of mana to add (spells only)."));
                return Epilogue.PUBLISH_STATE;
            }
        } else {
            manaPool.add(new ManaUnit(manaColor, new ManaRestriction.Spells(), Set.of(), ManaProvenance.NONE,
                    ManaExpiry.END_OF_TURN), ctx.amount());
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord + " "
                + colorName.toLowerCase() + " mana (spells only)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
