package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent or player chosen for the resolving stack entry to use as it goes on, without targeting it: the creature
 * or player its next step deals damage to, or Backdraft's player and the sorcery of theirs whose damage it uses (asked
 * only when they cast more than one this turn). The choice is recorded on the parked entry, which then resumes
 * ({@link Epilogue#FINISH}). A resolution must still be parked for it, else the answer is refused and the prompt stays.
 */
@Component
@RequiredArgsConstructor
public class ResolvingEntryChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final PlayerInputService playerInputService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.CreatureOrPlayerToDamage.class,
                PermanentChoiceContext.BackdraftPlayerChoice.class,
                PermanentChoiceContext.BackdraftSorceryChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (gameData.pendingEffectResolutionEntry == null) {
            throw new IllegalStateException("No effect is waiting for this choice");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (context instanceof PermanentChoiceContext.BackdraftPlayerChoice) {
            entry.setTargetId(chosenId);
            // A card cast twice was two spells (CR 400.7), each with an id of its own.
            Map<UUID, SpellEvent.Cast> casts = CastHistory.castsById(gameData.turnHistory(), chosenId);
            List<UUID> sorceries = casts.entrySet().stream()
                    .filter(cast -> cast.getValue().wasOfType(CardType.SORCERY))
                    .map(Map.Entry::getKey).toList();
            if (sorceries.size() > 1) {
                boolean castAgain = sorceries.stream().map(id -> casts.get(id).spellCard().getId()).distinct().count()
                        < sorceries.size();
                playerInputService.beginPermanentChoice(gameData, player.getId(), sorceries,
                        new PermanentChoiceContext.BackdraftSorceryChoice(),
                        "Backdraft — Choose the sorcery whose damage to use."
                                + (castAgain ? " They are shown in the order they were cast." : ""));
                return Epilogue.NONE;
            }
            entry.setChosenPermanentId(sorceries.getFirst());
            return Epilogue.FINISH;
        }
        if (context instanceof PermanentChoiceContext.CreatureOrPlayerToDamage chosen) {
            entry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(
                    gameData.playerIds.contains(chosenId)
                            ? DealDamageEffect.to(Subjects.player(chosenId), chosen.damage())
                            : DealDamageEffect.to(Subjects.named(chosenId), chosen.damage())));
            return Epilogue.FINISH;
        }
        entry.setChosenPermanentId(chosenId);
        return Epilogue.FINISH;
    }
}
