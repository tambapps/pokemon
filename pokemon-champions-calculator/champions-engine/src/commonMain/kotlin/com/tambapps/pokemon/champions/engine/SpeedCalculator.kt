package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.Item

/** Ported from getFinalSpeed in NCP-VGC-Damage-Calculator, scoped to the abilities of Champions and the items of its natdex data. */
object SpeedCalculator {

  fun effectiveSpeed(pokemon: BattlePokemon, field: Battlefield, isAttackerSide: Boolean): Int {
    val boosted = pokemon.boostedStat(BoostableStat.SPEED)
    val side = if (isAttackerSide) field.attackerSide else field.defenderSide

    var multiplier = 1.0
    multiplier *= itemSpeedMultiplier(pokemon)
    multiplier *= abilitySpeedMultiplier(pokemon, field)
    if (side.hasTailwind) multiplier *= 2.0
    if (pokemon.paradoxBoostedStat(field) == BoostableStat.SPEED) multiplier *= 1.5

    var speed = pokeRound(boosted * multiplier)

    if (pokemon.status == Status.PARALYZED && pokemon.resolvedAbility != Ability.QUICK_FEET) {
      speed /= 2
    }
    if (speed > 65535) speed %= 65536
    return speed.coerceAtMost(10000)
  }

  private fun itemSpeedMultiplier(pokemon: BattlePokemon): Double {
    val item = pokemon.effectiveItem
    return when {
      item == Item.CHOICE_SCARF -> 1.5
      // Macho Brace and the Power items even with Klutz (see KLUTZ_PROOF_ITEMS)
      item == Item.IRON_BALL || item in KLUTZ_PROOF_ITEMS -> 0.5
      item == Item.QUICK_POWDER && pokemon.species.name.value == "Ditto" -> 2.0
      else -> 1.0
    }
  }

  private fun abilitySpeedMultiplier(pokemon: BattlePokemon, field: Battlefield): Double = when {
    pokemon.resolvedAbility == Ability.QUICK_FEET && pokemon.status.isNonHealthy -> 1.5
    // whatever its toggle, which only halves its Attack
    pokemon.resolvedAbility == Ability.SLOW_START -> 0.5
    pokemon.resolvedAbility == Ability.CHLOROPHYLL && field.weather == Weather.SUN -> 2.0
    pokemon.resolvedAbility == Ability.SWIFT_SWIM && field.weather == Weather.RAIN -> 2.0
    pokemon.resolvedAbility == Ability.SAND_RUSH && field.weather == Weather.SAND -> 2.0
    pokemon.resolvedAbility == Ability.SLUSH_RUSH && (field.weather == Weather.HAIL || field.weather == Weather.SNOW) -> 2.0
    pokemon.resolvedAbility == Ability.SURGE_SURFER && field.terrain == Terrain.ELECTRIC -> 2.0
    pokemon.resolvedAbility == Ability.UNBURDEN && !pokemon.holdsItem -> 2.0
    else -> 1.0
  }
}
