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
 * front face may be cast as that face or played as its land back face.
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

    /**
     * The face {@code player} plays {@code card} as from {@code zone}, by the accepted {@code offer}: the only one that
     * can be played now, else the one they chose. {@code spellPlayable} says whether a nonland front face can be cast.
     * With no face to play it is the card itself, for the caller to refuse.
     *
     * @return the face's card, or {@code null} when the player is asked first; the offer is then carried out again
     * with the answer
     */
    public Card choose(GameData gameData, Player player, PendingMayAbility offer, Card card, Zone zone,
                       Predicate<Card> spellPlayable) {
        Map<String, SpellFace> faces = new LinkedHashMap<>();
        if (!card.hasType(CardType.LAND) && spellPlayable.test(card)) {
            faces.put("Cast " + card.getName(), SpellFace.CARD);
        }
        faces.putAll(landFaces(gameData, player.getId(), card, zone));
        if (faces.isEmpty()) {
            return card;
        }
        SpellFace chosen = faces.size() == 1 ? faces.values().iterator().next() : gameData.resolutionPlayFace;
        if (chosen != null && faces.containsValue(chosen)) {
            return chosen == SpellFace.BACK_FACE ? card.getBackFaceCard() : card;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                new ChoiceContext.ResolutionPlayFaceChoice(offer, faces), new ArrayList<>(faces.keySet()),
                "Choose which face of " + card.getName() + " to play."));
        return null;
    }

    private Map<String, SpellFace> landFaces(GameData gameData, UUID playerId, Card card, Zone zone) {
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
