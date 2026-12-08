package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect.ColorChoice;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SpellColorUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link BecomeColorsEffect}: finds what its subject names once (CR 611.2c) — the permanents, or the target
 * spell of a spell form — then floats the fixed colors on each, or asks the controller for the colors first (the
 * choice handler then calls {@link #apply}). Nothing is asked when the subject names nothing. A one-color choice an
 * earlier step of the same resolution already made ({@code gameData.chosenSpellColor}, Mondo Gecko) is used instead
 * of asking; the later step that clears it is the card's.
 */
@Component
@RequiredArgsConstructor
public class BecomeColorsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BecomeColorsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var becomes = (BecomeColorsEffect) effect;
        List<UUID> affected = affected(gameData, entry, becomes);
        if (affected.isEmpty()) {
            return;
        }
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        if (becomes.choice() == ColorChoice.FIXED) {
            apply(gameData, affected, sourceName, entry.getControllerId(), becomes.colors(), becomes.duration(),
                    becomes.additive());
            return;
        }
        if (becomes.choice() == ColorChoice.ONE && gameData.chosenSpellColor != null) {
            apply(gameData, affected, sourceName, entry.getControllerId(), Set.of(gameData.chosenSpellColor),
                    becomes.duration(), false);
            return;
        }
        playerInputService.beginBecomeChosenColorsChoice(gameData, entry.getControllerId(), affected, sourceName,
                List.of(), becomes.duration(), becomes.choice() == ColorChoice.ONE);
    }

    /**
     * The ids of what {@code becomes} changes: the permanents its subject names, or, for "target spell" and a
     * "target spell or permanent" whose target is a spell, that spell on the stack.
     */
    private List<UUID> affected(GameData gameData, StackEntry entry, BecomeColorsEffect becomes) {
        if (becomes.subject() instanceof PermanentSubject.TargetSpell) {
            return targetSpell(gameData, entry);
        }
        List<UUID> permanents = subjectResolutionService.permanents(gameData, entry, becomes, becomes.subject())
                .stream().map(Permanent::getId).toList();
        return permanents.isEmpty() && becomes.canTargetSpell() ? targetSpell(gameData, entry) : permanents;
    }

    private List<UUID> targetSpell(GameData gameData, StackEntry entry) {
        StackEntry spell = subjectResolutionService.spellOnStack(gameData, entry, Subjects.targetSpell());
        return spell == null ? List.of() : List.of(spell.getTargetableId());
    }

    /** {@link #apply(GameData, Collection, String, UUID, Set, Duration, boolean)} of a color-setting change. */
    public void apply(GameData gameData, Collection<UUID> ids, String sourceName, UUID controllerId,
                      Set<CardColor> colors, Duration duration) {
        apply(gameData, ids, sourceName, controllerId, colors, duration, false);
    }

    /**
     * Floats "becomes exactly {@code colors}" (none: colorless), or with {@code additive} "gains {@code colors}", on
     * each of {@code ids} still on the battlefield, for {@code duration}, and logs one line per object. An id that
     * names a spell on the stack instead records the colors on the spell's card, carried onto the permanent it
     * becomes (CR 400.7a): until the end of the game for {@link Duration#PERMANENT}, else for {@code duration}.
     */
    public void apply(GameData gameData, Collection<UUID> ids, String sourceName, UUID controllerId,
                      Set<CardColor> colors, Duration duration, boolean additive) {
        String suffix = " becomes " + describe(colors)
                + (additive ? " in addition to its other colors" : "")
                + (Duration.UNTIL_END_OF_TURN.equals(duration) ? " until end of turn." : ".");
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), sourceName, null,
                        controllerId, new BecomeColorsEffect(colors, additive), permanent.getId(), null, null,
                        duration, 0));
                gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), suffix));
                continue;
            }
            StackEntry spell = gameQueryService.findStackEntryByCardId(gameData, id);
            if (spell == null) {
                continue;
            }
            UUID cardId = spell.getCard().getId();
            if (Duration.PERMANENT.equals(duration)) {
                gameData.spellColorOverrides.put(cardId, Set.copyOf(colors));
            } else {
                gameData.addFloatingEffect(FloatingContinuousEffect.onCard(sourceName, null, controllerId,
                        new SpellColorUntilEndOfTurnEffect(colors), cardId, Zone.STACK, duration));
            }
            gameLogService.append(gameData, GameLog.cardThen(spell.getCard(), suffix));
        }
    }

    private static String describe(Set<CardColor> colors) {
        if (colors.isEmpty()) {
            return "colorless";
        }
        if (colors.size() == CardColor.values().length) {
            return "all colors";
        }
        return colors.stream()
                .map(c -> c.name().charAt(0) + c.name().substring(1).toLowerCase())
                .reduce((a, b) -> a + " and " + b).orElse("");
    }
}
