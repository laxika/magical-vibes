package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NettlingNuisance.class, GrizzlyBears.class})
class NettlingNuisanceTest extends BaseCardTest {

    @Test
    @DisplayName("One or more Faeries dealing combat damage gives the damaged player one goaded Pirate")
    void faeriesCreateOneGoadedPirateForDamagedPlayer() {
        Permanent nettlingNuisance = addCreatureReady(player1, new NettlingNuisance());

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        Permanent pirate = findPermanent(player2, "Pirate");
        assertThat(countPermanents(player2, "Pirate")).isOne();
        assertThat(gqs.isGoaded(gd, pirate)).isTrue();
        assertThat(als.attackRequirements(gd, pirate).size()).isOne();
        assertThat(bls.canBlockAttacker(gd, pirate, nettlingNuisance,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("The Pirate is goaded by Nettling Nuisance's controller, so it must attack another player if able")
    void pirateIsGoadedByTheAbilityController() {
        addCreatureReady(player1, new NettlingNuisance());
        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        Permanent pirate = findPermanent(player2, "Pirate");
        Player thirdPlayer = new Player(UUID.randomUUID(), "Charlie");
        UUID thirdPlayerId = thirdPlayer.getId();
        gd.playerIds.add(thirdPlayerId);
        gd.orderedPlayerIds.add(thirdPlayerId);
        gd.playerIdToName.put(thirdPlayerId, "Charlie");
        gd.playerNames.add("Charlie");
        gd.playerBattlefields.put(thirdPlayerId, new ArrayList<>());
        gd.playerLifeTotals.put(thirdPlayerId, 20);

        assertThat(attackRequirementCount(pirate, player1.getId())).isEqualTo(1);
        assertThat(attackRequirementCount(pirate, thirdPlayerId)).isEqualTo(2);
    }

    @Test
    @DisplayName("Combat damage from a non-Faerie does not create a Pirate")
    void nonFaerieDoesNotTrigger() {
        addCreatureReady(player1, new NettlingNuisance());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        resolveCombat();
        resolveAllTriggers();

        assertThat(countPermanents(player2, "Pirate")).isZero();
    }

    /** How many requirements {@code creature} obeys by attacking {@code targetId} (CR 508.1d). */
    private int attackRequirementCount(Permanent creature, UUID targetId) {
        return (int) als.attackRequirements(gd, creature).stream()
                .filter(targets -> targets.isEmpty() || targets.contains(targetId)).count();
    }
}
