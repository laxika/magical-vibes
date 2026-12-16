package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.List;

/**
 * The handler of a graveyard return whose cards enter through the entry batch carrying its riders
 * ({@link GraveyardReturnRiders}): {@link GraveyardReturnSupport} hands it the members whose riders are its effect.
 * {@code ReturnCardFromGraveyardEffect}'s riders are {@link GraveyardReturnSupport}'s own.
 */
public interface GraveyardReturnRidersHandler {

    /** The return effect whose riders this handler gives. */
    Class<? extends CardEffect> handledEffect();

    /**
     * Gives {@code permanent}, the permanent of a member about to enter, what the return gives it as it enters, before
     * its own pre-entry choices are asked. Called once for each member; returns the riders marked as given.
     */
    GraveyardReturnRiders prepareReturnedEntry(GameData gameData, BattlefieldEntryCard entering, Permanent permanent);

    /**
     * Does what the return does with its members once the batch is on the battlefield, all of one return together. A
     * member that didn't enter has no permanent.
     */
    void finishReturnedEntries(GameData gameData, CardEffect effect, List<GraveyardReturnSupport.ReturnedEntry> returned);
}
