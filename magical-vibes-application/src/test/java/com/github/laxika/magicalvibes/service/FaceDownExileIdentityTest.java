package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.UlamogsDespoiler;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A card exiled face down can't be examined by a player who may not look at it (CR 406.3), and as a new object it has
 * no relation to the card that player saw before (CR 400.7): nothing sent to that player names it, or carries an id it
 * was sent by while it was public.
 */
@CardUsed({AuguryRaven.class, GrizzlyBears.class, UlamogsDespoiler.class, Unsummon.class})
class FaceDownExileIdentityTest extends BaseCardTest {

    private final ObjectMapper json = new JacksonConfig().objectMapper();

    @Test
    @DisplayName("A foretold card isn't named in the log or sent to an opponent by an id they saw it by")
    void foretoldCardIsNotLinkedToItsEarlierSighting() {
        Card raven = seenByOpponentThenReturnedToHand();
        int logBefore = gd.gameLog.size();

        foretell(raven);

        assertThat(gd.findExiledCard(raven.getId()).faceDown()).isTrue();
        assertThat(logText().subList(logBefore, gd.gameLog.size()))
                .anyMatch(line -> line.equals("Alice foretells a card."))
                .noneMatch(line -> line.contains("Augury Raven"));
        assertNotLinked(raven);
    }

    @Test
    @DisplayName("An opponent choosing among face-down exiled cards is offered them by ids of their own, and the pick moves them")
    void faceDownExilePickOffersHiddenIds() {
        Card raven = seenByOpponentThenReturnedToHand();
        foretell(raven);
        Card bears = new GrizzlyBears();
        harness.inMutationScope(() -> gd.addToExile(player1.getId(), bears, null, true));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new UlamogsDespoiler()));
        harness.addMana(player2, ManaColor.COLORLESS, 6);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        JsonNode prompt = latestCardPick();
        List<UUID> offered = ids(prompt.get("cardIds"));
        assertThat(offered).hasSize(2).doesNotContain(raven.getId(), bears.getId());
        assertThat(ids(prompt.get("cards"), "id")).containsExactlyInAnyOrderElementsOf(offered);
        assertNotLinked(raven);

        harness.handleMultipleCardsChosen(player2, offered);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(raven, bears);
    }

    @Test
    @DisplayName("The player who foretold a card may look at it and is sent its own id; an opponent is sent its hidden id")
    void playerWhoMayLookIsOfferedTheCard() {
        Card raven = new AuguryRaven();
        harness.setHand(player1, List.of(raven));
        foretell(raven);

        assertThat(FaceDownVisibility.exiledCardIdShownTo(gd, raven.getId(), player1.getId()))
                .isEqualTo(raven.getId());
        assertThat(FaceDownVisibility.exiledCardIdShownTo(gd, raven.getId(), player2.getId()))
                .isEqualTo(gd.findExiledCard(raven.getId()).hiddenId());
    }

    /** Augury Raven sent face up to player 2 from the battlefield, then returned to player 1's hand. */
    private Card seenByOpponentThenReturnedToHand() {
        Card raven = new AuguryRaven();
        harness.addToBattlefield(player1, raven);
        harness.publishState();
        assertThat(harness.getConn2().getSentMessages()).anyMatch(m -> m.contains(raven.getId().toString()));
        harness.passPriority(player1);
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castInstant(player2, 0, findPermanent(player1, "Augury Raven").getId());
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).contains(raven);
        return raven;
    }

    private void foretell(Card card) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.clearMessages();
        harness.foretell(player1, gd.playerHands.get(player1.getId()).indexOf(card));
    }

    /** Nothing player 2 was sent since the card was hidden names it or carries its id. */
    private void assertNotLinked(Card card) {
        assertThat(harness.getConn2().getSentMessages()).isNotEmpty()
                .noneMatch(message -> message.contains(card.getId().toString()))
                .noneMatch(message -> message.contains(card.getName()));
    }

    private JsonNode latestCardPick() {
        JsonNode pick = null;
        for (String message : harness.getConn2().getSentMessages()) {
            JsonNode node = json.readTree(message);
            if ("MULTI_CARD_PICK".equals(node.path("shape").asString(""))) {
                pick = node;
            }
        }
        assertThat(pick).as("a card pick sent to player 2").isNotNull();
        return pick;
    }

    private static List<UUID> ids(JsonNode array) {
        List<UUID> ids = new ArrayList<>();
        array.forEach(id -> ids.add(UUID.fromString(id.asString())));
        return ids;
    }

    private static List<UUID> ids(JsonNode array, String field) {
        List<UUID> ids = new ArrayList<>();
        array.forEach(node -> ids.add(UUID.fromString(node.get(field).asString())));
        return ids;
    }

    private List<String> logText() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }
}
