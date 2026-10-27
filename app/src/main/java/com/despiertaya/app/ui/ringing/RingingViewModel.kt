package com.despiertaya.app.ui.ringing

import androidx.lifecycle.ViewModel
import com.despiertaya.app.alarm.RingingSession
import com.despiertaya.app.challenge.math.Difficulty
import com.despiertaya.app.challenge.math.MathGenerator
import com.despiertaya.app.challenge.math.MathSession

/** Keeps the challenge progress across configuration changes of the ringing screen. */
class RingingViewModel : ViewModel() {
    private var key: Long = -1
    private var math: MathSession? = null

    fun mathFor(session: RingingSession, difficulty: Difficulty, operations: Int): MathSession {
        if (key != session.startedAt || math == null) {
            key = session.startedAt
            math = MathSession(MathGenerator(), difficulty, operations)
        }
        return math!!
    }
}
