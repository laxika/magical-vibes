package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;

import java.util.Set;
import java.util.UUID;

/**
 * What a permanent-damage replacement needs to know about the damage it may modify, read from the
 * game at the moment it is asked.
 *
 * @param target             the damaged permanent
 * @param targetControllerId its controller
 * @param damageSource       the permanent dealing the damage: the fight or bite source, otherwise
 *                           the stack entry's source while it is on the battlefield
 * @param sourceControllerId the damage source's controller, or the stack entry's controller
 * @param sourceCard         the card dealing the damage
 * @param damageSourceColors the source's colors for damage purposes (after Ghostly Flame)
 * @param preventions        the {@code PreventDamageEffect}s that apply to the damage
 * @param redirections       the {@code RedirectDamageEffect}s that apply to the damage
 */
public record PermanentDamageContext(GameData gameData, DamageEvent event, Permanent target,
                                     UUID targetControllerId, Permanent damageSource, UUID sourceControllerId,
                                     Card sourceCard, Set<CardColor> damageSourceColors,
                                     FoundModifications<PreventDamageEffect> preventions,
                                     FoundModifications<RedirectDamageEffect> redirections)
        implements DamageCandidateSource.DamageContext {

    public StackEntry entry() {
        return event.entry();
    }

    /**
     * The permanent dealing the damage while it is on the battlefield; otherwise its card as
     * {@link FaceDownVisibility#ref(GameData, com.github.laxika.magicalvibes.model.Card)} names it: a face-down spell
     * as the stack shows it, and a card that left the battlefield by name, since it was revealed (CR 708.9).
     */
    @Override
    public GameText.ObjectRef sourceName() {
        if (damageSource != null) {
            return ref(damageSource);
        }
        return FaceDownVisibility.ref(gameData, sourceCard);
    }

    @Override
    public DamageMatcher.Damage damage() {
        return new DamageMatcher.Damage(null, target, targetControllerId, entry(), sourceCard, damageSource,
                sourceControllerId, combat(), dealtByStackEntry(), damageSourceColors);
    }

    /** The damage is dealt by the spell or ability itself rather than by a fighting or biting permanent. */
    public boolean dealtByStackEntry() {
        return event.explicitSource() == null;
    }

    /** "Damage can't be prevented or redirected" applies to the damaged permanent this turn. */
    public boolean targetProtectedFromPrevention() {
        return gameData.damageCantBePreventedOrRedirected(target.getId());
    }
}
