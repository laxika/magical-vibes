package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ExileInstantOrSorcerySpellCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SpellDeparture;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ExileInstantOrSorcerySpellCost}: one spell its payer controls on the stack (an instant or sorcery
 * spell, or any spell for {@code anySpell}) is exiled from the stack, named by its card; a copy of a spell ceases to
 * exist instead (CR 707.10a).
 */
@Component
public class ExileInstantOrSorcerySpellCostHandler implements CostHandler<ExileInstantOrSorcerySpellCost> {

    private final GameLogService gameLogService;

    public ExileInstantOrSorcerySpellCostHandler(@Lazy GameLogService gameLogService) {
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<ExileInstantOrSorcerySpellCost> costType() {
        return ExileInstantOrSorcerySpellCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue) {
        return !candidates(context, cost, xValue).stackCards().isEmpty();
    }

    /** The cards of the spells the payer controls that the cost may exile, top of the stack last. */
    @Override
    public CostObjects candidates(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue) {
        return CostObjects.stackCards(context.gameData().stack.stream()
                .filter(entry -> pays(context, cost, entry))
                .map(StackEntry::getCard)
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue), cost.anySpell()
                ? "a spell you control" : "an instant or sorcery spell you control", "to exile"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain(cost.anySpell() ? "No spell you control to exile from the stack"
                : "No instant or sorcery spell you control to exile from the stack"));
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue,
                                    CostObjects objects) {
        if (objects.stackCards().size() != 1 || spellOf(context, cost, objects.stackCards().getFirst()) == null) {
            return Optional.of(GameText.plain(cost.anySpell()
                    ? "Selected spell is no longer on the stack"
                    : "Selected instant or sorcery spell is no longer on the stack"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, ExileInstantOrSorcerySpellCost cost, int xValue, CostObjects objects) {
        StackEntry entry = objects.stackCards().isEmpty() ? null
                : spellOf(context, cost, objects.stackCards().getFirst());
        if (entry == null) {
            throw new IllegalStateException(cost.anySpell()
                    ? "Must exile a spell you control from the stack"
                    : "Must exile an instant or sorcery spell you control from the stack");
        }
        GameData gameData = context.gameData();
        gameData.stack.remove(entry);
        if (!entry.isCopy() && !SpellDeparture.replaceExile(gameData, gameLogService, entry)) {
            gameData.addToExile(entry.getOwnerId(), entry.getPhysicalCard());
        }
        gameLogService.append(gameData, GameLog.textCardText(
                context.payer().getUsername() + " exiles ", entry.getCard(), " from the stack as an activation cost."));
        return PaidCost.ofCards(List.of(entry.getPhysicalCard()));
    }

    private static StackEntry spellOf(CostContext context, ExileInstantOrSorcerySpellCost cost, Card card) {
        return context.gameData().stack.stream()
                .filter(entry -> entry.getCard().getId().equals(card.getId()) && pays(context, cost, entry))
                .findFirst()
                .orElse(null);
    }

    private static boolean pays(CostContext context, ExileInstantOrSorcerySpellCost cost, StackEntry entry) {
        StackEntryType type = entry.getEntryType();
        boolean spell = cost.anySpell()
                ? type != StackEntryType.ACTIVATED_ABILITY && type != StackEntryType.TRIGGERED_ABILITY
                : type == StackEntryType.INSTANT_SPELL || type == StackEntryType.SORCERY_SPELL;
        return spell && context.payerId().equals(entry.getControllerId());
    }
}
