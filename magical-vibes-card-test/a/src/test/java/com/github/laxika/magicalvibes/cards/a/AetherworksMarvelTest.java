package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.c.ConsulateSkygate;
import com.github.laxika.magicalvibes.cards.d.DukharaPeafowl;
import com.github.laxika.magicalvibes.cards.i.IncendiarySabotage;
import com.github.laxika.magicalvibes.cards.l.LastingFayth;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PlanarCleansing;
import com.github.laxika.magicalvibes.cards.s.ScaleTheHeights;
import com.github.laxika.magicalvibes.cards.w.WalkingBallista;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BonecrusherGiant.class, AetherworksMarvel.class, CatharticReunion.class, ConsulateSkygate.class,
        DukharaPeafowl.class, Forest.class, IncendiarySabotage.class, LastingFayth.class, Mountain.class,
        PlanarCleansing.class, ScaleTheHeights.class, WalkingBallista.class, ZanarkandAncientMetropolis.class})
class AetherworksMarvelTest extends BaseCardTest {

    @Test
    @DisplayName("A token you control put into a graveyard gives you one energy")
    void givesEnergyWhenYourTokenIsPutIntoGraveyard() {
        addMarvel();
        Permanent token = harness.addToBattlefieldAndReturn(player1, tokenCreature());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, token));
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A permanent an opponent controls put into a graveyard gives you no energy")
    void doesNotGiveEnergyForAnOpponentsPermanent() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 0);
        Permanent token = harness.addToBattlefieldAndReturn(player2, tokenCreature());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, token));
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Looks at six cards and casts a nonland card among them for free")
    void looksAtSixCardsAndOffersAnyNonlandSpellForFree() {
        Permanent marvel = addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setLibrary(player1, List.of(
                new DukharaPeafowl(), new Forest(), new ConsulateSkygate(), new Mountain(),
                new DukharaPeafowl(), new Forest(), new Mountain()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName)
                .containsExactlyInAnyOrder("Dukhara Peafowl", "Consulate Skygate", "Dukhara Peafowl");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(7);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(marvel.isTapped()).isTrue();

        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Dukhara Peafowl");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(6);
    }

    @Test
    @DisplayName("Can't be activated with only five energy")
    void cannotActivateWithoutSixEnergy() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("six energy counters");
    }

    @Test
    @DisplayName("Aetherworks Marvel itself put into a graveyard gives you one energy")
    void givesEnergyWhenMarvelItselfIsPutIntoGraveyard() {
        Permanent marvel = addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 0);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, marvel));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aetherworks Marvel");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A land you control put into a graveyard gives you one energy")
    void givesEnergyForANoncreaturePermanent() {
        addMarvel();
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining the cast bottoms the six cards and leaves the seventh on top")
    void mayDeclineToCastAndKeepsUnlookedCardsOnTop() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        List<Card> lookedAt = List.of(new DukharaPeafowl(), new Forest(), new ConsulateSkygate(),
                new Mountain(), new Forest(), new Mountain());
        Card unlooked = new Forest();
        java.util.ArrayList<Card> library = new java.util.ArrayList<>(lookedAt);
        library.add(unlooked);
        harness.setLibrary(player1, library);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(7);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(unlooked);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 7))
                .containsExactlyInAnyOrderElementsOf(lookedAt);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A short library of only lands stays in the library with no cast offered")
    void allLandShortLibraryIsReturnedWithoutOfferingACast() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        List<Card> lands = List.of(new Forest(), new Mountain());
        harness.setLibrary(player1, lands);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(lands);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A creature can be cast during an opponent's upkeep from a short library")
    void canCastACreatureDuringAnOpponentsTurnFromAShortLibrary() {
        addMarvel();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setLibrary(player1, List.of(new DukharaPeafowl(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Dukhara Peafowl");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A spell whose additional discard can't be paid isn't offered, and the cards stay in the library")
    void cannotCastCatharticReunionWithoutTwoCardsToDiscard() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setHand(player1, List.of());
        Card reunion = new CatharticReunion();
        harness.setLibrary(player1, List.of(reunion, new Forest(), new Mountain()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch).isFalse();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).contains(reunion).hasSize(3);
    }

    @Test
    @DisplayName("Permanents put into a graveyard at the same time as Aetherworks Marvel each give energy")
    void givesEnergyForPermanentsDestroyedTogetherWithMarvel() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 0);
        harness.addToBattlefield(player1, new DukharaPeafowl());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new ConsulateSkygate());
        harness.setHand(player1, List.of(new PlanarCleansing()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, 0);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Aetherworks Marvel");
        harness.assertInGraveyard(player1, "Dukhara Peafowl");
        harness.assertInGraveyard(player2, "Consulate Skygate");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("A permanent you control but don't own gives energy as it goes to its owner's graveyard")
    void givesEnergyForAControlledPermanentAnOpponentOwns() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 0);
        Permanent skygate = harness.addToBattlefieldAndReturn(player2, new ConsulateSkygate());
        setOwnerAndController(skygate, player2, player1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, skygate));
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Consulate Skygate");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't be activated while tapped, and no energy is paid")
    void cannotActivateWhileTapped() {
        Permanent marvel = addMarvel();
        marvel.tap();
        gd.playerEnergyCounters.put(player1.getId(), 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(6);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A mandatory additional cost is still paid, and Aetherworks Marvel can be sacrificed for it")
    void paysAdditionalSacrificeCostWithMarvelItself() {
        Permanent marvel = addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setLibrary(player1, List.of(new IncendiarySabotage(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, marvel.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Aetherworks Marvel");
        harness.assertInGraveyard(player1, "Incendiary Sabotage");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("X is 0 for a spell cast without paying its mana cost (CR 107.3b)")
    void castsSpellWithXEqualToZero() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setLibrary(player1, List.of(new WalkingBallista(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Walking Ballista");
        harness.assertInGraveyard(player1, "Walking Ballista");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A land card with an Adventure may be cast as its Adventure (CR 716.3a)")
    void castsTheAdventureOfALandCard() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        ZanarkandAncientMetropolis zanarkand = new ZanarkandAncientMetropolis();
        harness.setLibrary(player1, List.of(zanarkand, new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(zanarkand);
    }

    @Test
    @DisplayName("A spell with up to one target may be cast with no targets when there is no legal target (CR 601.2c)")
    void castsSpellWithOptionalTargetWhenNoTargetExists() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        harness.setLife(player1, 20);
        ScaleTheHeights scale = new ScaleTheHeights();
        harness.setLibrary(player1, List.of(scale, new Forest(), new Mountain()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(scale);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Scale the Heights");
        harness.assertLife(player1, 22);
    }

    private Permanent addMarvel() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.clearPriorityPassed();
        return harness.addToBattlefieldAndReturn(player1, new AetherworksMarvel());
    }

    private static Card tokenCreature() {
        Card card = new Card();
        card.setName("Test Token");
        card.setType(CardType.CREATURE);
        card.setPower(1);
        card.setToughness(1);
        card.setToken(true);
        return card;
    }

    @Test
    @DisplayName("An Adventure card looked at may be cast as either the creature or its Adventure")
    void adventureCardOffersBothFaces() {
        addMarvel();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        BonecrusherGiant giant = new BonecrusherGiant();
        harness.setLibrary(player1, List.of(giant, new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        PendingInteraction.ColorChoice faces = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(faces).isNotNull();
        assertThat(faces.options()).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
        harness.handleListChoice(player1, "Cast Bonecrusher Giant");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Bonecrusher Giant");
    }
}
