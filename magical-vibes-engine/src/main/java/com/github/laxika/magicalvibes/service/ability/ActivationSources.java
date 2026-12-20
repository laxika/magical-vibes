package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationUseKey;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Finds the object an {@link ActivationSource} names in the game and lists the activated abilities it has in its zone
 * (CR 113.6), so an activation reads the card, its controller and its abilities the same way whatever zone it is
 * activated from. A source that is no longer where the request says is refused.
 *
 * <p>Sources resolved here: a spell on the stack (its {@link Zone#STACK} abilities) and a card in its owner's library
 * (its library ninjutsu). The other zones are activated through their own routes in {@link AbilityActivationService}.
 */
@Service
public class ActivationSources {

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
            if (abilityIndex < 0 || abilityIndex >= abilities.size()) {
                throw new IllegalStateException("Invalid ability index");
            }
            return abilities.get(abilityIndex);
        }
    }

    /**
     * Finds {@code source} in {@code gameData}.
     *
     * @throws IllegalStateException when the object is no longer where {@code source} says, or its zone isn't
     *                               activated through this route yet
     */
    public ResolvedSource resolve(GameData gameData, ActivationSource source) {
        return find(gameData, source).orElseThrow(() -> new IllegalStateException(switch (source) {
            case ActivationSource.OnStack ignored -> "That spell is no longer on the stack";
            case ActivationSource.InLibrary ignored -> "That card is no longer in the library";
            default -> "That card is no longer there";
        }));
    }

    /**
     * Finds {@code source} in {@code gameData}, or nothing when the object is no longer where {@code source} says.
     *
     * @throws IllegalStateException when the zone of {@code source} isn't activated through this route yet
     */
    public Optional<ResolvedSource> find(GameData gameData, ActivationSource source) {
        return switch (source) {
            case ActivationSource.OnStack onStack -> findSpell(gameData, onStack);
            case ActivationSource.InLibrary inLibrary -> findLibraryCard(gameData, inLibrary);
            default -> throw new IllegalStateException(
                    "Abilities activated from " + source.zone() + " take their own route");
        };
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
                        spell.getCard().getActivatedAbilities(Zone.STACK)));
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
