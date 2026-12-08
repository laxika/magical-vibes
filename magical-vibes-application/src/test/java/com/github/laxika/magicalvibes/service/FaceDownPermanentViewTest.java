package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.ActOfTreason;
import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.l.LensOfClarity;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.message.JoinGame;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The battlefield each player is sent shows the card of a face-down permanent only to a player who may look at it:
 * its controller and whoever controls that player (CR 708.5, 724.4), or a player an effect lets look at it. That
 * player can tell their face-down permanents apart (CR 708.6); everyone else sees only the face-down 2/2.
 */
@CardUsed({ActOfTreason.class, AinokSurvivalist.class, ExaltedAngel.class, LensOfClarity.class})
@DisplayName("A face-down permanent's card is sent only to a player who may look at it")
class FaceDownPermanentViewTest extends BaseCardTest {

    private final ObjectMapper json = new JacksonConfig().objectMapper();

    @Test
    @DisplayName("The controller is sent the card of each of their face-down permanents, so they can tell them apart")
    void controllerTellsTheirFaceDownPermanentsApart() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        Permanent survivalist = castFaceDown(new AinokSurvivalist(), "Ainok Survivalist");
        harness.publishState();

        assertThat(viewOf(player1, angel).hiddenCard().name()).isEqualTo("Exalted Angel");
        assertThat(viewOf(player1, survivalist).hiddenCard().name()).isEqualTo("Ainok Survivalist");
    }

    @Test
    @DisplayName("The controller still sees the permanent itself as a nameless face-down 2/2")
    void controllerStillSeesTheFaceDownCharacteristics() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        harness.publishState();

        PermanentView view = viewOf(player1, angel);
        assertThat(view.card().name()).isNull();
        assertThat(view.card().power()).isEqualTo(2);
        assertThat(view.card().toughness()).isEqualTo(2);
        assertThat(view.effectivePower()).isEqualTo(2);
    }

    @Test
    @DisplayName("The card is sent under the permanent's id, not the card's own id")
    void hiddenCardCarriesThePermanentsId() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        harness.publishState();

        assertThat(viewOf(player1, angel).hiddenCard().id())
                .isEqualTo(angel.getId())
                .isNotEqualTo(angel.getCard().getId());
    }

    @Test
    @DisplayName("An opponent is sent no card for another player's face-down permanent")
    void opponentIsSentNoCard() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        harness.clearMessages();
        harness.publishState();

        assertThat(viewOf(player2, angel).hiddenCard()).isNull();
        assertThat(harness.getConn2().getSentMessages()).noneMatch(m -> m.contains("Exalted Angel"));
    }

    @Test
    @DisplayName("A face-up permanent is sent with no separate hidden card")
    void faceUpPermanentHasNoHiddenCard() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        angel.turnFaceUp();
        harness.publishState();

        assertThat(viewOf(player1, angel).hiddenCard()).isNull();
    }

    @Test
    @DisplayName("A player who controls another player is sent that player's face-down permanents' cards")
    void playerControllerSeesControlledPlayersFaceDownPermanents() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        gd.controlPlayer("Test", null, player2.getId(), player1.getId(), Duration.PERMANENT, false);
        harness.publishState();

        assertThat(viewOf(player2, angel).hiddenCard().name()).isEqualTo("Exalted Angel");
        assertThat(viewOf(player1, angel).hiddenCard().name()).isEqualTo("Exalted Angel");
    }

    @Test
    @DisplayName("Gaining control of a face-down permanent lets the new controller see its card and not the old one")
    void cardFollowsControlOfThePermanent() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ActOfTreason()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player2, 0, angel.getId());
        harness.publishState();

        assertThat(viewOf(player2, angel).hiddenCard().name()).isEqualTo("Exalted Angel");
        assertThat(viewOf(player1, angel).hiddenCard()).isNull();
    }

    @Test
    @DisplayName("A player allowed to look at opposing face-down creatures is sent the card beside the face-down view")
    void lookingAtOpposingFaceDownCreaturesKeepsTheFaceDownView() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        harness.addToBattlefield(player2, new LensOfClarity());
        harness.publishState();

        PermanentView view = viewOf(player2, angel);
        assertThat(view.hiddenCard().name()).isEqualTo("Exalted Angel");
        assertThat(view.hiddenCard().id()).isEqualTo(angel.getId());
        assertThat(view.card().name()).isNull();
        assertThat(view.card().power()).isEqualTo(2);
    }

    @Test
    @DisplayName("A reconnecting player is sent the cards of their face-down permanents, and nobody else is")
    void reconnectSendsTheHiddenCardOnlyToThoseWhoMayLook() {
        Permanent angel = castFaceDown(new ExaltedAngel(), "Exalted Angel");
        GameResyncProjectionService resync =
                GameTestEngineContext.get().getBean(GameResyncProjectionService.class);

        assertThat(viewIn(resync.currentState(gd, player1.getId()), angel).hiddenCard().name())
                .isEqualTo("Exalted Angel");
        assertThat(viewIn(resync.currentState(gd, player2.getId()), angel).hiddenCard()).isNull();
        assertThat(viewIn(resync.currentState(gd, null), angel).hiddenCard()).isNull();
    }

    private Permanent castFaceDown(Card card, String name) {
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent permanent = findPermanent(player1, name);
        assertThat(permanent.isFaceDown()).isTrue();
        return permanent;
    }

    private PermanentView viewOf(Player viewer, Permanent permanent) {
        FakeConnection connection = viewer == player1 ? harness.getConn1() : harness.getConn2();
        String message = connection.getMessagesContaining("\"type\":\"GAME_STATE\"").getLast();
        GameStateMessage state = json.readValue(message, GameStateMessage.class);
        return find(state.battlefields(), permanent.getId());
    }

    private PermanentView viewIn(JoinGame game, Permanent permanent) {
        return find(game.battlefields(), permanent.getId());
    }

    private static PermanentView find(List<List<PermanentView>> battlefields, UUID permanentId) {
        return battlefields.stream().flatMap(List::stream)
                .filter(view -> view.id().equals(permanentId))
                .findFirst().orElseThrow();
    }
}
