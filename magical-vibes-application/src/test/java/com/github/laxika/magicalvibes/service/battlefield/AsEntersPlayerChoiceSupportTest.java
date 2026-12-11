package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AsEntersPlayerChoiceSupportTest {

    private final UUID controllerId = UUID.randomUUID();
    private final UUID opponentId = UUID.randomUUID();
    private GameData gd;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        addPlayer(controllerId);
        addPlayer(opponentId);
    }

    @Test
    @DisplayName("The sole opponent is chosen without asking, and the controller is recorded as the chooser")
    void choosesTheSoleOpponent() {
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.opponent());

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isTrue();

        assertThat(permanent.getChosenPlayerIds()).containsExactly(opponentId);
        assertThat(permanent.getRememberedTargetPlayerId()).isEqualTo(opponentId);
        assertThat(permanent.getAsEntersPlayerChooserId()).isEqualTo(controllerId);
    }

    @Test
    @DisplayName("Choosing any one player among two is left to the controller")
    void leavesAnOpenPlayerChoiceToTheController() {
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.player());

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isFalse();

        assertThat(permanent.getChosenPlayerIds()).isEmpty();
    }

    @Test
    @DisplayName("Choosing two players among two chooses both without asking")
    void choosesBothOfTwoPlayers() {
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.players(2));

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isTrue();

        assertThat(permanent.getChosenPlayerIds()).containsExactly(controllerId, opponentId);
        assertThat(permanent.getRememberedTargetPlayerId()).isNull();
    }

    @Test
    @DisplayName("With two opponents the opponent choice is left to the controller")
    void leavesAChoiceAmongTwoOpponentsToTheController() {
        UUID thirdId = UUID.randomUUID();
        addPlayer(thirdId);
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.opponent());

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isFalse();
        assertThat(AsEntersPlayerChoiceSupport.candidates(gd, controllerId, ChoosePlayerOnEnterEffect.opponent()))
                .containsExactly(opponentId, thirdId);
    }

    @Test
    @DisplayName("A player who left the game can't be chosen")
    void skipsAPlayerWhoLeftTheGame() {
        UUID thirdId = UUID.randomUUID();
        addPlayer(thirdId);
        gd.playerIds.remove(thirdId);
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.opponent());

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isTrue();

        assertThat(permanent.getChosenPlayerIds()).containsExactly(opponentId);
    }

    @Test
    @DisplayName("A choice already made is kept")
    void keepsAChoiceAlreadyMade() {
        UUID thirdId = UUID.randomUUID();
        addPlayer(thirdId);
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.opponent());
        permanent.recordAsEntersPlayerChoice(controllerId, List.of(thirdId));

        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isTrue();

        assertThat(permanent.getChosenPlayerIds()).containsExactly(thirdId);
    }

    @Test
    @DisplayName("A face-down permanent has no player to choose")
    void faceDownPermanentChoosesNoPlayer() {
        Permanent permanent = permanentWith(ChoosePlayerOnEnterEffect.opponent());
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        assertThat(AsEntersPlayerChoiceSupport.find(permanent)).isNull();
        assertThat(AsEntersPlayerChoiceSupport.chooseIfForced(gd, controllerId, permanent)).isFalse();
        assertThat(permanent.getChosenPlayerIds()).isEmpty();
    }

    private void addPlayer(UUID playerId) {
        gd.playerIds.add(playerId);
        gd.orderedPlayerIds.add(playerId);
    }

    private static Permanent permanentWith(ChoosePlayerOnEnterEffect choice) {
        Card card = new Card();
        card.setName("Chooser");
        card.addStaticEffect(choice);
        return new Permanent(card);
    }
}
