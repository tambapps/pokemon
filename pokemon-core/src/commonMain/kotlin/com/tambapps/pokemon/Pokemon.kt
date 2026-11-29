package com.tambapps.pokemon

import kotlin.jvm.JvmInline

@JvmInline
value class PokemonName(val value: String) {

  val normalized get() = PokemonName(PokemonNormalizer.normalize(value))

  val baseNormalized get() = PokemonName(PokemonNormalizer.normalizeToBase(value))

  val pretty: String get() {
    if (!isMega) return PokemonNormalizer.pretty(value)
    val n = normalized.value
    return if (n.contains("-mega-")) {
      val megaIndex = n.indexOf("-mega-")
      val base = n.substring(0, megaIndex)
      val suffix = n.substring(megaIndex + 6) // skip "-mega-"
      "Mega ${PokemonNormalizer.pretty(base)} ${PokemonNormalizer.pretty(suffix)}"
    } else {
      "Mega ${PokemonNormalizer.pretty(n.dropLast(5))}" // drop "-mega"
    }
  }

  fun baseMatches(name: PokemonName) = PokemonNormalizer.baseMatches(value, name.value)

  fun matches(name: PokemonName) = PokemonNormalizer.matches(value, name.value)

  /** The name without its cosmetic form, see [PokemonNormalizer.normalizeIgnoringCosmetics] */
  val cosmeticNormalized get() = PokemonName(PokemonNormalizer.normalizeIgnoringCosmetics(value))

  /** Whether it is the same Pokémon for a player, see [PokemonNormalizer.cosmeticMatches] */
  fun cosmeticMatches(name: PokemonName) = PokemonNormalizer.cosmeticMatches(value, name.value)

  /** Whether this team preview name is the given Pokémon, see [PokemonNormalizer.teamPreviewMatches] */
  fun teamPreviewMatches(name: PokemonName) = PokemonNormalizer.teamPreviewMatches(value, name.value)

  val isMega get() = normalized.value.let { it.endsWith("-mega") || it.contains("-mega-") }
}

@JvmInline
value class MoveName(val value: String) {

  val normalized get() = MoveName(PokemonNormalizer.normalize(value))

  fun matches(name: MoveName) = PokemonNormalizer.matches(value, name.value)

  val pretty get() = PokemonNormalizer.pretty(value)

}

@JvmInline
value class ItemName(val value: String) {

  val normalized get() = ItemName(PokemonNormalizer.normalize(value))

  fun matches(name: ItemName) = PokemonNormalizer.matches(value, name.value)

  val pretty get() = PokemonNormalizer.pretty(value)

}

@JvmInline
value class AbilityName(val value: String) {

  val normalized get() = AbilityName(PokemonNormalizer.normalize(value))

  fun matches(name: AbilityName) = PokemonNormalizer.matches(value, name.value)

  val pretty get() = PokemonNormalizer.pretty(value)

}

data class Pokemon(
  val name: PokemonName,
  val surname: String?,
  val gender: Gender?,
  val nature: Nature?,
  val item: ItemName?,
  val shiny: Boolean,
  val happiness: Int,
  val ability: AbilityName?,
  val teraType: TeraType?,
  val level: Int,
  val moves: List<MoveName>,
  val ivs: PokeStats,
  val evs: PokeStats,
)

enum class Nature(
  val bonusStat: Stat?,
  val malusStat: Stat?
) {
  ADAMANT(bonusStat = Stat.ATTACK, malusStat = Stat.SPECIAL_ATTACK),
  BOLD(bonusStat = Stat.DEFENSE, malusStat = Stat.ATTACK),
  BRAVE(bonusStat = Stat.ATTACK, malusStat = Stat.SPEED),
  CALM(bonusStat = Stat.SPECIAL_DEFENSE, malusStat = Stat.ATTACK),
  CAREFUL(bonusStat = Stat.SPECIAL_DEFENSE, malusStat = Stat.SPECIAL_ATTACK),
  DOCILE(bonusStat = null, malusStat = null),
  GENTLE(bonusStat = Stat.SPECIAL_DEFENSE, malusStat = Stat.DEFENSE),
  HARDY(bonusStat = null, malusStat = null),
  HASTY(bonusStat = Stat.SPEED, malusStat = Stat.DEFENSE),
  IMPISH(bonusStat = Stat.DEFENSE, malusStat = Stat.SPECIAL_ATTACK),
  JOLLY(bonusStat = Stat.SPEED, malusStat = Stat.SPECIAL_ATTACK),
  LAX(bonusStat = Stat.DEFENSE, malusStat = Stat.SPECIAL_DEFENSE),
  LONELY(bonusStat = Stat.ATTACK, malusStat = Stat.DEFENSE),
  MILD(bonusStat = Stat.SPECIAL_ATTACK, malusStat = Stat.DEFENSE),
  MODEST(bonusStat = Stat.SPECIAL_ATTACK, malusStat = Stat.ATTACK),
  NAIVE(bonusStat = Stat.SPEED, malusStat = Stat.SPECIAL_DEFENSE),
  NAUGHTY(bonusStat = Stat.ATTACK, malusStat = Stat.SPECIAL_DEFENSE),
  QUIET(bonusStat = Stat.SPECIAL_ATTACK, malusStat = Stat.SPEED),
  QUIRKY(bonusStat = null, malusStat = null),
  RASH(bonusStat = Stat.SPECIAL_ATTACK, malusStat = Stat.SPECIAL_DEFENSE),
  RELAXED(bonusStat = Stat.DEFENSE, malusStat = Stat.SPEED),
  SASSY(bonusStat = Stat.SPECIAL_DEFENSE, malusStat = Stat.SPEED),
  SERIOUS(bonusStat = null, malusStat = null),
  TIMID(bonusStat = Stat.SPEED, malusStat = Stat.ATTACK),
  BASHFUL(bonusStat = null, malusStat = null);

  val isNeutral: Boolean get() = bonusStat == null && malusStat == null
}

enum class Gender {
  MALE,
  FEMALE,
  ASEXUAL
}

enum class PokeType {
  STEEL,
  FIGHTING,
  DRAGON,
  FIRE,
  ICE,
  NORMAL,
  WATER,
  GRASS,
  ELECTRIC,
  FAIRY,
  POISON,
  ROCK,
  GHOST,
  DARK,
  GROUND,
  FLYING,
  PSYCHIC,
  BUG,
}

enum class TeraType {
  STEEL,
  FIGHTING,
  DRAGON,
  FIRE,
  ICE,
  NORMAL,
  WATER,
  GRASS,
  ELECTRIC,
  FAIRY,
  POISON,
  ROCK,
  GHOST,
  DARK,
  GROUND,
  FLYING,
  PSYCHIC,
  BUG,
  STELLAR,
}

enum class Mechanic {
  TERASTALLIZATION,
  MEGA_EVOLUTION
}
