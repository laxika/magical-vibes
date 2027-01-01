package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The face a card is played as when a resolving effect lets a player play it ("you may play that card"). A modal
 * double-faced card played as a land enters with the land face its player chose up (CR 712.9), and one with a nonland
 * front face may be cast as that face or played as its land back face. An adventurer card may be cast as its Adventure
 * instead of being played normally (CR 716.3), a land card with an Adventure too.
 */
@Service
@RequiredArgsConstructor
public class ResolutionPlayFaces {

    private final CastingPermissionService castingPermissionService;
    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /** Whether {@code playerId} may now play {@code card} from {@code zone} as a land with one of its faces up. */
    public boolean playableAsLand(GameData gameData, UUID playerId, Card card, Zone zone) {
        return !landFaces(gameData, playerId, card, zone).isEmpty();
    }

    /** The Adventure an adventurer card may be cast as instead of being played normally (CR 716.3), else {@code null}. */
    public static Card adventureOf(Card card) {
        return card.hasInsetSpell() ? card.getBackFaceCard() : null;
    }

    /**
     * The face {@code player} plays {@code card} as from {@code zone}, by the accepted {@code offer}: the only one that
     * can be played now, else the one they chose. {@code spellPlayable} says whether a nonland front face or an
     * Adventure can be cast. A nonland adventurer card that can be cast normally is its front face here, as its cast
     * asks whether it is an Adventure. With no face to play it is the card itself, for the caller to refuse.
     *
     * @param offer the offer to carry out again with the answer, in {@link GameData#resolutionPlayFace}
     * @return the face's card, or {@code null} when the player is asked first
     */
    public Card choose(GameData gameData, Player player, PendingMayAbility offer, Card card, Zone zone,
                       Predicate<Card> spellPlayable) {
        Map<String, SpellFace> faces = playableFaces(gameData, player.getId(), card, zone, spellPlayable);
        if (faces.isEmpty()) {
            return card;
        }
        SpellFace chosen = faces.size() == 1 ? faces.values().iterator().next() : gameData.resolutionPlayFace;
        if (chosen != null && faces.containsValue(chosen)) {
            return cardOf(card, chosen);
        }
        ask(gameData, player, card, faces, new ChoiceContext.ResolutionPlayFaceChoice(offer, faces));
        return null;
    }

    /** {@code card} as {@code face}. */
    public static Card cardOf(Card card, SpellFace face) {
        return face == SpellFace.CARD ? card : card.getBackFaceCard();
    }

    /** Asks {@code player} which of {@code faces} they play {@code card} as; {@code context} goes on with the answer. */
    public void ask(GameData gameData, Player player, Card card, Map<String, SpellFace> faces, ChoiceContext context) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                context, new ArrayList<>(faces.keySet()), "Choose which face of " + card.getName() + " to play."));
    }

    /**
     * The faces {@code playerId} may now play {@code card} from {@code zone} as, by their option keys: the one it can be
     * cast as by {@code spellPlayable}, its front before its Adventure, then its land faces.
     */
    public Map<String, SpellFace> playableFaces(GameData gameData, UUID playerId, Card card, Zone zone,
                                                Predicate<Card> spellPlayable) {
        Map<String, SpellFace> faces = new LinkedHashMap<>();
        if (!card.hasType(CardType.LAND) && spellPlayable.test(card)) {
            faces.put("Cast " + card.getName(), SpellFace.CARD);
        } else if (adventureOf(card) != null && spellPlayable.test(adventureOf(card))) {
            faces.put("Cast " + adventureOf(card).getName(), SpellFace.ADVENTURE);
        }
        faces.putAll(landFaces(gameData, playerId, card, zone));
        return faces;
    }

    /** The faces {@code playerId} may now play {@code card} from {@code zone} as a land with, by their option keys. */
    public Map<String, SpellFace> landFaces(GameData gameData, UUID playerId, Card card, Zone zone) {
        Map<String, SpellFace> faces = new LinkedHashMap<>();
        // The card is judged as it exists in the zone, by its front face (CR 712.6a), for what may enter from there.
        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, zone)) {
            return faces;
        }
        if (mayPlayLand(gameData, playerId, card, zone)) {
            faces.put("Play " + card.getName(), SpellFace.CARD);
        }
        Card back = card.isModalDoubleFaced() ? card.getBackFaceCard() : null;
        if (back != null && mayPlayLand(gameData, playerId, card.createRuntimeCopyWithFace(back), zone)) {
            faces.put("Play " + back.getName(), SpellFace.BACK_FACE);
        }
        return faces;
    }

    private boolean mayPlayLand(GameData gameData, UUID playerId, Card face, Zone zone) {
        return face.hasType(CardType.LAND) && !face.isCastOnlyFromGraveyard()
                && (zone == Zone.LIBRARY
                ? castingPermissionService.canPlayLandDuringResolution(gameData, playerId, face)
                : castingPermissionService.canPlayLandForMadness(gameData, playerId, face));
    }
}
