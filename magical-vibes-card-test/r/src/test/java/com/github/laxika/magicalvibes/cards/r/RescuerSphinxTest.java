package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.CommandTheDreadhorde;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GrumgullyTheGenerous;
import com.github.laxika.magicalvibes.cards.g.GuildGlobe;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KronchWrangler;
import com.github.laxika.magicalvibes.cards.p.ParadiseDruid;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RescuerSphinx.class, GrizzlyBears.class, Island.class, GuildGlobe.class, ParadiseDruid.class,
        CommandTheDreadhorde.class, KronchWrangler.class, HardenedScales.class, GrumgullyTheGenerous.class})
class RescuerSphinxTest extends BaseCardTest {

    private void castSphinx() {
        harness.castFromHand(player1, new RescuerSphinx(), "{2}{U}{U}");
        harness.passBothPriorities();
    }

    private int sphinxCounters() {
        return findPermanent(player1, "Rescuer Sphinx").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE);
    }

    @Test
    @DisplayName("Returning a nonland permanent you control makes it enter with a +1/+1 counter")
    void returnsPermanentAndEntersWithCounter() {
        UUID bearsId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        castSphinx();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Rescuer Sphinx");
        harness.handleMultiplePermanentsChosen(player1, List.of(bearsId));

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(sphinxCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("Choosing nothing declines: nothing is returned and it enters without a counter")
    void decliningLeavesPermanentsUnchanged() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of());

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(sphinxCounters()).isZero();
    }

    @Test
    @DisplayName("Lands are not offered, so nothing is asked with only a land")
    void landCannotBeReturned() {
        harness.addToBattlefield(player1, new Island());
        castSphinx();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Island");
        assertThat(sphinxCounters()).isZero();
    }

    @Test
    @DisplayName("A noncreature permanent can be returned")
    void returnsNoncreaturePermanent() {
        UUID globeId = harness.addToBattlefieldAndReturn(player1, new GuildGlobe()).getId();
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));

        harness.assertInHand(player1, "Guild Globe");
        harness.assertNotOnBattlefield(player1, "Guild Globe");
        assertThat(sphinxCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("Opponents' permanents and the Sphinx itself are not offered")
    void cannotReturnOpponentPermanentOrItself() {
        harness.addToBattlefield(player2, new ParadiseDruid());
        castSphinx();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player2, "Paradise Druid");
        harness.assertOnBattlefield(player1, "Rescuer Sphinx");
        assertThat(sphinxCounters()).isZero();
    }

    @Test
    @DisplayName("Its counter and another source's arrive as one event, so Hardened Scales adds once")
    void counterArrivesWithEntryAsOneEvent() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        UUID globeId = harness.addToBattlefieldAndReturn(player1, new GuildGlobe()).getId();
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));

        assertThat(sphinxCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("Put onto the battlefield by another effect, it may still return a permanent")
    void putOntoBattlefieldByAnotherEffectStillAsks() {
        UUID globeId = harness.addToBattlefieldAndReturn(player1, new GuildGlobe()).getId();
        RescuerSphinx sphinx = new RescuerSphinx();
        harness.setGraveyard(player1, List.of(sphinx));
        harness.setHand(player1, List.of(new CommandTheDreadhorde()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(sphinx.getId()));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));

        harness.assertInHand(player1, "Guild Globe");
        assertThat(sphinxCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("A permanent entering at the same time can't be returned")
    void cannotReturnPermanentEnteringSimultaneously() {
        RescuerSphinx sphinx = new RescuerSphinx();
        ParadiseDruid druid = new ParadiseDruid();
        harness.setGraveyard(player1, List.of(druid, sphinx));
        harness.setHand(player1, List.of(new CommandTheDreadhorde()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(druid.getId(), sphinx.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Paradise Druid");
        assertThat(sphinxCounters()).isZero();
    }

    @Test
    @DisplayName("Entering with another creature, the counter goes on the Sphinx only")
    void simultaneousEntryPutsCounterOnSphinxRatherThanLastCreature() {
        UUID globeId = harness.addToBattlefieldAndReturn(player1, new GuildGlobe()).getId();
        RescuerSphinx sphinx = new RescuerSphinx();
        ParadiseDruid druid = new ParadiseDruid();
        harness.setGraveyard(player1, List.of(sphinx, druid));
        harness.setHand(player1, List.of(new CommandTheDreadhorde()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(sphinx.getId(), druid.getId()));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));

        harness.assertInHand(player1, "Guild Globe");
        assertThat(sphinxCounters()).isEqualTo(1);
        assertThat(findPermanent(player1, "Paradise Druid").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @Test
    @DisplayName("A permanent you control but don't own goes to its owner's hand")
    void returnsControlledPermanentToItsOwner() {
        GuildGlobe globe = new GuildGlobe();
        globe.setOwnerId(player2.getId());
        UUID globeId = harness.addToBattlefieldAndReturn(player1, globe).getId();
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));

        harness.assertInHand(player2, "Guild Globe");
        harness.assertNotInHand(player1, "Guild Globe");
        assertThat(sphinxCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("Its entry counter counts for another permanent's enter trigger")
    void enteringCounterIsIncludedInPowerForEntryTriggers() {
        harness.addToBattlefield(player1, new KronchWrangler());
        UUID globeId = harness.addToBattlefieldAndReturn(player1, new GuildGlobe()).getId();
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of(globeId));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Kronch Wrangler").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("A returned permanent doesn't see the Sphinx enter")
    void returnedPermanentDoesNotSeeSphinxEnter() {
        UUID wranglerId = harness.addToBattlefieldAndReturn(player1, new KronchWrangler()).getId();
        castSphinx();
        harness.handleMultiplePermanentsChosen(player1, List.of(wranglerId));

        harness.assertInHand(player1, "Kronch Wrangler");
        assertThat(gd.stack).isEmpty();
        assertThat(sphinxCounters()).isEqualTo(1);
    }
}
