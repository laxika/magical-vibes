package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.a.AncientTomb;
import com.github.laxika.magicalvibes.cards.a.ArcticTreeline;
import com.github.laxika.magicalvibes.cards.c.CityOfBrass;
import com.github.laxika.magicalvibes.cards.c.CudgelTroll;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarvestMage;
import com.github.laxika.magicalvibes.cards.h.HauntingWind;
import com.github.laxika.magicalvibes.cards.h.HyldaOfTheIcyCrown;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.l.LiquimetalCoating;
import com.github.laxika.magicalvibes.cards.m.ManaFlare;
import com.github.laxika.magicalvibes.cards.m.ManaReflection;
import com.github.laxika.magicalvibes.cards.m.Manabarbs;
import com.github.laxika.magicalvibes.cards.m.Mossdog;
import com.github.laxika.magicalvibes.cards.o.OppressiveRays;
import com.github.laxika.magicalvibes.cards.r.RealityTwist;
import com.github.laxika.magicalvibes.cards.s.SerraBestiary;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcticTreeline.class, HarvestMage.class, Mossdog.class, SnowCoveredForest.class, Piracy.class,
        AncientTomb.class, CityOfBrass.class, CudgelTroll.class, DryadArbor.class, Forest.class, GrizzlyBears.class,
        InfernalDarkness.class, ManaReflection.class, RealityTwist.class, Plains.class, TropicalIsland.class,
        Manabarbs.class, HyldaOfTheIcyCrown.class, ManaFlare.class, HauntingWind.class, LiquimetalCoating.class,
        SerraBestiary.class, TurnToFrog.class, OppressiveRays.class})
class PiracyTest extends BaseCardTest {

    private void castPiracy() {
        harness.castFromHand(player1, new Piracy(), "{U}{U}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Spell-only mana from an opponent's land that needs a color choice records that land's traits")
    void foreignAnyColorLandManaRecordsItsSourceTraits() {
        Permanent city = harness.addToBattlefieldAndReturn(player2, new CityOfBrass());
        castPiracy();

        harness.tapForeignLandForMana(player1, city.getId());
        harness.handleListChoice(player1, "BLUE");

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.MULTICOLORED, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Spell-only mana from an opponent's snow dual land records that a snow source produced it")
    void foreignSnowDualLandManaIsSnowMana() {
        Permanent treeline = harness.addToBattlefieldAndReturn(player2, new ArcticTreeline());
        castPiracy();

        harness.tapForeignLandForMana(player1, treeline.getId());
        harness.handleListChoice(player1, "GREEN");

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A snow land tapped through Piracy under Harvest Mage makes snow spell-only mana of the chosen color")
    void foreignSnowLandUnderHarvestMageMakesSnowMana() {
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new HarvestMage());
        mage.setSummoningSick(false);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new SnowCoveredForest());
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        castPiracy();

        harness.tapForeignLandForMana(player1, forest.getId());
        harness.handleListChoice(player1, "BLUE");

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.BASIC_LAND, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting Piracy lets its controller tap lands they don't control")
    void grantsForeignTapPermission() {
        castPiracy();

        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(),
                MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Tapping an opponent's land produces spell-only mana in your pool")
    void tapsOpponentLandForSpellOnlyMana() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();

        harness.tapForeignLandForMana(player1, forest.getId());

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(forest.isTapped()).isTrue();
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Land-mana replacements apply to a land tapped through Piracy, and its mana stays spell-only")
    void landManaReplacementsApplyToForeignLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addToBattlefield(player2, new InfernalDarkness());
        harness.addToBattlefield(player1, new ManaReflection());
        castPiracy();

        harness.tapForeignLandForMana(player1, forest.getId());

        // Infernal Darkness makes it {B}; Mana Reflection doubles the mana its controller taps for.
        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLACK)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.BLACK)).isEqualTo(2);
        assertThat(pool.get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("The player tapping through Piracy orders competing land-mana replacements")
    void tappingPlayerOrdersForeignLandReplacements() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.addToBattlefield(player2, new InfernalDarkness());
        harness.addToBattlefield(player2, new RealityTwist());
        castPiracy();

        harness.tapForeignLandForMana(player1, plains.getId());

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Infernal Darkness")).findFirst().orElseThrow());

        // Infernal Darkness first, then Reality Twist turns the Plains' mana into {R}.
        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.RED)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Piracy can tap an opponent's land with an activated mana ability")
    void tapsOpponentLandWithActivatedManaAbility() {
        harness.setLife(player1, 20);
        Permanent ancientTomb = harness.addToBattlefieldAndReturn(player2, new AncientTomb());
        castPiracy();

        harness.tapForeignLandForMana(player1, ancientTomb.getId());

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(ancientTomb.isTapped()).isTrue();
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Mana already in the pool stays unrestricted when an opponent's land's mana ability adds spell-only mana")
    void activatedManaAbilityLeavesManaAlreadyInThePoolUnrestricted() {
        harness.setLife(player1, 20);
        Permanent ancientTomb = harness.addToBattlefieldAndReturn(player2, new AncientTomb());
        castPiracy();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.tapForeignLandForMana(player1, ancientTomb.getId());

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("Spell-only mana from an opponent's land creature is creature mana")
    void foreignLandCreatureManaIsCreatureMana() {
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        arbor.setSummoningSick(false);
        castPiracy();

        harness.tapForeignLandForMana(player1, arbor.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Spell-only mana can be spent to cast a spell")
    void spellOnlyManaCastsASpell() {
        Permanent forest1 = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent forest2 = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();

        harness.tapForeignLandForMana(player1, forest1.getId());
        harness.tapForeignLandForMana(player1, forest2.getId());

        // Grizzly Bears costs {1}{G}; both green mana comes from the tapped opponent Forests
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(0);
    }

    @Test
    @DisplayName("Spell-only mana cannot pay an activated ability's cost")
    void spellOnlyManaCannotPayActivatedAbility() {
        Permanent troll = addCreatureReady(player1, new CudgelTroll());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();

        harness.tapForeignLandForMana(player1, forest.getId());

        // Cudgel Troll's "{G}: Regenerate" cannot be paid with Piracy's spell-only mana
        int trollIndex = gd.playerBattlefields.get(player1.getId()).indexOf(troll);
        assertThatThrownBy(() -> harness.activateAbility(player1, trollIndex, null, null))
                .isInstanceOf(IllegalStateException.class);

        // The spell-only mana is left untouched after the failed activation
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot tap a land you don't control without Piracy")
    void cannotTapForeignLandWithoutPiracy() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Piracy does not let you tap your own lands via the foreign-tap action")
    void cannotTapOwnLandViaForeignTap() {
        Permanent ownForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, ownForest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Piracy only grants foreign-land permission to its controller")
    void onlyControllerCanTapForeignLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player2, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Permission to tap foreign lands wears off at end of turn")
    void permissionClearedAtEndOfTurn() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();

        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(),
                MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect.class)).isTrue();

        harness.inMutationScope(() -> {
            GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd);
            gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        });

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
    @Test
    @DisplayName("Mana chosen from an opponent's City of Brass remains spell-only")
    void chosenColorManaCannotPayActivatedAbility() {
        Permanent troll = addCreatureReady(player1, new CudgelTroll());
        Permanent city = harness.addToBattlefieldAndReturn(player2, new CityOfBrass());
        castPiracy();

        harness.tapForeignLandForMana(player1, city.getId());
        harness.handleListChoice(player1, "GREEN");
        resolveAllTriggers();

        int trollIndex = gd.playerBattlefields.get(player1.getId()).indexOf(troll);
        assertThatThrownBy(() -> harness.activateAbility(player1, trollIndex, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Piracy cannot bypass a land creature's summoning sickness")
    void cannotTapSummoningSickLandCreature() {
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, arbor.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(arbor.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Piracy can't tap an opponent's land creature whose {T} abilities can't be activated")
    void cannotTapLandCreatureWithLockedTapAbilities() {
        Permanent arbor = addCreatureReady(player2, new DryadArbor());
        attach(player1, new SerraBestiary(), arbor);
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, arbor.getId()))
                .isInstanceOf(GameActionException.class);
        assertThat(arbor.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Piracy can't tap an opponent's land creature that lost its abilities")
    void cannotTapLandCreatureWithoutAbilities() {
        Permanent arbor = addCreatureReady(player2, new DryadArbor());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, arbor.getId());
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, arbor.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(arbor.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tapping an opponent's land through Piracy costs what an activation tax adds to its mana ability")
    void paysActivationTaxForForeignLand() {
        Permanent arbor = addCreatureReady(player2, new DryadArbor());
        attach(player2, new OppressiveRays(), arbor);
        castPiracy();

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, arbor.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(arbor.isTapped()).isFalse();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.tapForeignLandForMana(player1, arbor.getId());

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(arbor.isTapped()).isTrue();
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    private void attach(Player controller, Card aura, Permanent host) {
        harness.addToBattlefieldAndReturn(controller, aura).setAttachedTo(host.getId());
    }

    @Test
    @DisplayName("Piracy cannot tap an already tapped opposing land again")
    void cannotTapOpponentLandTwice() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();
        harness.tapForeignLandForMana(player1, forest.getId());

        assertThatThrownBy(() -> harness.tapForeignLandForMana(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A land tapped through Piracy for a chosen basic land type's color triggers land-tap abilities once it is chosen")
    void foreignDualLandTriggersLandTapAbilitiesOnceItsColorIsChosen() {
        harness.addToBattlefield(player2, new Manabarbs());
        harness.addToBattlefield(player2, new ManaFlare());
        Permanent island = harness.addToBattlefieldAndReturn(player2, new TropicalIsland());
        castPiracy();
        harness.setLife(player1, 20);

        harness.tapForeignLandForMana(player1, island.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.handleListChoice(player1, "BLUE");

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Tapping an opponent's land creature through Piracy is tapping a creature an opponent controls")
    void foreignLandCreatureTriggersYouTapAnOpponentsCreature() {
        harness.addToBattlefield(player1, new HyldaOfTheIcyCrown());
        Permanent arbor = addCreatureReady(player2, new DryadArbor());
        castPiracy();
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.tapForeignLandForMana(player1, arbor.getId());
        harness.passPriority(player1);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() instanceof HyldaOfTheIcyCrown);
    }

    @Test
    @DisplayName("An opponent's artifact land tapped through Piracy becomes tapped under its controller (Haunting Wind)")
    void foreignArtifactLandBecomesTapped() {
        harness.addToBattlefield(player2, new HauntingWind());
        harness.addToBattlefield(player1, new LiquimetalCoating());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castPiracy();
        harness.activateAbility(player1, 0, null, forest.getId());
        resolveAllTriggers();
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        assertThat(gqs.isArtifact(gd, forest)).isTrue();

        harness.tapForeignLandForMana(player1, forest.getId());

        resolveAllTriggers();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }
}
