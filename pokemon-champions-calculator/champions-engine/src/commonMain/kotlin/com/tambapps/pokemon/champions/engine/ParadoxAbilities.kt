package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.champions.data.Ability

private val PARADOX_ABILITIES = setOf(Ability.PROTOSYNTHESIS, Ability.QUARK_DRIVE)

/**
 * Whether its Protosynthesis or Quark Drive is active: ported from checkParadoxAbilities. In Sun or Electric Terrain,
 * else when [BattlePokemon.abilityIsActive] (the source's manual activation, its "advanced" checkbox), which
 * [BattleSetup] also sets when it consumes a Booster Energy
 */
internal fun BattlePokemon.hasParadoxBoost(field: Battlefield): Boolean =
  (resolvedAbility == Ability.PROTOSYNTHESIS && field.weather == Weather.SUN) ||
    (resolvedAbility == Ability.QUARK_DRIVE && field.terrain == Terrain.ELECTRIC) ||
    (resolvedAbility in PARADOX_ABILITIES && abilityIsActive)

/**
 * The stat its active Protosynthesis or Quark Drive boosts, null if inactive: its highest stat with its boosts, the
 * first one of Atk, Def, SpA, SpD and Spe on a tie (the source's setHighestStat)
 */
internal fun BattlePokemon.paradoxBoostedStat(field: Battlefield): BoostableStat? {
  if (!hasParadoxBoost(field)) return null
  return BoostableStat.entries.maxBy { boostedStat(it) }
}
