package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationUseKey;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Finds the object an {@link ActivationSource} names in the game and lists the activated abilities it has in its zone
 * (CR 113.6), so an activation reads the card, its controller and its abilities the same way whatever zone it is
 * activated from. A source that is no longer where the request says is refused.
 *
 * <p>Sources resolved here: a permanent on the battlefield (its {@link Zone#BATTLEFIELD} abilities, those static effects
 * grant it and those it gained until a time, less the abilities it lost), a card in its owner's graveyard (its {@link Zone#GRAVEYARD} abilities and those granted to
 * it), a card in its owner's hand (its {@link Zone#HAND} abilities and those granted to it), a spell on the stack (its
 * {@link Zone#STACK} abilities), a card in exile (its {@link Zone#EXILE} abilities), a card in its owner's command zone
 * (its {@link Zone#COMMAND} abilities), a card in its owner's library (its library ninjutsu) and an emblem in the command
 * zone (its abilities, CR 114.4). None of them is a permanent (CR 109.2).
 */
@Service
public class ActivationSources {

    private final GameQueryService gameQueryService;

    public ActivationSources(@Lazy GameQueryService gameQueryService) {
        this.gameQueryService = gameQueryService;
    }

    /**
     * The object an activation is made from, found in the game.
     *
     * @param source       the request's source
     * @param card         the card whose ability is activated
     * @param permanent    the permanent whose ability it is, or {@code null} for a card that isn't on the battlefield
     * @param spell        the spell on the stack whose ability it is, or {@code null}
     * @param controllerId the object's controller, or its owner when it has none (CR 602.2)
     * @param ownerId      the card's owner
     * @param useKey       the object a restriction on the ability's use counts (CR 602.5b), as it is now: the stay
     *                     it is activated from, even once a cost moves it (CR 400.7)
     * @param abilities    the activated abilities the object has in its zone, as the client lists them
     */
    public record ResolvedSource(ActivationSource source, Card card, Permanent permanent, StackEntry spell,
                                 UUID controllerId, UUID ownerId, ActivationUseKey useKey,
                                 List<ActivatedAbility> abilities) {

        /** The zone the ability is activated from. */
        public Zone zone() {
            return source.zone();
        }

        /** The ability at {@code abilityIndex} among {@link #abilities()}. */
        public ActivatedAbility ability(int abilityIndex) {
            if (abilities.isEmpty() && zone() == Zone.GRAVEYARD) {
                throw new IllegalStateException("Card has no graveyard activated ability");
            }
            if (abilities.isEmpty() && zone() == Zone.HAND) {
                throw new IllegalStateException("Card has no hand-activated ability");
            }
            if (abilityIndex < 0 || abilityIndex >= abilities.size()) {
                throw new IllegalStateException("Invalid ability index");
            }
            return abilities.get(abilityIndex);
        }
    }

    /**
     * Finds {@code source} in {@code gameData}.
     *
     * @throws IllegalStateException when the object is no longer where {@code source} says
     */
    public ResolvedSource resolve(GameData gameData, ActivationSource source) {
        return find(gameData, source).orElseThrow(() -> new IllegalStateException(switch (source) {
            case ActivationSource.OnBattlefield ignored -> "Invalid permanent";
            case ActivationSource.InGraveyard ignored -> "That card is no longer in the graveyard";
            case ActivationSource.InHand ignored -> "That card is no longer in its owner's hand";
            case ActivationSource.OnStack ignored -> "That spell is no longer on the stack";
            case ActivationSource.InLibrary ignored -> "That card is no longer in the library";
            case ActivationSource.InExile ignored -> "That card is no longer in exile";
            case ActivationSource.InCommandZone ignored -> "That card is no longer in the command zone";
            case ActivationSource.OfEmblem ignored -> "Invalid emblem index";
        }));
    }

    /**
     * Finds {@code source} in {@code gameData}, or nothing when the object is no longer where {@code source} says.
     *
     */
    public Optional<ResolvedSource> find(GameData gameData, ActivationSource source) {
        return switch (source) {
            case ActivationSource.OnBattlefield onBattlefield ->
                    Optional.ofNullable(gameQueryService.findPermanentById(gameData, onBattlefield.permanentId()))
                            .map(permanent -> ofPermanent(gameData, permanent));
            case ActivationSource.InGraveyard inGraveyard -> findGraveyardCard(gameData, inGraveyard);
            case ActivationSource.InHand inHand -> findHandCard(gameData, inHand);
            case ActivationSource.OnStack onStack -> findSpell(gameData, onStack);
            case ActivationSource.InLibrary inLibrary -> findLibraryCard(gameData, inLibrary);
            case ActivationSource.InExile inExile -> findExiledCard(gameData, inExile);
            case ActivationSource.InCommandZone inCommandZone -> findCommandZoneCard(gameData, inCommandZone);
            case ActivationSource.OfEmblem ofEmblem -> findEmblem(gameData, ofEmblem);
        };
    }

    /**
     * {@code permanent} as the object its abilities are activated from: controlled by its controller, owned by its
     * card's owner (else the player it was stolen from, else its controller), its uses counted under the permanent.
     */
    public ResolvedSource ofPermanent(GameData gameData, Permanent permanent) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        return new ResolvedSource(new ActivationSource.OnBattlefield(permanent.getId()), permanent.getCard(),
                permanent, null, controllerId, ownerOf(gameData, permanent, controllerId),
                ActivationUseKey.ofPermanent(permanent.getId()), battlefieldAbilities(gameData, permanent));
    }

    /**
     * The owner of {@code permanent} for who may activate its abilities: its card's recorded owner, else the player it
     * was stolen from ({@link GameData#stolenCreatures}), else {@code controllerId}.
     */
    public static UUID ownerOf(GameData gameData, Permanent permanent, UUID controllerId) {
        UUID ownerId = permanent.getCard().getOwnerId();
        if (ownerId == null) {
            ownerId = gameData.stolenCreatures.get(permanent.getId());
        }
        return ownerId != null ? ownerId : controllerId;
    }

    /**
     * Returns the complete list of activated abilities currently available on a permanent: its own
     * printed abilities, as its text now reads (unless it has lost all abilities, and minus any it has lost individually
     * via "loses this ability"), abilities granted by static effects,
     * and temporary/until-next-turn abilities. The list order defines the {@code abilityIndex}
     * used by {@code activateAbility}. Printed abilities that function only in another zone (CR 113.6b:
     * exile, the command zone) are left out, so this list matches the ability list the client shows
     * for a permanent. Because abilities drop out of this list, activation limits are counted by
     * {@link ActivationUseLedger#useIndex}, not by the position here.
     */
    public List<ActivatedAbility> battlefieldAbilities(GameData gameData, Permanent permanent) {
        return gameQueryService.withQueryScope(gameData, () -> battlefieldAbilitiesInScope(gameData, permanent));
    }

    private List<ActivatedAbility> battlefieldAbilitiesInScope(GameData gameData, Permanent permanent) {
        GameQueryService.StaticBonus staticBonus = gameQueryService.computeStaticBonus(gameData, permanent);
        List<ActivatedAbility> printed = TextChangeTransformer.readActivatedAbilities(gameData, permanent);
        List<ActivatedAbility> abilities;
        if (staticBonus.losesAllAbilities()
                || gameQueryService.hasLostAllAbilities(gameData, permanent)
                || gameQueryService.hasLostPrintedAbilities(gameData, permanent)
                && !staticBonus.losesAllNonManaAbilities()
                || permanent.isFaceDown()) {
            // The permanent has lost its own abilities: only the special actions and the granted abilities remain.
            abilities = printed.stream().filter(ActivatedAbility::isSpecialAction)
                    .collect(Collectors.toCollection(ArrayList::new));
        } else if (staticBonus.losesAllNonManaAbilities()) {
            abilities = printed.stream()
                    .filter(ability -> ability.isSpecialAction() || AbilityActivationService.isManaAbility(ability))
                    .collect(Collectors.toCollection(ArrayList::new));
        } else {
            abilities = new ArrayList<>(printed);
        }
        abilities.addAll(staticBonus.grantedActivatedAbilities());
        abilities.removeIf(ability -> gameData.hasLostActivatedAbility(permanent.getId(), ability));
        abilities.addAll(gameQueryService.missingIntrinsicManaAbilities(gameData, permanent, abilities));
        return abilities;
    }

    private Optional<ResolvedSource> findGraveyardCard(GameData gameData, ActivationSource.InGraveyard source) {
        return gameData.playerGraveyards.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(candidate -> candidate.getId().equals(source.cardId()))
                .findFirst()
                .map(card -> new ResolvedSource(source, card, null, null, source.ownerId(), source.ownerId(),
                        ActivationUseKey.ofCard(gameData, card.getId(), Zone.GRAVEYARD),
                        graveyardAbilities(gameData, card, source.ownerId())));
    }

    /**
     * The activated abilities {@code card} has in {@code ownerId}'s graveyard, as the client lists them: its own
     * graveyard abilities, then those static effects on the battlefield grant it (Varolz, the Scar-Striped's scavenge).
     * A card in a graveyard while graveyard cards have lost all abilities, or one that lost all its abilities
     * perpetually (Patriar's Humiliation), has none.
     */
    public List<ActivatedAbility> graveyardAbilities(GameData gameData, Card card, UUID ownerId) {
        if (gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)
                || perpetuallyLostAllAbilities(gameData, card)) {
            return List.of();
        }
        List<ActivatedAbility> abilities = new ArrayList<>(card.getActivatedAbilities(Zone.GRAVEYARD));
        abilities.addAll(gameQueryService.computeGrantedGraveyardAbilitiesForOwnedCard(gameData, ownerId, card));
        return abilities;
    }

    private Optional<ResolvedSource> findHandCard(GameData gameData, ActivationSource.InHand source) {
        return gameData.playerHands.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(candidate -> candidate.getId().equals(source.cardId()))
                .findFirst()
                .map(card -> new ResolvedSource(source, card, null, null, source.ownerId(), source.ownerId(),
                        ActivationUseKey.ofCard(gameData, card.getId(), Zone.HAND),
                        handAbilities(gameData, card, source.ownerId())));
    }

    /**
     * The activated abilities {@code card} has in {@code ownerId}'s hand, as the client lists them: its own hand
     * abilities (cycling, ninjutsu, forecast, suspend), then those static effects on the battlefield grant it.
     */
    public List<ActivatedAbility> handAbilities(GameData gameData, Card card, UUID ownerId) {
        List<ActivatedAbility> abilities = new ArrayList<>(card.getActivatedAbilities(Zone.HAND));
        abilities.addAll(gameQueryService.computeGrantedHandAbilitiesForOwnedCard(gameData, ownerId, card));
        return abilities;
    }

    /**
     * The ability at {@code abilityIndex} ({@code null} for the first) of the card at {@code handCardIndex} of
     * {@code playerId}'s hand, or nothing when there is no such card or ability.
     */
    public Optional<ActivatedAbility> handAbilityAt(GameData gameData, UUID playerId, int handCardIndex,
                                                    Integer abilityIndex) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        if (handCardIndex < 0 || handCardIndex >= hand.size()) {
            return Optional.empty();
        }
        List<ActivatedAbility> abilities = handAbilities(gameData, hand.get(handCardIndex), playerId);
        int index = abilityIndex != null ? abilityIndex : 0;
        return index >= 0 && index < abilities.size() ? Optional.of(abilities.get(index)) : Optional.empty();
    }

    /**
     * Whether the card lost all its abilities perpetually (Patriar's Humiliation). The loss is recorded against the card
     * identity, so it still holds when the card is in a graveyard.
     */
    private static boolean perpetuallyLostAllAbilities(GameData gameData, Card card) {
        return gameData.perpetualCardBattlefieldEffectGrants.getOrDefault(card.getId(), List.of()).stream()
                .anyMatch(effect -> effect instanceof GrantEffectEffect grant
                        && grant.effect() instanceof LosesAllAbilitiesEffect loss && loss.losesEveryAbility());
    }

    /**
     * A card in exile, which its owner may activate the abilities of (it has no controller, CR 602.2): its
     * {@link Zone#EXILE} abilities (Greater Gargadon, Mister Immortal).
     */
    private static Optional<ResolvedSource> findExiledCard(GameData gameData, ActivationSource.InExile source) {
        return Optional.ofNullable(gameData.findExiledCard(source.cardId()))
                .map(exiled -> new ResolvedSource(source, exiled.card(), null, null, exiled.ownerId(),
                        exiled.ownerId(), ActivationUseKey.ofCard(gameData, exiled.card().getId(), Zone.EXILE),
                        exiled.card().getActivatedAbilities(Zone.EXILE)));
    }

    /** A card in its owner's command zone, with its {@link Zone#COMMAND} abilities (Derevi, Empyrial Tactician). */
    private static Optional<ResolvedSource> findCommandZoneCard(GameData gameData,
                                                                ActivationSource.InCommandZone source) {
        return gameData.playerCommandZones.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(candidate -> candidate.getId().equals(source.cardId()))
                .findFirst()
                .map(card -> new ResolvedSource(source, card, null, null, source.ownerId(), source.ownerId(),
                        ActivationUseKey.ofCard(gameData, card.getId(), Zone.COMMAND),
                        card.getActivatedAbilities(Zone.COMMAND)));
    }

    /**
     * The emblem at {@code source}'s index among its controller's emblems, with its activated abilities (CR 114.4). Its
     * abilities are activated as abilities of the card that made it, which isn't a permanent (CR 109.2); an emblem made
     * by no card has nothing to activate them from. Its uses are counted under that card and the emblem's timestamp,
     * which tell its emblems apart.
     */
    private static Optional<ResolvedSource> findEmblem(GameData gameData, ActivationSource.OfEmblem source) {
        List<Emblem> emblems = gameData.emblems.stream()
                .filter(emblem -> source.controllerId().equals(emblem.controllerId()))
                .toList();
        int index = source.emblemIndex();
        if (index < 0 || index >= emblems.size()) {
            return Optional.empty();
        }
        Emblem emblem = emblems.get(index);
        if (emblem.sourceCard() == null) {
            throw new IllegalStateException("Emblem has no source card");
        }
        Card card = emblem.sourceCard();
        return Optional.of(new ResolvedSource(source, card, null, null, emblem.controllerId(), emblem.controllerId(),
                new ActivationUseKey(card.getId(), Zone.COMMAND, emblem.timestamp()), emblem.activatedAbilities()));
    }

    private static Optional<ResolvedSource> findSpell(GameData gameData, ActivationSource.OnStack source) {
        return gameData.stack.stream()
                .filter(entry -> entry.getCard() != null)
                .filter(entry -> entry.isIdentifiedBy(source.stackCardId()))
                .filter(entry -> entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                        && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY)
                .findFirst()
                .map(spell -> new ResolvedSource(source, spell.getCard(), null, spell, spell.getControllerId(),
                        spell.getOwnerId(), ActivationUseKey.ofCard(gameData, spell.getCard().getId(), Zone.STACK),
                        TextChangeTransformer.transformActivatedAbilities(
                                spell.getCard().getActivatedAbilities(Zone.STACK),
                                TextChangeTransformer.inOrder(gameData.spellTextReplacements.getOrDefault(
                                                spell.getCard().getId(), List.of()),
                                        TextChangeTransformer.globalColorWordReplacements(gameData)))));
    }

    private static Optional<ResolvedSource> findLibraryCard(GameData gameData, ActivationSource.InLibrary source) {
        return gameData.playerDecks.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(candidate -> candidate.getId().equals(source.cardId()))
                .findFirst()
                .map(card -> {
                    LibraryNinjutsuEffect libraryNinjutsu = libraryNinjutsuOf(card);
                    List<ActivatedAbility> abilities = libraryNinjutsu == null ? List.of()
                            : List.of(libraryNinjutsuAbility(card, libraryNinjutsu));
                    return new ResolvedSource(source, card, null, null, source.ownerId(), source.ownerId(),
                            ActivationUseKey.ofCard(gameData, card.getId(), Zone.LIBRARY), abilities);
                });
    }

    /** The library ninjutsu permission {@code card} has, or {@code null}. */
    private static LibraryNinjutsuEffect libraryNinjutsuOf(Card card) {
        return card.getStaticEffects().stream()
                .filter(LibraryNinjutsuEffect.class::isInstance)
                .map(LibraryNinjutsuEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * The library ninjutsu ability of {@code card}: "{@code [cost]}, Shuffle an unblocked attacker you control into its
     * owner's library: Put this card onto the battlefield from your library tapped and attacking", which puts
     * {@code resolutionEffect} on the stack. Its one cost beyond mana, the attacker, is not a cost record: the
     * activation pays it ({@link AbilityActivationPipeline}).
     */
    private static ActivatedAbility libraryNinjutsuAbility(Card card, LibraryNinjutsuEffect resolutionEffect) {
        return new ActivatedAbility(false, resolutionEffect.manaCost(), List.of(resolutionEffect),
                card.getName() + "'s library ninjutsu").withNinjutsu();
    }
}
