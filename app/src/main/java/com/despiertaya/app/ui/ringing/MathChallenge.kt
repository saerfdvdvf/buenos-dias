package com.despiertaya.app.ui.ringing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.challenge.math.MathProblem
import com.despiertaya.app.challenge.math.MathSession
import com.despiertaya.app.challenge.math.Operator

private const val MAX_DIGITS = 7

/** Shows the problems of [session] one after another; calls [onComplete] when all are solved. */
@Composable
fun MathChallenge(session: MathSession, onComplete: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    val problem = remember(version) { session.current }
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.math_progress, session.solved + 1, session.total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val spoken = spokenProblem(context, problem)
        BasicText(
            problem.text(),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = spoken },
            style = MaterialTheme.typography.displayMedium.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 56.sp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        ) {
            val answerLabel = stringResource(R.string.cd_your_answer, input.ifEmpty { "—" })
            Text(
                input.ifEmpty { "?" },
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp).semantics { contentDescription = answerLabel },
            )
        }
        if (wrong) {
            Text(
                stringResource(R.string.math_wrong),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        Keypad(
            onDigit = { if (input.length < MAX_DIGITS) input += it },
            onDelete = { input = input.dropLast(1) },
            submitEnabled = input.isNotEmpty(),
            onSubmit = {
                // Two quick taps can land before recomposition clears the field.
                val answer = input.toIntOrNull() ?: return@Keypad
                val correct = session.submit(answer)
                wrong = !correct
                input = ""
                version++
                if (session.isComplete) onComplete()
            },
        )
    }
}

private fun spokenProblem(context: android.content.Context, p: MathProblem): String = buildString {
    append(p.operands[0])
    p.operators.forEachIndexed { i, op ->
        val word = when (op) {
            Operator.PLUS -> context.getString(R.string.op_plus)
            Operator.MINUS -> context.getString(R.string.op_minus)
            Operator.TIMES -> context.getString(R.string.op_times)
        }
        append(' ').append(word).append(' ').append(p.operands[i + 1])
    }
}
