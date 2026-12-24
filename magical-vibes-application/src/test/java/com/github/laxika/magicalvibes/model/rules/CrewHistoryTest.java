package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CrewHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final Permanent vehicle = new Permanent(new Card());
    private final Permanent mount = new Permanent(new Card());
    private final Permanent pilot = new Permanent(new Card());
    private final Permanent rider = new Permanent(new Card());

    @Test
    @DisplayName("Crewing and saddling are recorded by the permanent crewed or saddled")
    void crewsAndSaddles() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new CrewEvent.CreatureTappedToCrewOrSaddle(pilot, vehicle, alice, true, false,
                        Set.of(CardSubtype.PILOT)), alice)
                .append(new CrewEvent.CreatureTappedToCrewOrSaddle(rider, mount, alice, false, true, Set.of()),
                        alice);

        assertThat(CrewHistory.creaturesThatCrewed(history, vehicle.getId())).containsExactly(pilot.getId());
        assertThat(CrewHistory.creaturesThatCrewed(history, mount.getId())).isEmpty();
        assertThat(CrewHistory.creaturesThatSaddled(history, mount.getId())).containsExactly(rider.getId());
        assertThat(CrewHistory.creaturesThatSaddled(history, vehicle.getId())).isEmpty();
    }

    @Test
    @DisplayName("A Vehicle was crewed by a creature type when a creature of that type as it was tapped crewed it")
    void crewedBySubtype() {
        TurnHistory history = TurnHistory.EMPTY.append(new CrewEvent.CreatureTappedToCrewOrSaddle(pilot, vehicle,
                alice, true, false, Set.of(CardSubtype.PILOT)), alice);

        assertThat(CrewHistory.crewedBySubtype(history, vehicle.getId(), CardSubtype.PILOT)).isTrue();
        assertThat(CrewHistory.crewedBySubtype(history, vehicle.getId(), CardSubtype.HUMAN)).isFalse();
        assertThat(CrewHistory.crewedBySubtype(history, mount.getId(), CardSubtype.PILOT)).isFalse();
    }

    @Test
    @DisplayName("A creature tapped for a cost that neither crews nor saddles is neither")
    void otherCost() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new CrewEvent.CreatureTappedToCrewOrSaddle(pilot, vehicle, alice), alice);

        assertThat(CrewHistory.creaturesThatCrewed(history, vehicle.getId())).isEmpty();
        assertThat(CrewHistory.creaturesThatSaddled(history, vehicle.getId())).isEmpty();
    }

    @Test
    @DisplayName("A permanent is saddled from becoming saddled until the cleanup step ends it")
    void saddledUntilCleanup() {
        UUID player = UUID.randomUUID();
        Permanent mount = new Permanent(new Card());
        TurnHistory saddled = TurnHistory.EMPTY.append(new CrewEvent.BecameSaddled(mount, player), player);

        assertThat(CrewHistory.isSaddled(TurnHistory.EMPTY, mount.getId())).isFalse();
        assertThat(CrewHistory.isSaddled(saddled, mount.getId())).isTrue();
        assertThat(CrewHistory.isSaddled(saddled, UUID.randomUUID())).isFalse();
        assertThat(CrewHistory.isSaddled(saddled.append(new TurnEvent.Cleanup(player), player), mount.getId())).isFalse();
    }
}
