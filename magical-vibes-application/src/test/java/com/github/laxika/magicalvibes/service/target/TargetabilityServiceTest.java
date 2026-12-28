package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.cards.a.ArtifactWard;
import com.github.laxika.magicalvibes.cards.c.CanopyCover;
import com.github.laxika.magicalvibes.cards.d.Darkpact;
import com.github.laxika.magicalvibes.cards.g.GaeasRevenge;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.IcyManipulator;
import com.github.laxika.magicalvibes.cards.k.KarplusanStrider;
import com.github.laxika.magicalvibes.cards.k.KayaBaneOfTheDead;
import com.github.laxika.magicalvibes.cards.n.NivMizzetGuildpact;
import com.github.laxika.magicalvibes.cards.p.PeaceTalks;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.r.RollingTemblor;
import com.github.laxika.magicalvibes.cards.r.RunedHalo;
import com.github.laxika.magicalvibes.cards.r.RunicRepetition;
import com.github.laxika.magicalvibes.cards.s.ShannaSisaysLegacy;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VeilOfSummer;
import com.github.laxika.magicalvibes.cards.v.VoiceOfLaw;
import com.github.laxika.magicalvibes.cards.v.VoiceOfTruth;
import com.github.laxika.magicalvibes.cards.w.WallOfShadows;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArtifactWard.class, CanopyCover.class, Darkpact.class, GaeasRevenge.class, GrizzlyBears.class, HillGiant.class,
        IcyManipulator.class, KarplusanStrider.class, KayaBaneOfTheDead.class, NivMizzetGuildpact.class, PeaceTalks.class, ProdigalSorcerer.class, RollingTemblor.class,
        RunedHalo.class, RunicRepetition.class, ShannaSisaysLegacy.class, Shock.class, VeilOfSummer.class, VoiceOfLaw.class, VoiceOfTruth.class,
        WallOfShadows.class})
@DisplayName("Targetability")
class TargetabilityServiceTest extends BaseCardTest {

    private static final List<CardEffect> ANY_TARGET = List.of(DealDamageEffect.toAnyTarget(1));

    private TargetabilityService targetability;

    @BeforeEach
    void findService() {
        targetability = GameTestEngineContext.get().getBean(TargetabilityService.class);
    }

    private String reason(Permanent target, TargetSource source) {
        return targetability.reason(gd, target, source).map(GameText::renderPublic).orElse(null);
    }

    private TargetSource trigger(Card card, Permanent source) {
        return targetability.triggeredAbility(gd, card, source == null ? null : source.getId(), player1.getId(),
                ANY_TARGET, null);
    }

    private TargetSource activated(Card card, UUID controllerId) {
        return targetability.activatedAbility(gd, card, null, controllerId, ANY_TARGET, List.of());
    }

    private StackEntry abilityOf(Card card, Permanent source, UUID targetId) {
        StackEntry entry = TestStackDoor.triggered(card, player1.getId(), "Test ability", ANY_TARGET, targetId,
                source == null ? null : source.getId());
        TestStackDoor.enqueue(gd, entry);
        return entry;
    }

    @Nested
    @DisplayName("The source of an ability")
    class AbilitySource {

        @Test
        @DisplayName("An ability an Aura gives a creature is judged as the creature's, not the Aura's")
        void grantedAbilityIsTheCreatures() {
            Permanent creature = addCreatureReady(player1, new HillGiant());
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());

            TargetSource source = trigger(new CanopyCover(), creature);

            assertThat(source.permanent()).isSameAs(creature);
            assertThat(source.card()).isSameAs(creature.getCard());
            assertThat(reason(proRed, source)).isEqualTo("Voice of Law has protection from red");
        }

        @Test
        @DisplayName("A permanent is judged by the colors it has now")
        void livePermanentHasItsCurrentColors() {
            Permanent creature = addCreatureReady(player1, new HillGiant());
            harness.setColors(creature, CardColor.WHITE);
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());
            Permanent proWhite = addCreatureReady(player2, new VoiceOfTruth());

            TargetSource source = trigger(creature.getCard(), creature);

            assertThat(reason(proRed, source)).isNull();
            assertThat(reason(proWhite, source)).isEqualTo("Voice of Truth has protection from white");
        }

        @Test
        @DisplayName("A permanent that left is judged by the colors it had as it last existed")
        void departedPermanentHasItsLastKnownColors() {
            Permanent creature = addCreatureReady(player1, new HillGiant());
            harness.setColors(creature, CardColor.WHITE);
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());
            Permanent proWhite = addCreatureReady(player2, new VoiceOfTruth());
            StackEntry atRed = abilityOf(creature.getCard(), creature, proRed.getId());
            StackEntry atWhite = abilityOf(creature.getCard(), creature, proWhite.getId());
            harness.sacrifice(creature);

            TargetSource source = targetability.of(gd, atRed, null);

            assertThat(source.permanent().getId()).isEqualTo(creature.getId());
            assertThat(source.colors()).containsExactly(CardColor.WHITE);
            assertThat(reason(proWhite, source)).isEqualTo("Voice of Truth has protection from white");
            assertThat(harness.getTargetLegalityService().isTargetIllegalOnResolution(gd, atWhite)).isTrue();
            assertThat(harness.getTargetLegalityService().isTargetIllegalOnResolution(gd, atRed)).isFalse();
        }

        @Test
        @DisplayName("A card with an ability in a hand or a graveyard is judged as the card")
        void cardOutsideTheBattlefieldIsTheSource() {
            Card giant = new HillGiant();
            harness.setGraveyard(player1, List.of(giant));
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());

            TargetSource source = activated(giant, player1.getId());

            assertThat(source.permanent()).isNull();
            assertThat(reason(proRed, source)).isEqualTo("Voice of Law has protection from red");
        }

        @Test
        @DisplayName("An emblem has no color, so protection from a color doesn't stop its ability")
        void emblemIsColorless() {
            Card emblem = new Card();
            emblem.setName("Emblem");
            emblem.setType(CardType.EMBLEM);
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());
            Permanent nonGreenOnly = addCreatureReady(player2, new GaeasRevenge());

            TargetSource source = trigger(emblem, null);

            assertThat(source.colors()).isEmpty();
            assertThat(reason(proRed, source)).isNull();
            assertThat(reason(nonGreenOnly, source))
                    .isEqualTo("Gaea's Revenge can't be the target of non-green spells or abilities");
        }

        @Test
        @DisplayName("A spell on the stack with a triggered ability is judged as the spell")
        void spellOnTheStackIsTheSource() {
            Card shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castInstant(player1, 0, player2.getId());
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());

            TargetSource source = targetability.of(gd, abilityOf(shock, null, proRed.getId()), null);

            assertThat(source.permanent()).isNull();
            assertThat(source.isSpell()).isFalse();
            assertThat(reason(proRed, source)).isEqualTo("Voice of Law has protection from red");
        }
    }

    @Nested
    @DisplayName("Restrictions on a permanent")
    class Restrictions {

        @Test
        @DisplayName("\"Abilities your opponents control\" stops their abilities, not their spells or its controller's")
        void opponentsAbilities() {
            Permanent shanna = addCreatureReady(player2, new ShannaSisaysLegacy());
            Permanent giant = addCreatureReady(player1, new HillGiant());

            assertThat(reason(shanna, trigger(giant.getCard(), giant)))
                    .isEqualTo("Shanna, Sisay's Legacy can't be the target of abilities opponents control");
            assertThat(reason(shanna, targetability.spell(gd, new Shock(), player1.getId()))).isNull();
            assertThat(reason(shanna, activated(new HillGiant(), player2.getId()))).isNull();
        }

        @Test
        @DisplayName("\"Spells of a color\" stops those spells, not abilities of sources of that color")
        void spellsOfAColor() {
            Permanent strider = addCreatureReady(player2, new KarplusanStrider());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            harness.setColors(giant, CardColor.BLUE);

            assertThat(reason(strider, trigger(giant.getCard(), giant))).isNull();
            assertThat(reason(strider, targetability.spell(gd, new VeilOfSummer(), player1.getId()))).isNull();
            assertThat(reason(strider, targetability.spell(gd, new Card() {
                {
                    setName("Blue spell");
                    setType(CardType.INSTANT);
                    setColors(List.of(CardColor.BLUE));
                }
            }, player2.getId()))).isEqualTo("Karplusan Strider can't be the target of blue spells");
        }

        @Test
        @DisplayName("An Aura's restriction names its own controller's opponents")
        void auraRestrictionFollowsTheAurasController() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent cover = harness.addToBattlefieldAndReturn(player1, new CanopyCover());
            cover.setAttachedTo(bears.getId());

            assertThat(reason(bears, activated(new HillGiant(), player2.getId())))
                    .isEqualTo("Grizzly Bears can't be the target of spells or abilities opponents control");
            assertThat(reason(bears, activated(new HillGiant(), player1.getId()))).isNull();
        }

        @Test
        @DisplayName("An Aura's restriction on abilities of artifact sources stops only those")
        void artifactSources() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent ward = harness.addToBattlefieldAndReturn(player2, new ArtifactWard());
            ward.setAttachedTo(bears.getId());
            Permanent icy = harness.addToBattlefieldAndReturn(player2, new IcyManipulator());

            assertThat(reason(bears, activated(icy.getCard(), player2.getId())))
                    .isEqualTo("Grizzly Bears can't be the target of abilities from artifact sources");
            assertThat(reason(bears, activated(new HillGiant(), player2.getId()))).isNull();
        }

        @Test
        @DisplayName("Hexproof from multicolored stops an opponent's multicolored source until hexproof is ignored")
        void hexproofFromMulticolored() {
            Permanent niv = addCreatureReady(player2, new NivMizzetGuildpact());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            assertThat(reason(niv, trigger(giant.getCard(), giant))).isNull();
            harness.setColors(giant, CardColor.RED, CardColor.WHITE);

            assertThat(reason(niv, trigger(giant.getCard(), giant)))
                    .isEqualTo("Niv-Mizzet, Guildpact has hexproof from multicolored");
            harness.addToBattlefield(player1, new KayaBaneOfTheDead());
            assertThat(reason(niv, trigger(giant.getCard(), giant))).isNull();
        }

        @Test
        @DisplayName("Wall of Shadows stops any kind of ability that can target only Walls")
        void onlyWalls() {
            Permanent wall = addCreatureReady(player2, new WallOfShadows());
            Card giant = new HillGiant();
            var walls = new PermanentPredicateTargetFilter(new PermanentHasSubtypePredicate(CardSubtype.WALL), "Wall");

            assertThat(reason(wall, targetability.triggeredAbility(gd, giant, (UUID) null, player1.getId(), ANY_TARGET, walls)))
                    .isEqualTo("Wall of Shadows can't be targeted by spells or abilities that can target only Walls");
            assertThat(reason(wall, targetability.triggeredAbility(gd, giant, (UUID) null, player1.getId(), ANY_TARGET, null)))
                    .isNull();
        }
    }

    @Nested
    @DisplayName("Players")
    class Players {

        private String playerReason(TargetSource source) {
            return targetability.playerReason(gd, player2.getId(), source).map(GameText::renderPublic).orElse(null);
        }

        @Test
        @DisplayName("Protection from a card name is judged by the source of a granted ability")
        void protectionFromAName() {
            Permanent halo = harness.addToBattlefieldAndReturn(player2, new RunedHalo());
            halo.setChosenName("Hill Giant");
            Permanent giant = addCreatureReady(player1, new HillGiant());

            assertThat(playerReason(trigger(new CanopyCover(), giant)))
                    .endsWith(" has protection from Hill Giant and can't be targeted");
            assertThat(playerReason(trigger(new GrizzlyBears(), null))).isNull();
        }

        @Test
        @DisplayName("Hexproof from a color is lifted by an effect that ignores the player's hexproof")
        void hexproofFromAColor() {
            harness.setHand(player2, List.of(new VeilOfSummer()));
            harness.addMana(player2, ManaColor.GREEN, 1);
            harness.forceActivePlayer(player2);
            harness.castAndResolveInstant(player2, 0);
            Permanent giant = addCreatureReady(player1, new HillGiant());
            assertThat(playerReason(trigger(giant.getCard(), giant))).isNull();
            harness.setColors(giant, CardColor.BLUE);

            assertThat(playerReason(trigger(giant.getCard(), giant))).endsWith(" has hexproof from blue");
            harness.addToBattlefield(player1, new KayaBaneOfTheDead());
            assertThat(playerReason(trigger(giant.getCard(), giant))).isNull();
        }

        @Test
        @DisplayName("Peace Talks stops spells and activated abilities, not triggered ones")
        void peaceTalks() {
            harness.castFromHand(player1, new PeaceTalks(), "{1}{W}");
            harness.passBothPriorities();
            Card giant = new HillGiant();
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());

            String stopped = "Players and permanents can't be the targets of spells or activated abilities";
            assertThat(playerReason(activated(giant, player1.getId()))).isEqualTo(stopped);
            assertThat(playerReason(targetability.spell(gd, new Shock(), player1.getId()))).isEqualTo(stopped);
            assertThat(reason(bears, activated(giant, player1.getId()))).isEqualTo(stopped);
            assertThat(playerReason(trigger(giant, null))).isNull();
            assertThat(reason(bears, trigger(giant, null))).isNull();
            assertThat(harness.getTargetLegalityService().isLegalNewTarget(gd,
                    abilityOf(giant, null, player2.getId()), 0, bears.getId())).isTrue();
        }
    }

    @Nested
    @DisplayName("The targets offered to players and the AI")
    class OfferedTargets {

        private final ValidTargetService lists = GameTestEngineContext.get().getBean(ValidTargetService.class);

        private ValidTargetsResponse offered(Card card) {
            return lists.computeValidTargetsForAbility(gd, card, card.getActivatedAbilities().getFirst(), player1.getId(), 0, List.of(), null);
        }

        @Test
        @DisplayName("A player with protection from the source is offered to neither an ability nor a spell")
        void playerWithProtection() {
            Permanent halo = harness.addToBattlefieldAndReturn(player2, new RunedHalo());
            Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
            assertThat(offered(sorcerer.getCard()).validPlayerIds()).contains(player2.getId());

            halo.setChosenName("Prodigal Sorcerer");
            assertThat(offered(sorcerer.getCard()).validPlayerIds()).containsExactly(player1.getId());

            halo.setChosenName("Shock");
            assertThat(lists.computeValidTargetsForSpell(gd, new Shock(), player1.getId(), List.of()).validPlayerIds())
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("An ability of a card that isn't a permanent is offered no permanent with protection from the card")
        void sourceThatIsNoPermanent() {
            Permanent proRed = addCreatureReady(player2, new VoiceOfLaw());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Card card = new ProdigalSorcerer();
            assertThat(offered(card).validPermanentIds()).containsExactlyInAnyOrder(proRed.getId(), bears.getId());

            card.setColor(CardColor.RED);
            card.setColors(List.of(CardColor.RED));
            assertThat(offered(card).validPermanentIds()).containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Peace Talks doesn't take the new targets of a triggered ability away")
        void peaceTalks() {
            Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            harness.castFromHand(player1, new PeaceTalks(), "{1}{W}");
            harness.passBothPriorities();

            assertThat(offered(sorcerer.getCard()).allTargetIds()).isEmpty();
            ValidTargetsResponse newTargets = lists.computeNewTargetsForAbility(gd,
                    abilityOf(new HillGiant(), null, player2.getId()), null, player1.getId());
            assertThat(newTargets.validPermanentIds()).contains(bears.getId());
            assertThat(newTargets.validPlayerIds()).contains(player2.getId());
        }
    }

    @Nested
    @DisplayName("Castability of a spell that targets a card in exile")
    class ExileTargets {

        private boolean castable(Card spell) {
            harness.setHand(player1, List.of(spell));
            harness.addMana(player1, ManaColor.BLUE, 3);
            harness.addMana(player1, ManaColor.BLACK, 3);
            return harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()).contains(0);
        }

        @Test
        @DisplayName("One that needs a target can't be cast without one (CR 601.2c)")
        void needsATarget() {
            assertThat(castable(new RunicRepetition())).isFalse();
            harness.setExile(player1, List.of(new GrizzlyBears()));
            assertThat(castable(new RunicRepetition())).isFalse();
            harness.setExile(player1, List.of(new RollingTemblor()));
            assertThat(castable(new RunicRepetition())).isTrue();
        }

        @Test
        @DisplayName("One with up to one target can be cast without any")
        void upToOneTarget() {
            Card spell = new RunicRepetition();
            Card upToOne = new Card();
            upToOne.setName("Up to One");
            upToOne.setType(CardType.SORCERY);
            upToOne.setManaCost("{2}{U}");
            upToOne.target(0, 1).addSpellEffect(spell.getSpellEffects().getFirst());

            assertThat(castable(upToOne)).isTrue();
        }

        @Test
        @DisplayName("One that targets a card in the ante can be cast once there is one")
        void cardInTheAnte() {
            assertThat(castable(new Darkpact())).isFalse();
            gd.addToAnte(player1.getId(), new GrizzlyBears());
            assertThat(castable(new Darkpact())).isTrue();
        }
    }
}
