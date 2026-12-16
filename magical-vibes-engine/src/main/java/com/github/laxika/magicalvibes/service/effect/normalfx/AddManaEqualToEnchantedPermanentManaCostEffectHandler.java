package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AddManaEqualToEnchantedPermanentManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AddManaEqualToEnchantedPermanentManaCostEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AddManaEqualToEnchantedPermanentManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent aura = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (aura == null) {
            aura = entry.getSourcePermanentSnapshot();
        }

        Permanent enchanted = aura == null || aura.getAttachedTo() == null
                ? entry.getAttachedPermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) {
            enchanted = entry.getAttachedPermanentSnapshot();
        }
        boolean fromMilledCost = ((AddManaEqualToEnchantedPermanentManaCostEffect) effect)
                .coloredSymbolsOfMilledCostCards();
        List<List<ManaCost.ManaProductionOption>> choices;
        if (fromMilledCost) {
            // "For each colored mana symbol ..., add one mana of that color": a monocolored hybrid symbol ({2/W}) is a
            // white symbol, so its generic half adds nothing (CR 107.4e).
            choices = entry.getCardsMilledAsActivationCost().stream()
                    .map(gameData::manaCostOf)
                    .filter(java.util.Objects::nonNull)
                    .flatMap(cost -> cost.getManaProductionChoices().stream())
                    .filter(choice -> !isSingleGenericMana(choice))
                    .map(choice -> choice.size() > 1
                            ? choice.stream().filter(option -> option.color() != ManaColor.COLORLESS).toList()
                            : choice)
                    .filter(choice -> !choice.isEmpty())
                    .toList();
        } else {
            if (enchanted == null || enchanted.isFaceDown()) {
                return;
            }
            ManaCost enchantedCost = gameData.manaCostOf(enchanted.getCard(), enchanted.getOriginalCard() != null
                    ? enchanted.getOriginalCard().getId() : enchanted.getCard().getId());
            if (enchantedCost == null) {
                return;
            }
            choices = enchantedCost.getManaProductionChoices();
        }
        if (choices.isEmpty()) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        ManaProvenance provenance = manaAbilityManaSupport.provenanceOf(gameData, aura);
        List<List<ManaCost.ManaProductionOption>> selectableChoices = choices.stream()
                .filter(choice -> choice.size() > 1)
                .toList();
        for (List<ManaCost.ManaProductionOption> choice : choices) {
            if (choice.size() == 1) {
                ManaCost.ManaProductionOption option = choice.getFirst();
                addMana(gameData, controllerId, option.color(), option.amount(), provenance);
            }
        }

        if (!selectableChoices.isEmpty()) {
            beginChoice(gameData, controllerId, selectableChoices, provenance);
        }
    }

    private static boolean isSingleGenericMana(List<ManaCost.ManaProductionOption> choice) {
        return choice.size() == 1
                && choice.getFirst().color() == ManaColor.COLORLESS
                && choice.getFirst().amount() == 1;
    }

    private void beginChoice(GameData gameData, UUID controllerId,
                             List<List<ManaCost.ManaProductionOption>> choices, ManaProvenance provenance) {
        ChoiceContext.EnchantedManaCostChoice context =
                new ChoiceContext.EnchantedManaCostChoice(controllerId, choices, provenance);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                controllerId, null, null, context,
                choices.getFirst().stream().map(option -> option.color().name()).toList(),
                "Choose a color of mana to add."));
    }

    private void addMana(GameData gameData, UUID playerId, ManaColor color, int amount, ManaProvenance provenance) {
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, playerId, color);
        ManaPool pool = gameData.playerManaPools.get(playerId);
        pool.add(effectiveColor, amount, provenance);
        String playerName = gameData.playerIdToName.get(playerId);
        String amountText = amount == 1 ? "one" : String.valueOf(amount);
        gameLogService.append(gameData, GameLog.text(playerName + " adds " + amountText + " "
                + effectiveColor.getCode() + "."));
    }
}
