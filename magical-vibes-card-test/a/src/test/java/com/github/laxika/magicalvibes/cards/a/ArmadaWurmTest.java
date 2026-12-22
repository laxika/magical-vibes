package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DramaticRescue;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmadaWurm.class, DramaticRescue.class})
class ArmadaWurmTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield creates a 5/5 green Wurm token with trample")
    void etbCreatesWurmToken() {
        harness.setHand(player1, List.of(new ArmadaWurm()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // Resolve the creature spell
        harness.passBothPriorities(); // Resolve the ETB trigger

        List<Permanent> tokens = wurmTokens(player1);
        assertThat(tokens).hasSize(1);

        Permanent wurm = tokens.getFirst();
        assertThat(wurm.getCard().getPower()).isEqualTo(5);
        assertThat(wurm.getCard().getToughness()).isEqualTo(5);
        assertThat(wurm.getCard().getColor()).isEqualTo(CardColor.GREEN);
        assertThat(wurm.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(wurm.getCard().getSubtypes()).contains(CardSubtype.WURM);
        assertThat(wurm.getCard().getKeywords()).contains(Keyword.TRAMPLE);
        assertThat(wurm.getCard().isToken()).isTrue();
    }

    @Test
    @DisplayName("The token is created under the controller's control")
    void tokenGoesToController() {
        harness.setHand(player2, List.of(new ArmadaWurm()));
        harness.addMana(player2, ManaColor.GREEN, 4);
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(wurmTokens(player2)).hasSize(1);
        assertThat(wurmTokens(player1)).isEmpty();
    }

    @Test
    @DisplayName("Token creation waits for the enters trigger to resolve")
    void tokenCreationUsesTheStack() {
        harness.setHand(player1, List.of(new ArmadaWurm()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        assertThat(wurmTokens(player1)).isEmpty();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Armada Wurm");
        assertThat(wurmTokens(player1)).isEmpty();

        harness.passBothPriorities();
        assertThat(wurmTokens(player1)).hasSize(1);
    }

    @Test
    @DisplayName("The enters trigger creates a token even if Armada Wurm leaves")
    void triggerResolvesAfterSourceLeaves() {
        harness.setHand(player1, List.of(new ArmadaWurm()));
        harness.setHand(player2, List.of(new DramaticRescue()));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Armada Wurm"));
        harness.assertNotOnBattlefield(player1, "Armada Wurm");
        harness.assertInHand(player1, "Armada Wurm");
        assertThat(wurmTokens(player1)).isEmpty();

        harness.passBothPriorities();
        assertThat(wurmTokens(player1)).hasSize(1);
        assertThat(wurmTokens(player2)).isEmpty();
    }

    @Test
    @DisplayName("Entering without being cast creates one token, which doesn't create another")
    void enteringWithoutBeingCastCreatesOneToken() {
        harness.enterBattlefieldAndReturn(player1, new ArmadaWurm());
        assertThat(wurmTokens(player1)).isEmpty();

        resolveAllTriggers();

        assertThat(wurmTokens(player1)).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    /** Finds the tokens by type rather than by name, which Armada Wurm doesn't specify. */
    private List<Permanent> wurmTokens(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.WURM))
                .toList();
    }
}
