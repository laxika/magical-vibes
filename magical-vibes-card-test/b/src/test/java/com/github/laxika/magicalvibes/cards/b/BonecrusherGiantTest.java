package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KariZevsExpertise;
import com.github.laxika.magicalvibes.cards.l.LightningAxe;
import com.github.laxika.magicalvibes.cards.l.LoxodonWarhammer;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Stomp;
import com.github.laxika.magicalvibes.cards.t.TevalArbiterOfVirtue;
import com.github.laxika.magicalvibes.cards.w.WandOfTheWorldsoul;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BonecrusherGiant.class, Stomp.class, Shock.class, GrizzlyBears.class, LoxodonWarhammer.class,
        WandOfTheWorldsoul.class, TevalArbiterOfVirtue.class})
class BonecrusherGiantTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 2 damage to the controller of a spell that targets it")
    void damagesSpellController() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new BonecrusherGiant());

        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, giant.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Stomp deals 2 damage to a creature and damage cannot be prevented this turn")
    void stompDealsUnpreventableDamageToCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        gd.addPermanentDamagePreventionShield(target.getId(), 5);

        BonecrusherGiant card = new BonecrusherGiant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.damageCantBePreventedThisTurn()).isTrue();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    @DisplayName("The creature face can be cast from exile after Stomp")
    void creatureFaceCanBeCastFromExileAfterAdventure() {
        BonecrusherGiant card = new BonecrusherGiant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .contains("Bonecrusher Giant is exiled with permission to cast it.");

        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Bonecrusher Giant");
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    @DisplayName("Stomp's own exile permission casts the Giant but not Stomp again")
    void adventureExilePermissionDoesNotCastTheAdventure() {
        BonecrusherGiant card = new BonecrusherGiant();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castAdventureFromExile(player1, card.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(harness.publishedGameState(player1).playableExileCards())
                .singleElement()
                .satisfies(view -> assertThat(view.castAsAdventure()).isFalse());
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Another effect's permission to play the exiled Giant may cast it as Stomp")
    void otherExilePermissionCastsStomp() {
        BonecrusherGiant card = new BonecrusherGiant();
        harness.setExile(player1, List.of(card));
        gd.grantExilePlayPermission(card.getId(), player1.getId(), Duration.PERMANENT);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .anySatisfy(view -> {
                    assertThat(view.castAsAdventure()).isTrue();
                    assertThat(view.name()).isEqualTo("Stomp");
                });
        harness.castAdventureFromExile(player1, card.getId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.damageCantBePreventedThisTurn()).isTrue();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    @DisplayName("Targeting your own Giant deals damage to you before Stomp resolves")
    void ownSpellTriggersBeforeResolving() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new BonecrusherGiant());
        harness.setHand(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, giant.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(giant.getMarkedDamage()).isZero();
        assertThat(gd.damageCantBePreventedThisTurn()).isFalse();

        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("The Giant's triggered damage uses lifelink granted by equipment")
    void triggeredDamageUsesGrantedLifelink() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new BonecrusherGiant());
        Permanent warhammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        warhammer.setAttachedTo(giant.getId());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new BonecrusherGiant()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAdventure(player2, 0, giant.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("An illegal Stomp target stops all effects and the adventure exile")
    void illegalTargetStopsAllStompEffects() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        BonecrusherGiant card = new BonecrusherGiant();
        harness.setHand(player1, List.of(card, new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, target.getId());
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Bonecrusher Giant");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(gd.damageCantBePreventedThisTurn()).isFalse();
    }

    @Test
    @DisplayName("Stomp stops prevention for subsequent damage from either player")
    void stompStopsSubsequentDamagePrevention() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gd.addPermanentDamagePreventionShield(target.getId(), 5);
        harness.setHand(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A Stomp cast request taps the creature it convokes with Wand of the Worldsoul's grant")
    void stompCastRequestKeepsGrantedConvoke() {
        Permanent bears = setUpWandConvoke();

        dispatch(stompRequest(List.of(bears.getId()), null, true, false));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A cast request naming the Giant's other face as its alternative cost keeps Stomp's convoke")
    void alternateCostStompCastRequestKeepsGrantedConvoke() {
        Permanent bears = setUpWandConvoke();

        dispatch(stompRequest(List.of(bears.getId()), null, false, true));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A Stomp cast request asking for an alternative cost Stomp doesn't have is refused, not cast free")
    void stompCastRequestForcingMissingAlternativeCostIsRefused() {
        harness.setHand(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> dispatch(stompRequest(null, null, true, true)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("A Stomp cast request exiles the graveyard card it delves with Teval's grant")
    void stompCastRequestKeepsGrantedDelve() {
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);

        dispatch(stompRequest(null, List.of(0), true, false));

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(StackEntry::isCastWithAdventure);
    }

    @Test
    @DisplayName("A commander Giant's command-zone view describes Stomp for the client to cast it as its Adventure")
    void commandZoneViewDescribesStomp() {
        Card giant = new BonecrusherGiant();
        giant.setOwnerId(player1.getId());
        giant.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), giant);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(giant)));

        CardView view = harness.publishedGameState(player1).commander().commandZones().get(player1.getId())
                .getFirst();

        assertThat(view.adventure()).isNotNull();
        assertThat(view.adventure().name()).isEqualTo("Stomp");
        assertThat(view.adventure().id()).isEqualTo(giant.getId());
    }

    @Test
    @DisplayName("A Giant in a hand Sen Triplets reveals describes Stomp for the player who may cast it")
    void senTripletsRevealedHandViewDescribesStomp() {
        BonecrusherGiant giant = new BonecrusherGiant();
        harness.setHand(player2, List.of(giant));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new SenTripletsUpkeepEffect(), player2.getId(), Duration.UNTIL_END_OF_TURN));

        CardView view = harness.publishedGameState(player1).opponentHand().getFirst();

        assertThat(view.adventure()).isNotNull();
        assertThat(view.adventure().name()).isEqualTo("Stomp");
        assertThat(view.adventure().id()).isEqualTo(giant.getId());
    }

    @Test
    @DisplayName("The Giant's hand view describes Stomp for the client to cast it as its Adventure")
    void handViewDescribesStomp() {
        harness.setHand(player1, List.of(new BonecrusherGiant()));

        CardView view = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                .getJoinGame(gd, player1.getId()).hand().getFirst();

        assertThat(view.adventure()).isNotNull();
        assertThat(view.adventure().name()).isEqualTo("Stomp");
        assertThat(view.adventure().id()).isEqualTo(view.id());
        assertThat(view.adventure().needsTarget()).isTrue();
    }

    private Permanent setUpWandConvoke() {
        harness.addToBattlefield(player1, new WandOfTheWorldsoul());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);
        return bears;
    }

    private void dispatch(PlayCardRequest request) {
        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, request);
    }

    /** A hand cast of the Giant targeting player 2, as its Adventure or for its alternative cost. */
    private PlayCardRequest stompRequest(List<UUID> convokeCreatureIds, List<Integer> delvedCardIndices,
                                         boolean adventure, boolean alternateCost) {
        return PlayCardRequest.forCard(0).targetId(player2.getId()).convokeCreatureIds(convokeCreatureIds)
                .adventure(adventure ? true : null).alternateCost(alternateCost ? true : null)
                .pay(CostPayment.graveyardCards(CostKey.additional(0), delvedCardIndices)).build();
    }

    @Test
    @CardUsed({KariZevsExpertise.class, LightningAxe.class})
    @DisplayName("A spell cast for free during a resolution, which waited for its discard cost, triggers it as it targets it")
    void freeCastThatPausedForItsDiscardCostTriggersIt() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new BonecrusherGiant());
        Permanent stolen = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        LightningAxe axe = new LightningAxe();
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(new KariZevsExpertise(), axe, discarded));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, stolen.getId());
        harness.passBothPriorities();

        // Kari Zev's Expertise offers Lightning Axe; with no mana left it pays its "discard a card or pay {5}" cost
        // by discarding.
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, giant.getId());
        // Grizzly Bears is the only card it can discard, so the cast discards it unasked.

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == axe);
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
    }
}
