package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Gives the still-resolving instant or sorcery spell that caused this trigger the replacement effect "exile it
 * instead of putting it into a graveyard as it resolves", recorded as a {@link SpellExileReplacement} on its stack
 * entry. {@code StackResolutionService} offers it, with the spell's other graveyard replacements, to the spell's
 * controller as the spell resolves (CR 616.1). Nothing is recorded when the spell is gone from the stack (countered),
 * is a copy, or already moves itself elsewhere as part of its own effects (an {@link ExileSpellEffect},
 * {@link ShuffleIntoLibraryEffect} or {@link PutSelfOnBottomOfOwnersLibraryEffect}), since it would then never be put
 * into a graveyard.
 */
@Component
public class ExileTriggeringSpellEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTriggeringSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ExileTriggeringSpellEffect exileEffect = (ExileTriggeringSpellEffect) effect;
        UUID triggeringCardId = entry.getTriggeringCardId();
        if (triggeringCardId == null) return;

        StackEntry spell = gameData.stack.stream()
                .filter(candidate -> candidate != entry)
                .filter(candidate -> candidate.getCard() != null)
                .filter(candidate -> triggeringCardId.equals(candidate.getCard().getId()))
                .filter(candidate -> !candidate.isCopy())
                .filter(candidate -> candidate.getCard().hasType(CardType.INSTANT)
                        || candidate.getCard().hasType(CardType.SORCERY))
                .findFirst()
                .orElse(null);
        if (spell == null) return;
        if (exileEffect.yourGraveyardOnly() && !entry.getControllerId().equals(spell.getOwnerId())) return;
        if (exileEffect.exile() == TriggeringSpellExile.TRACKED_BY_SOURCE && entry.getSourcePermanentId() == null) {
            return;
        }
        if (spell.getEffectsToResolve().stream().anyMatch(candidateEffect ->
                candidateEffect instanceof ExileSpellEffect
                        || candidateEffect instanceof ShuffleIntoLibraryEffect
                        || candidateEffect instanceof PutSelfOnBottomOfOwnersLibraryEffect)) {
            return;
        }

        SpellExileReplacement replacement = new SpellExileReplacement(exileEffect.exile(),
                exileEffect.exile() == TriggeringSpellExile.TRACKED_BY_SOURCE ? entry.getSourcePermanentId() : null,
                entry.getCard(), exileEffect.suspendTimeCounters());
        if (!spell.getTriggeredExileReplacements().contains(replacement)) {
            spell.getTriggeredExileReplacements().add(replacement);
        }
    }
}
