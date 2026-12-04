package com.despiertaya.app.ui

import androidx.annotation.StringRes
import com.despiertaya.app.R
import com.despiertaya.app.alarm.holiday.Region
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.math.Difficulty

@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.BRUTAL -> R.string.difficulty_brutal
}

@StringRes
fun ChallengeType.labelRes(): Int = when (this) {
    ChallengeType.MATH -> R.string.challenge_math
    ChallengeType.PHOTO -> R.string.challenge_photo
    ChallengeType.BOTH -> R.string.challenge_both
    ChallengeType.QR -> R.string.challenge_qr
    ChallengeType.AUDIO -> R.string.challenge_audio
}

@StringRes
fun PhotoStrictness.labelRes(): Int = when (this) {
    PhotoStrictness.LENIENT -> R.string.strictness_lenient
    PhotoStrictness.NORMAL -> R.string.strictness_normal
    PhotoStrictness.STRICT -> R.string.strictness_strict
    PhotoStrictness.VERY_STRICT -> R.string.strictness_very_strict
}

@StringRes
fun Region.labelRes(): Int = when (this) {
    Region.NONE -> R.string.region_none
    Region.ANDALUCIA -> R.string.region_andalucia
    Region.ARAGON -> R.string.region_aragon
    Region.ASTURIAS -> R.string.region_asturias
    Region.BALEARES -> R.string.region_baleares
    Region.CANARIAS -> R.string.region_canarias
    Region.CANTABRIA -> R.string.region_cantabria
    Region.CASTILLA_LA_MANCHA -> R.string.region_castilla_la_mancha
    Region.CASTILLA_Y_LEON -> R.string.region_castilla_y_leon
    Region.CATALUNA -> R.string.region_cataluna
    Region.VALENCIA -> R.string.region_valencia
    Region.EXTREMADURA -> R.string.region_extremadura
    Region.GALICIA -> R.string.region_galicia
    Region.MADRID -> R.string.region_madrid
    Region.MURCIA -> R.string.region_murcia
    Region.NAVARRA -> R.string.region_navarra
    Region.PAIS_VASCO -> R.string.region_pais_vasco
    Region.LA_RIOJA -> R.string.region_la_rioja
    Region.CEUTA -> R.string.region_ceuta
    Region.MELILLA -> R.string.region_melilla
}
