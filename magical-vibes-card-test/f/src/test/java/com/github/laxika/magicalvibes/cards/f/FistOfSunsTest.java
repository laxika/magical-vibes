package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AerialBoost;
import com.github.laxika.magicalvibes.cards.b.BeaconOfTomorrows;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.CastOff;
import com.github.laxika.magicalvibes.cards.e.EngineeredExplosives;
import com.github.laxika.magicalvibes.cards.g.GoblinHeelcutter;
import com.github.laxika.magicalvibes.cards.g.GitaxianProbe;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HiredHexblade;
import com.github.laxika.magicalvibes.cards.r.RealmCloakedGiant;
import com.github.laxika.magicalvibes.cards.t.ThornOfAmethyst;
import com.github.laxika.magicalvibes.cards.t.Tyrranax;
import com.github.laxika.magicalvibes.cards.v.VerdelothTheAncient;
import com.github.laxika.magicalvibes.cards.w.WilyGoblin;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FistOfSuns.class, Tyrranax.class, BeaconOfTomorrows.class, EngineeredExplosives.class,
        BurstLightning.class, RealmCloakedGiant.class, CastOff.class, GitaxianProbe.class, Blaze.class,
        GoblinHeelcutter.class, AerialBoost.class, GrizzlyBears.class, ThornOfAmethyst.class})
class FistOfSunsTest extends BaseCardTest {

    @Test
    @DisplayName("Its controller can cast a creature with a high mana value for WUBRG by naming its cost")
    void controllerCanCastAHighManaValueCreatureForWubrg() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Tyrranax()));
        addWubrg(player1);

        castForFistsCost(() -> harness.castCreature(player1, 0));

        assertThat(gd.stack).hasSize(1);
        assertWubrgSpent();
    }

    @Test
    @DisplayName("Convoke pays a color of its cost and a cost increase on it")
    void convokePaysForItsCost() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AerialBoost()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> castForFistsCost(() -> harness.castInstantWithConvoke(player1, 0,
                List.of(first.getId()), List.of(first.getId(), second.getId()))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(first.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);

        harness.addMana(player1, ManaColor.RED, 1);
        castForFistsCost(() -> harness.castInstantWithConvoke(player1, 0, List.of(first.getId()),
                List.of(first.getId(), second.getId())));

        assertThat(gd.stack).hasSize(1);
        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Its cost needs mana of all five colors")
    void alternativeCostRequiresAllFiveColors() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Tyrranax()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> castForFistsCost(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent can't use its controller's Fist of Suns")
    void opponentsDoNotUseControllerOwnedFistOfSuns() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player2, List.of(new Tyrranax()));
        addWubrg(player2);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> castForFistsCost(() -> harness.castCreature(player2, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its controller can still cast spells for their mana cost")
    void controllerCanStillCastNormallyWithoutWubrg() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Tyrranax()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Its controller can cast noncreature spells for WUBRG by naming its cost")
    void controllerCanCastNoncreatureSpellsForWubrg() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new BeaconOfTomorrows()));
        addWubrg(player1);

        castForFistsCost(() -> harness.castSorcery(player1, 0, player2.getId()));

        assertThat(gd.stack).hasSize(1);
        assertWubrgSpent();
    }

    @Test
    @DisplayName("A cast request forcing an alternative cost pays WUBRG, the only one, though the mana cost is payable")
    void controllerCanChooseWubrgEvenWhenNormalCostIsAffordable() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Tyrranax()));
        addWubrg(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castWithAlternateCost(player1, 0, (UUID) null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("A spell cast for its cost can't have X above zero")
    void cannotAnnounceNonzeroXWhenOnlyFistAlternativeCostIsPayable() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new EngineeredExplosives()));
        addWubrg(player1);

        assertThatThrownBy(() -> castForFistsCost(() -> harness.castArtifact(player1, 0, 6)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A Fist of Suns in hand offers no alternative cost")
    void fistInHandDoesNotOfferItsAlternativeCost() {
        harness.setHand(player1, List.of(new Tyrranax(), new FistOfSuns()));
        addWubrg(player1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A cast request forcing Fist of Suns' cost also pays the kicker it announces")
    void forcedWubrgCastRequestKeepsItsKicker() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new BurstLightning()));
        addWubrg(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                .targetId(player2.getId()).kicked(true).alternateCost(true).build());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A cast request forcing Fist of Suns' cost pays no life for the Phyrexian mana of the mana cost it replaces")
    void forcedWubrgCastRequestPaysNoPhyrexianLife() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new GitaxianProbe()));
        addWubrg(player1);
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                .targetId(player2.getId()).phyrexianLifeCount(1).alternateCost(true).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertWubrgSpent();
    }

    @Test
    @DisplayName("A cast request forcing Fist of Suns' cost on an {X} spell that names no X casts it with X 0")
    void forcedWubrgCastRequestOfXSpellNamingNoXHasXZero() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Blaze()));
        addWubrg(player1);
        harness.ensurePriority(player1);

        dispatchForcedCast(null, player2.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isZero());
        assertWubrgSpent();
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A cast request forcing Fist of Suns' cost on an {X} spell is refused when it names an X other than 0")
    void forcedWubrgCastRequestOfXSpellRefusesNonZeroX() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new Blaze()));
        addWubrg(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> dispatchForcedCast(2, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A cast request naming Fist of Suns' cost casts an adventurer card's creature for WUBRG")
    void adventurerCreatureFaceCastRequestPaysWubrg() {
        setUpRealmCloakedGiant();

        dispatchGiant(false, false, fistsCostId());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastWithAdventure()).isFalse());
        assertWubrgSpent();
    }

    @Test
    @DisplayName("An Adventure cast request naming Fist of Suns' cost casts the Adventure for WUBRG")
    void adventureCastRequestPaysWubrg() {
        setUpRealmCloakedGiant();

        dispatchGiant(true, false, fistsCostId());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastWithAdventure()).isTrue());
        assertWubrgSpent();
    }

    @Test
    @DisplayName("A cast request that names no cost and can't pay the mana cost isn't cast for Fist of Suns' cost")
    void unnamedCastRequestDoesNotFallBackToWubrg() {
        setUpRealmCloakedGiant();

        assertThatThrownBy(() -> dispatchGiant(false, false, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5);
    }

    @Test
    @DisplayName("An Adventure cast request forcing an unnamed alternative cost pays WUBRG though the mana cost is payable")
    void adventureCastRequestForcingAlternativeCostPaysWubrg() {
        setUpRealmCloakedGiant();
        harness.addMana(player1, ManaColor.WHITE, 1);

        dispatchGiant(true, true, null);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastWithAdventure()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("A card with a printed alternative cost and an affordable mana cost can be cast for WUBRG by naming it")
    void namedWubrgCastOfCardWithPrintedAlternativeCostAndAffordableManaCost() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new GoblinHeelcutter()));
        addWubrg(player1);

        harness.castForAlternativeCost(player1, 0, fistsCostId(), List.of());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isDashCostPaid()).isFalse());
        assertWubrgSpent();
    }

    private void dispatchForcedCast(Integer xValue, UUID targetId) {
        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0).xValue(xValue)
                .targetId(targetId).alternateCost(true).build());
    }

    private void setUpRealmCloakedGiant() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new RealmCloakedGiant()));
        addWubrg(player1);
        harness.ensurePriority(player1);
    }

    private void dispatchGiant(boolean adventure, boolean alternateCost, String alternativeCostId) {
        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                .adventure(adventure ? true : null).alternateCost(alternateCost ? true : null).build()
                .withAlternativeCostId(alternativeCostId));
    }

    private String fistsCostId() {
        return harness.permanentAlternativeCostId(player1, "Fist of Suns");
    }

    private void castForFistsCost(Runnable cast) {
        harness.castNaming(fistsCostId(), cast);
    }

    private void addWubrg(Player player) {
        harness.addMana(player, ManaColor.WHITE, 1);
        harness.addMana(player, ManaColor.BLUE, 1);
        harness.addMana(player, ManaColor.BLACK, 1);
        harness.addMana(player, ManaColor.RED, 1);
        harness.addMana(player, ManaColor.GREEN, 1);
    }

    private void assertWubrgSpent() {
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @CardUsed({HiredHexblade.class, WilyGoblin.class})
    @DisplayName("Mana from a Treasure spent on its cost was spent to cast the spell")
    void treasureManaSpentOnItsCost() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new WilyGoblin(), new HiredHexblade()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        addWubrg(player1);
        gd.playerManaPools.get(player1.getId()).remove(ManaColor.RED);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId())
                .indexOf(findPermanent(player1, "Treasure")), null, null);
        harness.handleListChoice(player1, "RED");

        castForFistsCost(() -> harness.castCreature(player1, 0));
        assertWubrgSpent();
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed(VerdelothTheAncient.class)
    @DisplayName("A kicker's {X} is paid beside its cost")
    void kickerXIsPaidBesideItsCost() {
        harness.addToBattlefield(player1, new FistOfSuns());
        harness.setHand(player1, List.of(new VerdelothTheAncient()));
        addWubrg(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player1);
        CastRequest kicked = CastRequest.forCard(0).kicked(true).xValue(2).build();

        assertThatThrownBy(() -> castForFistsCost(() -> gs.playCard(gd, player1, kicked)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Not enough mana");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(6);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castForFistsCost(() -> gs.playCard(gd, player1, kicked));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Saproling")).isEqualTo(2);
    }
}
